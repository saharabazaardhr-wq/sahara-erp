// Bill reader (Sahara Homestay bills + Sahara Bazaar expenses + Fruit & Veg order lists + Homestay sale orders + product labels + purchase orders / supplier bills for GRN + marriage order slips): photo / PDF -> JSON via Claude.
// Key: edge secret ANTHROPIC_API_KEY, else Vault secret 'anthropic_api_key' (read via service role).
const SB = "http://api-gw:8000";
const BASE = SB + "/rest/v1/rpc/";
const KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzk3ODc1ODUzLCJleHAiOjIxMTMyMzU4NTN9.lsNXgHUV21jnHkSSxjuXo-SkvyRs7bz1-19u3Bw1-s8";
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type, apikey, authorization, x-client-info", "Access-Control-Allow-Methods": "POST, OPTIONS" };
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { ...CORS, "Content-Type": "application/json" } });
let cached: string | null = null;
async function aiKey(): Promise<string | null> {
  const env = Deno.env.get("ANTHROPIC_API_KEY");
  if (env) return env;
  if (cached) return cached;
  const sr = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!sr) return null;
  const r = await fetch(BASE + "ai_key_get", { method: "POST", headers: { apikey: sr, Authorization: "Bearer " + sr, "Content-Type": "application/json" }, body: "{}" });
  if (!r.ok) { console.log("vault read " + r.status + " " + (await r.text()).slice(0, 200)); return null; }
  const v = await r.json();
  cached = typeof v === "string" && v ? v : null;
  return cached;
}

function tool(cats: string[], order: string[] = []) {
  const line: any = { name: { type: "string" }, qty: { type: "number" }, unit: { type: "string" }, rate: { type: "number" }, amount: { type: "number" } };
  if (order.length) line.match = { type: "string", description: "the order item (copied exactly from the order list) that this bill line is, or empty if it is not in the order" };
  const props: any = {
    vendor: { type: "string", description: "shop / supplier / person name printed on the bill" },
    bill_no: { type: "string" },
    bill_date: { type: "string", description: "YYYY-MM-DD if readable" },
    total: { type: "number", description: "grand total payable" },
    items: { type: "array", items: { type: "object", properties: line, required: ["name"] } },
    summary: { type: "string", description: "one short line in simple Hinglish saying what this bill is for" },
  };
  if (cats.length) props.category = { type: "string", enum: cats, description: "best matching expense category" };
  return { name: "bill", description: "Return the data read from the bill. Always call this tool exactly once.", input_schema: { type: "object", properties: props, required: ["items"] } };
}
const orderTool = { name: "bill", description: "Return the order list read from the image. Always call this tool exactly once.", input_schema: { type: "object", properties: {
  items: { type: "array", items: { type: "object", properties: { name: { type: "string", description: "item name (known name only if it is exactly the same product and variety)" }, qty: { type: "number", description: "ordered quantity" }, unit: { type: "string", description: "kg, pcs, dozen, bunch, box, peti, crate, bag, gm" } }, required: ["name", "qty"] } },
  summary: { type: "string" } }, required: ["items"] } };
const soTool = { name: "bill", description: "Return the sale order / demand list read from the image. Always call this tool exactly once.", input_schema: { type: "object", properties: {
  site: { type: "string", description: "building code (like 106, 139) or hotel name if written anywhere on the list, else empty" },
  order_date: { type: "string", description: "YYYY-MM-DD if a date is written" },
  items: { type: "array", items: { type: "object", properties: {
    name: { type: "string", description: "item name (use a known name only if it is exactly the same product, variety and pack size)" },
    qty: { type: "number" }, unit: { type: "string", description: "kg, gm, ltr, ml, pcs, pkt, dozen, bunch, box, bag, bottle, tray" },
    rate: { type: "number", description: "price per unit only if written on the list" } }, required: ["name"] } },
  summary: { type: "string" } }, required: ["items"] } };
const poTool = { name: "bill", description: "Return the purchase order / supplier bill / delivery challan read from the document. Always call this tool exactly once.", input_schema: { type: "object", properties: {
  vendor: { type: "string", description: "supplier / distributor / party name (the seller, not Sahara Bazaar)" },
  bill_no: { type: "string", description: "PO number, invoice number or challan number" },
  bill_date: { type: "string", description: "YYYY-MM-DD if readable" },
  items: { type: "array", items: { type: "object", properties: {
    name: { type: "string", description: "product name with brand and pack size as printed (use a known name only if it is exactly the same product, variety and pack size)" },
    qty: { type: "number", description: "ordered / billed quantity" },
    unit: { type: "string", description: "box, carton, case, pcs, pkt, kg, ltr, bag, dozen, bottle, jar" } }, required: ["name", "qty"] } },
  summary: { type: "string" } }, required: ["items"] } };
const mrTool = { name: "bill", description: "Return ONLY the pen-marked items from the handwritten marriage / wedding order slip. Always call this tool exactly once.", input_schema: { type: "object", properties: {
  customer: { type: "string", description: "customer / family name if written on the slip, else empty" },
  phone: { type: "string", description: "mobile number if written on the slip, else empty" },
  event_date: { type: "string", description: "YYYY-MM-DD if a date is written, else empty" },
  items: { type: "array", items: { type: "object", properties: {
    name: { type: "string", description: "item name as written; convert Hindi to the common shop name (आटा->Atta, चीनी->Sugar, घी->Ghee, चावल->Rice)" },
    qty: { type: "string", description: "quantity EXACTLY as written next to the item, with the unit, e.g. '25 kg', '5 tin', '2 packet', '1 peti'; empty if no quantity is written" },
    symbol: { type: "string", description: "the pen mark drawn on THIS item as a short symbol: tick / check / ✓, cross / ✗, circle / ○, dot, underline, star — whatever is drawn; empty only if you truly cannot tell" } }, required: ["name"] } },
  summary: { type: "string" } }, required: ["items"] } };
const lblTool = { name: "bill", description: "Return what is printed on the product pack. Always call this tool exactly once.", input_schema: { type: "object", properties: {
  name: { type: "string", description: "brand + product name + pack size, e.g. Amul Butter 100g" },
  mfg: { type: "string", description: "manufacturing / packed date as YYYY-MM-DD (use day 01 if only month/year printed)" },
  exp: { type: "string", description: "expiry / use-by date as YYYY-MM-DD; if only 'best before N months from manufacture' is printed, calculate it from mfg; leave empty if not readable" },
  best_before: { type: "string", description: "best-before text exactly as printed, e.g. 'Best before 9 months from packaging'" },
  batch: { type: "string" }, mrp: { type: "number" }, items: { type: "array", items: { type: "object" }, description: "always empty" } }, required: ["name"] } };

function fromText(t: string): any {
  const m = t.match(/\{[\s\S]*\}/);
  if (!m) return null;
  try { const o = JSON.parse(m[0]); return o && Array.isArray(o.items) ? o : null; } catch (_) { return null; }
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ error: "POST only" }, 405);
  try {
    const inp = await req.json();
    const token = typeof inp.token === "string" ? inp.token : "";
    const kind = inp.kind === "exp" ? "exp" : inp.kind === "vego" ? "vego" : inp.kind === "hso" ? "hso" : inp.kind === "lbl" ? "lbl" : inp.kind === "po" ? "po" : inp.kind === "marriage" ? "marriage" : "hsm";
    const chk = await fetch(BASE + (kind === "hsm" || kind === "hso" ? "api_hsm_check" : "api_ai_check"), { method: "POST", headers: { apikey: KEY, "Content-Type": "application/json" }, body: JSON.stringify({ p_token: token }) });
    if (!chk.ok) { const t = await chk.text(); return json({ error: t.includes("AI_LIMIT") ? "AI_LIMIT" : "FORBIDDEN" }, 403); }
    const apiKey = await aiKey();
    if (!apiKey) return json({ no_key: true });
    const mime = String(inp.mime || "");
    const data = String(inp.data || "");
    const cats: string[] = Array.isArray(inp.cats) ? inp.cats.filter((x: any) => typeof x === "string" && x.trim()).slice(0, 40).map((x: string) => x.slice(0, 60)) : [];
    const names: string[] = Array.isArray(inp.names) ? inp.names.filter((x: any) => typeof x === "string" && x.trim()).slice(0, 400).map((x: string) => x.slice(0, 80)) : [];
    const order: string[] = Array.isArray(inp.order) ? inp.order.filter((x: any) => typeof x === "string" && x.trim()).slice(0, 300).map((x: string) => x.slice(0, 100)) : [];
    const sites: string[] = Array.isArray(inp.sites) ? inp.sites.filter((x: any) => typeof x === "string" && x.trim()).slice(0, 40).map((x: string) => x.slice(0, 60)) : [];
    if (!data || data.length > 9_000_000) return json({ error: "BAD_FILE" }, 400);
    let block: any;
    if (mime === "application/pdf") block = { type: "document", source: { type: "base64", media_type: "application/pdf", data } };
    else if (["image/jpeg", "image/png", "image/webp", "image/gif"].includes(mime)) block = { type: "image", source: { type: "base64", media_type: mime, data } };
    else return json({ error: "BAD_TYPE" }, 400);
    let prompt: string, tl: any;
    const known = (what: string) => names.length ? `\n\nKnown item names in our system (one per line). Use a known name ONLY when the row is exactly the same product AND the same variety/size/type${what}. Different varieties are DIFFERENT items and must keep their own names as written. Never give the same name to two different rows. When unsure, use the name as written in the image:\n` + names.join("\n") : "";
    if (kind === "vego") {
      tl = orderTool;
      prompt = `This image is a fruit & vegetable purchase ORDER list for an Indian supermarket (printed sheet, Excel screenshot, or handwritten slip; Hindi, Hinglish or English). Read EVERY row as its own item: item name, ordered quantity and unit. Skip header and total rows. Do not invent items. Units: KG -> kg, PCS/PKT/packet -> pcs.` + known(" (e.g. Cucumber Desi vs Cucumber Chinese, Big Green Chilli vs Green Chilli, Red vs Green Capsicum)") + `\n\nIf the image is not an order list, return an empty items list. Answer only by calling the bill tool.`;
    } else if (kind === "lbl") {
      tl = lblTool;
      prompt = `This is a photo of an Indian packaged product (label, back of pack, or the date stamp). Read the product name with brand and pack size, the manufacturing / packed date (MFG / PKD), the expiry / use-by date (EXP / USE BY), the batch number and MRP. Dates may be printed as DD/MM/YY, MM/YYYY, \"PKD 10/2026\", \"Best before 6 months from manufacture\" etc. — convert to YYYY-MM-DD (day 01 when only month and year). Do not guess a date you cannot read. Answer only by calling the bill tool.`;
    } else if (kind === "po") {
      tl = poTool;
      prompt = `This document is a PURCHASE ORDER, supplier invoice / tax bill, or delivery challan for goods coming into an Indian supermarket (Sahara Bazaar Hyper Mart). It may be printed, a PDF, a WhatsApp screenshot or handwritten, in Hindi, Hinglish or English. Read EVERY product line as its own item: product name (brand + variety + pack size as printed), quantity and unit (box, carton, case, pcs, pkt, kg, ltr...). If both cases and pieces are given, use the case/box quantity with unit \"box\". Ignore rates, amounts, taxes, discounts, totals and free-scheme text. Also give the supplier name (the seller), the PO / invoice / challan number and the date if visible. Do not invent items.` + known(" and pack size") + `\n\nIf the document has no product lines, return an empty items list. Answer only by calling the bill tool.`;
    } else if (kind === "marriage") {
      tl = mrTool;
      prompt = `This image is a HANDWRITTEN MARRIAGE / WEDDING order slip (\"shaadi ki parchi\") given by a customer to an Indian supermarket. It is a list of grocery / household / catering items for a wedding, in Hindi, Hinglish or English.\n\nZERO TOLERANCE RULE — this is the most important instruction: the customer has marked SOME items with a pen (a tick, circle, cross, dot, underline, star or similar mark). Return ONLY the items that clearly have a pen mark next to them. If an item on the slip has NO pen mark, DO NOT include it at all — skip it completely. Do not guess, do not add unmarked items, do not invent items, do not reorder. When you are not sure whether a mark is really there, leave that item OUT. Missing a real item is bad, but adding an unmarked one is worse.\n\nFor every marked item return: the item name (convert Hindi names to the common shop name), the quantity EXACTLY as written next to it (keep the unit, e.g. \"25 kg\", \"5 tin\", \"2 packet\", \"1 peti\"; empty if no quantity is written), and in \"symbol\" the kind of pen mark drawn on it (tick ✓, circle ○, cross ✗, dot, underline...). Also read the customer name, mobile number and date if written anywhere on the slip.` + known(" and pack size") + `\n\nIf nothing on the slip is marked, return an empty items list. Answer only by calling the bill tool.`;
    } else if (kind === "hso") {
      tl = soTool;
      prompt = `This image is a grocery / vegetable / household DEMAND or ORDER list sent by a PG (paying-guest building) kitchen or a hotel to an Indian supermarket. It may be a handwritten slip, a WhatsApp chat screenshot, a printed sheet or an Excel screenshot, in Hindi, Hinglish or English. Read EVERY item as its own row: item name, quantity, unit, and rate only if a rate is written. Convert Hindi item names to their common English / Hinglish shop name (e.g. आटा -> Atta, चीनी -> Sugar, प्याज -> Onion). 1/2 kg -> 0.5 kg, 250g -> 250 gm. Skip greetings, totals and chat text that is not an item. Do not invent items.` + known(" and pack size") + (sites.length ? `\n\nOur buildings / hotel (return in \"site\" the one written on the list, exactly as given here, else empty):\n` + sites.join("\n") : "") + `\n\nIf the image is not an order list, return an empty items list. Answer only by calling the bill tool.`;
    } else {
      tl = tool(cats, order);
      const what = kind === "exp" ? "for a small daily expense of a supermarket (transport, repair, tea, cleaning, stationery, labour etc.)" : "for material sent to a building or hotel";
      prompt = `This is a purchase bill / invoice / handwritten slip (often Indian, Hindi or English) ${what}. Read every line item exactly as written: item name, quantity, unit (kg, pcs, ltr, pkt, box...), rate and line amount. Do not invent items; skip totals, taxes and discount lines as items. If quantity or rate is unreadable leave it out. Also give vendor, bill number, date and grand total if visible${cats.length ? ", and pick the best matching category" : ""}. If the image is not a bill, return an empty items list.` + (order.length ? `\n\nThis bill was made against a SALE ORDER with these items (one per line):\n` + order.join("\n") + `\nFor every bill line set \"match\" to the order item it is (same product even if the bill uses a brand name, English vs Hindi, abbreviation or pack size, e.g. \"AASHIRVAAD ATTA 10KG\" -> \"Atta\"). Copy the order item exactly. Use each order item for at most one bill line unless the bill clearly splits it. Leave \"match\" empty for bill lines that are not in the order.` : "") + ` Answer only by calling the bill tool.`;
    }
    const body = {
      model: Deno.env.get("HSM_MODEL") || "claude-sonnet-5-5",
      max_tokens: 8000,
      tools: [tl],
      tool_choice: { type: "auto" },
      messages: [{ role: "user", content: [block, { type: "text", text: prompt }] }],
    };
    const r = await fetch("https://api.anthropic.com/v1/messages", { method: "POST", headers: { "x-api-key": apiKey, "anthropic-version": "2023-06-01", "content-type": "application/json" }, body: JSON.stringify(body) });
    const t = await r.text();
    if (!r.ok) {
      console.log("anthropic " + r.status + " " + t.slice(0, 300));
      let msg = ""; try { msg = JSON.parse(t).error.message; } catch (_) { msg = t.slice(0, 200); }
      return json({ error: "AI_FAILED", status: r.status, detail: msg }, 502);
    }
    const o = JSON.parse(t);
    const u = (o.content || []).find((b: any) => b.type === "tool_use");
    if (u) return json({ ok: true, bill: u.input });
    const txt = (o.content || []).filter((b: any) => b.type === "text").map((b: any) => b.text).join("\n");
    const p = fromText(txt);
    if (p) return json({ ok: true, bill: p });
    return json({ ok: true, bill: { items: [] }, note: txt.slice(0, 300) });
  } catch (e) {
    console.log(String(e));
    return json({ error: "AI_FAILED" }, 500);
  }
});

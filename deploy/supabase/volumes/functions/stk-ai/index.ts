// Stock Audit AI: read a product-pack photo -> item name, brand, category, MRP, unit, MFG & EXP dates, barcode.
const SB = "http://api-gw:8000";
const BASE = SB + "/rest/v1/rpc/";
const KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzk3ODc1ODUzLCJleHAiOjIxMTMyMzU4NTN9.lsNXgHUV21jnHkSSxjuXo-SkvyRs7bz1-19u3Bw1-s8";
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type, apikey, authorization, x-client-info", "Access-Control-Allow-Methods": "POST, OPTIONS" };
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { ...CORS, "Content-Type": "application/json" } });
const SR = () => Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
async function srv(fn: string, body: unknown) {
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: SR(), Authorization: "Bearer " + SR(), "Content-Type": "application/json" }, body: JSON.stringify(body) });
  if (!r.ok) throw new Error(fn + " " + r.status + " " + (await r.text()).slice(0, 200));
  return r.json();
}
let cached: string | null = null;
async function aiKey(): Promise<string | null> {
  const env = Deno.env.get("ANTHROPIC_API_KEY");
  if (env) return env;
  if (cached) return cached;
  try { const v = await srv("ai_key_get", {}); cached = typeof v === "string" && v ? v : null; } catch (e) { console.log(String(e)); }
  return cached;
}
async function claudeVision(key: string, data: string, media: string, prompt: string, tool: any, model = "claude-haiku-5-5") {
  const r = await fetch("https://api.anthropic.com/v1/messages", { method: "POST", headers: { "x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json" },
    body: JSON.stringify({ model, max_tokens: 1200, tools: [tool], tool_choice: { type: "tool", name: tool.name }, messages: [{ role: "user", content: [{ type: "image", source: { type: "base64", media_type: media, data } }, { type: "text", text: prompt }] }] }) });
  const t = await r.text();
  if (!r.ok) throw new Error("anthropic " + r.status + " " + t.slice(0, 200));
  const o = JSON.parse(t);
  const u = (o.content || []).find((b: any) => b.type === "tool_use");
  return u ? u.input : {};
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ error: "POST only" }, 405);
  try {
    const inp = await req.json();
    const chk = await fetch(BASE + "api_ai_check", { method: "POST", headers: { apikey: KEY, "Content-Type": "application/json" }, body: JSON.stringify({ p_token: String(inp.token || "") }) });
    if (!chk.ok) { const t = await chk.text(); return json({ error: t.includes("AI_LIMIT") ? "AI_LIMIT" : "FORBIDDEN" }, 403); }
    const key = await aiKey();
    if (!key) return json({ no_key: true });
    let img = String(inp.image || ""); let media = "image/jpeg";
    const m = img.match(/^data:(image\/\w+);base64,([\s\S]*)$/);
    if (m) { media = m[1]; img = m[2]; }
    if (!img) return json({ error: "NO_IMAGE" }, 400);
    const cats: string[] = (Array.isArray(inp.cats) ? inp.cats : []).filter((x: any) => typeof x === "string" && x.trim()).slice(0, 40);
    const tool = { name: "extract", description: "Extract product details visible on the pack photo.", input_schema: { type: "object", properties: {
      item_name: { type: "string", description: "short product name a customer would say" },
      brand: { type: "string" }, category: { type: "string" }, sub_category: { type: "string" },
      unit: { type: "string", description: "net weight/volume e.g. 500 g, 1 L, 200 ml" },
      mrp: { type: "string", description: "MRP number only" },
      mfg_date: { type: "string", description: "manufacturing date as YYYY-MM-DD, else empty" },
      exp_date: { type: "string", description: "expiry/best-before/use-by as YYYY-MM-DD, else empty" },
      barcode: { type: "string", description: "barcode digits if printed, else empty" }
    }, required: ["item_name"] } };
    const prompt = `Yeh ek Indian supermarket (Sahara Bazaar) ke product pack ki photo hai. Pack dekh ke nikaalo: item ka chhota naam, brand, net weight/quantity (unit), MRP (sirf number), aur pack par chhapi MFG (manufacturing) date aur EXP/expiry/best-before/use-by date. Dates aksar DD/MM/YYYY, MM/YYYY, ya "MFG 06/25" "EXP 05/26" hoti hain. Har date ko YYYY-MM-DD me badlo; agar sirf month+year hai to MFG me din 01 lo aur EXP me us month ka aakhri din; agar sirf "best before N months" likha ho to MFG se EXP nikaalo. Jo cheez saaf na dikhe uske liye khaali string "" do — andaaza mat lagao.${cats.length ? " Agar product in categories me se kisi me fit ho to category me wahi exact daalo: " + cats.join(", ") + "." : ""} Barcode digits bhi padho agar chhape hon. extract tool ek baar call karo.`;
    const o = await claudeVision(key, img, media, prompt, tool);
    return json({ ok: true, item: o });
  } catch (e) {
    console.log(String(e));
    return json({ error: "AI_FAILED", detail: String(e).slice(0, 200) }, 500);
  }
});

// Item photos for every order (Homestay / PG orders, POs, GRN, wholesale, item master):
// AI turns shop names ("Lamirch power", "LOOSE MALKA LAL DAL", "MDH KITCHEN KING 100GM") into a search,
// then takes the product photo from Open Food Facts (branded packs) or Wikipedia / Wikimedia Commons (generic items).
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
async function claude(key: string, prompt: string, tool: any) {
  const r = await fetch("https://api.anthropic.com/v1/messages", { method: "POST", headers: { "x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json" },
    body: JSON.stringify({ model: Deno.env.get("IMG_MODEL") || "claude-haiku-5-5", max_tokens: 6000, tools: [tool], tool_choice: { type: "tool", name: tool.name }, messages: [{ role: "user", content: prompt }] }) });
  const t = await r.text();
  if (!r.ok) throw new Error("anthropic " + r.status + " " + t.slice(0, 200));
  const o = JSON.parse(t);
  const u = (o.content || []).find((b: any) => b.type === "tool_use");
  return u ? u.input : {};
}
const UA = { "User-Agent": "SaharaBazaarApp/1.0 (https://sahara-bazaar-control-center.vercel.app) item-photos", "Api-User-Agent": "SaharaBazaarApp/1.0 (https://sahara-bazaar-control-center.vercel.app)", "Accept": "application/json" };
const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms));
const dbg: string[] = [];
async function getJ(u: string): Promise<any> {
  for (let a = 0; a < 2; a++) {
    try {
      const r = await fetch(u, { headers: UA, signal: AbortSignal.timeout(12000) });
      if (r.ok) return r.json();
      dbg.push(r.status + " " + u.slice(0, 90));
      if (r.status === 429 || r.status >= 500) { await sleep(1500); continue; }
      return null;
    } catch (e) { dbg.push(String(e).slice(0, 90)); await sleep(800); }
  }
  return null;
}
async function wikiImg(title: string): Promise<string | null> {
  if (!title) return null;
  const q = "https://en.wikipedia.org/w/api.php?action=query&format=json&redirects=1&prop=pageimages&piprop=thumbnail&pithumbsize=320&pilicense=any";
  let j = await getJ(q + "&titles=" + encodeURIComponent(title));
  let p: any = j ? Object.values(j?.query?.pages || {})[0] : null; if (p?.thumbnail?.source) return p.thumbnail.source;
  j = await getJ(q + "&generator=search&gsrlimit=1&gsrsearch=" + encodeURIComponent(title));
  p = j ? Object.values(j?.query?.pages || {})[0] : null; if (p?.thumbnail?.source) return p.thumbnail.source;
  return null;
}
// Wikimedia Commons file search — covers almost any produce / grocery item even when the article has no lead image
async function commonsImg(term: string): Promise<string | null> {
  if (!term) return null;
  const u = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=8&gsrsearch=" + encodeURIComponent(term + " filetype:bitmap") + "&prop=imageinfo&iiprop=url|mime&iiurlwidth=320";
  const j = await getJ(u); const pages: any[] = j?.query?.pages ? Object.values(j.query.pages) : [];
  pages.sort((a, b) => (a.index || 99) - (b.index || 99));
  for (const pg of pages) {
    const ii = pg?.imageinfo?.[0]; if (!ii) continue;
    const m = String(ii.mime || "");
    if (m.startsWith("image/") && !m.includes("svg")) return String(ii.thumburl || ii.url).split("?")[0];
  }
  return null;
}
async function offImg(query: string, brand: string): Promise<string | null> {
  if (!query) return null;
  const u = "https://world.openfoodfacts.org/api/v2/search?page_size=12&fields=product_name,brands,image_front_small_url,image_front_url,countries_tags&search_terms=" + encodeURIComponent(query);
  const j = await getJ(u); const ps: any[] = j?.products || [];
  const b = (brand || "").toLowerCase().trim();
  const ok = ps.filter((p) => (p.image_front_small_url || p.image_front_url) && (!b || String(p.brands || "").toLowerCase().includes(b) || String(p.product_name || "").toLowerCase().includes(b)));
  ok.sort((a, c) => Number((c.countries_tags || []).includes("en:india")) - Number((a.countries_tags || []).includes("en:india")));
  const best = ok[0]; return best ? String(best.image_front_small_url || best.image_front_url).split("?")[0] : null;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ error: "POST only" }, 405);
  dbg.length = 0;
  try {
    const inp = await req.json().catch(() => ({}));
    let ok = false;
    if (typeof inp.secret === "string" && inp.secret) ok = await srv("item_img_auth", { p_secret: inp.secret }).catch(() => false);
    if (!ok && typeof inp.token === "string") {
      const chk = await fetch(BASE + "api_ai_check", { method: "POST", headers: { apikey: KEY, "Content-Type": "application/json" }, body: JSON.stringify({ p_token: inp.token }) });
      ok = chk.ok;
    }
    if (!ok) return json({ error: "FORBIDDEN" }, 403);
    const key = await aiKey();
    if (!key) return json({ no_key: true });
    const todo: any[] = await srv("item_img_todo", { p_n: 25 });
    if (!todo.length) return json({ ok: true, done: 0, tried: 0 });
    const tool = { name: "photos", description: "Search terms for a product photo of each item", input_schema: { type: "object", properties: { items: { type: "array", items: { type: "object", properties: {
      id: { type: "number" },
      brand: { type: "string", description: "brand name if the item names a real brand (MDH, Tata, Patanjali, Catch, Fortune, Dhara, Harpic, Vim, Exo, Nestle, Gainda...), else empty" },
      off: { type: "string", description: "for a BRANDED PACKAGED FOOD only: Open Food Facts search like 'MDH Kitchen King Masala' or 'Tata Salt'; else empty" },
      wiki: { type: "string", description: "English Wikipedia article title whose lead photo best shows this item in general, e.g. Wheat flour, Chickpea, Red lentil, Black gram, Turmeric, Chili powder, Coriander, Cumin, Bay leaf, Mustard oil, Ghee, Tea, Matcha (only if really matcha), Basmati, Poha, Peanut, Toilet cleaner, Phenyl, Broom, Mop, Scouring pad, Dishwashing liquid, Pickling, Ice cube, Plastic bag, Boxer briefs, Tomato" },
      search: { type: "string", description: "2-4 plain English words to find a photo of this product on Wikimedia Commons, e.g. 'wheat flour atta', 'red chilli powder', 'toor dal lentils', 'mustard oil bottle', 'phenyl floor cleaner', 'coconut broom'" } },
      required: ["id", "wiki", "search"] } } }, required: ["items"] } };
    const prompt = `These are item names from orders of an Indian supermarket / PG kitchen (Hinglish, misspelt, with pack sizes). Spelling help: Lamirch / Lal mirch = red chilli powder, Dhanya / Dhaniya = coriander, Haldi = turmeric, Jeera = cumin, Ajwain = carom, Tej patta = bay leaf, Masoor / Malka = red lentil, Urad chilka = black gram, Chhola / Choole = chickpea, Kala chana = black chickpea, Rajma = kidney bean, Moongfali = peanut, Suji = semolina, Maida = refined flour, Besan = gram flour, Atta / Aata = wheat flour, Refind = refined oil, Achar = pickle, Juna = scrubber, Pocha = floor mop cloth, Jhadu phool = broom, Finail / Phenyl = phenyl disinfectant, Harpik = Harpic, Surf / Raj sarf = detergent powder, Tea Macha = Indian CTC tea (not matcha). For each item give the search terms for ONE clear photo of that product.\n\n` + todo.map((t) => `${t.id}: ${t.name}`).join("\n") + `\n\nCall the photos tool once with every id.`;
    const o = await claude(key, prompt, tool);
    const plan = new Map<number, any>((Array.isArray(o.items) ? o.items : []).map((x: any) => [Number(x.id), x]));
    const out: any[] = [];
    for (const t of todo) {
      const p = plan.get(Number(t.id)) || {};
      let img: string | null = null, src = "";
      if (p.off) { img = await offImg(String(p.off), String(p.brand || "")); if (img) src = "openfoodfacts"; }
      if (!img && p.wiki) { img = await wikiImg(String(p.wiki)); if (img) src = "wikipedia"; }
      if (!img) { img = await commonsImg(String(p.search || p.wiki || t.name)); if (img) src = "commons"; }
      out.push({ id: t.id, img: img || "", src });
      await sleep(120);
    }
    const done = await srv("item_img_set", { p: out });
    return json({ ok: true, done, tried: out.length, dbg: dbg.slice(0, 5) });
  } catch (e) {
    console.log(String(e));
    return json({ error: "FAILED", detail: String(e).slice(0, 200), dbg: dbg.slice(0, 5) }, 500);
  }
});

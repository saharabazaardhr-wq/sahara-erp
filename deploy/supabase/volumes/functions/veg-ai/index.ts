// Fruit & Veg helper: (1) map=AI matches uploaded item names to existing items, (2) img=fetch item photos from Wikipedia.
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
async function claude(key: string, prompt: string, tool: any, model = "claude-haiku-5-5") {
  const r = await fetch("https://api.anthropic.com/v1/messages", { method: "POST", headers: { "x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json" },
    body: JSON.stringify({ model, max_tokens: 6000, tools: [tool], tool_choice: { type: "auto" }, messages: [{ role: "user", content: prompt }] }) });
  const t = await r.text();
  if (!r.ok) throw new Error("anthropic " + r.status + " " + t.slice(0, 200));
  const o = JSON.parse(t);
  const u = (o.content || []).find((b: any) => b.type === "tool_use");
  if (u) return u.input;
  const txt = (o.content || []).filter((b: any) => b.type === "text").map((b: any) => b.text).join("\n");
  const m = txt.match(/\{[\s\S]*\}/); if (m) { try { return JSON.parse(m[0]); } catch (_) {} }
  return {};
}
const UA = { "User-Agent": "SaharaBazaarApp/1.0 (https://sahara-bazaar-control-center.vercel.app) item-photos", "Api-User-Agent": "SaharaBazaarApp/1.0 (https://sahara-bazaar-control-center.vercel.app)", "Accept": "application/json" };
const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms));
const dbg: string[] = [];
async function getJ(u: string): Promise<any> {
  for (let a = 0; a < 2; a++) {
    const r = await fetch(u, { headers: UA });
    if (r.ok) return r.json();
    dbg.push(r.status + " " + u.slice(0, 90));
    if (r.status === 429 || r.status >= 500) { await sleep(1500); continue; }
    return null;
  }
  return null;
}
async function wikiImg(title: string): Promise<string | null> {
  try {
    const u = "https://en.wikipedia.org/w/api.php?action=query&format=json&redirects=1&prop=pageimages&piprop=thumbnail&pithumbsize=320&titles=" + encodeURIComponent(title);
    const j = await getJ(u); const p: any = j ? Object.values(j?.query?.pages || {})[0] : null; if (p?.thumbnail?.source) return p.thumbnail.source;
  } catch (e) { dbg.push(String(e).slice(0, 90)); }
  try {
    const u = "https://en.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=1&prop=pageimages&piprop=thumbnail&pithumbsize=320&gsrsearch=" + encodeURIComponent(title);
    const j = await getJ(u); const p: any = j ? Object.values(j?.query?.pages || {})[0] : null; if (p?.thumbnail?.source) return p.thumbnail.source;
  } catch (e) { dbg.push(String(e).slice(0, 90)); }
  return null;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ error: "POST only" }, 405);
  dbg.length = 0;
  try {
    const inp = await req.json();
    const chk = await fetch(BASE + "api_ai_check", { method: "POST", headers: { apikey: KEY, "Content-Type": "application/json" }, body: JSON.stringify({ p_token: String(inp.token || "") }) });
    if (!chk.ok) { const t = await chk.text(); return json({ error: t.includes("AI_LIMIT") ? "AI_LIMIT" : "FORBIDDEN" }, 403); }
    const key = await aiKey();
    if (!key) return json({ no_key: true });

    if (inp.action === "map") {
      const names: string[] = (Array.isArray(inp.names) ? inp.names : []).filter((x: any) => typeof x === "string" && x.trim()).slice(0, 150).map((x: string) => x.slice(0, 80));
      const known: string[] = (Array.isArray(inp.known) ? inp.known : []).filter((x: any) => typeof x === "string" && x.trim()).slice(0, 500).map((x: string) => x.slice(0, 80));
      if (!names.length) return json({ ok: true, map: [] });
      const tool = { name: "map", description: "Return one entry per incoming name.", input_schema: { type: "object", properties: { map: { type: "array", items: { type: "object", properties: { src: { type: "string" }, match: { type: "string", description: "exact known name, or empty string if none is the same product" } }, required: ["src", "match"] } } }, required: ["map"] } };
      const prompt = `We run an Indian supermarket fruit & vegetable section. Match each INCOMING item name (from an order Excel / photo, often like "FNV TOMATO PER KG", Hindi/English mixed) to the KNOWN item list.\nRules: match only if it is the same product. Ignore words like FNV, PER KG, PKT, KG and spelling differences (Nimboo=Nimbu, Kheera=Khira, Ghiya=Lauki=Bottle Gourd, Bhindi=Lady Finger, Dhania=Dhaniya=Coriander). Different varieties are DIFFERENT products: Desi vs Chinese/English cucumber, Big/Bullet vs normal green chilli, red/yellow vs green capsicum, green onion/spring onion vs onion, sweet corn vs corn. If a known name already contains the same variety use it. If unsure, return empty match.\n\nKNOWN:\n${known.join("\n")}\n\nINCOMING:\n${names.join("\n")}\n\nCall the map tool once with every incoming name.`;
      const o = await claude(key, prompt, tool);
      const ks = new Set(known.map((k) => k.toLowerCase()));
      const map = (Array.isArray(o.map) ? o.map : []).filter((m: any) => m && typeof m.src === "string").map((m: any) => ({ src: m.src, match: typeof m.match === "string" && ks.has(m.match.toLowerCase()) ? known.find((k) => k.toLowerCase() === m.match.toLowerCase()) : "" }));
      return json({ ok: true, map });
    }

    if (inp.action === "wtest") { const s = await wikiImg(String(inp.title || "Tomato")); return json({ ok: true, img: s, dbg }); }

    if (inp.action === "img") {
      const todo: any[] = await srv("veg_img_todo", { p_n: 30 });
      if (!todo.length) return json({ ok: true, done: 0, tried: 0 });
      const tool = { name: "titles", description: "Wikipedia titles", input_schema: { type: "object", properties: { items: { type: "array", items: { type: "object", properties: { id: { type: "number" }, title: { type: "string", description: "English Wikipedia article title for this fruit/vegetable (e.g. Tomato, Calabash, Okra, Phyllanthus emblica, Cucumber, Scallion)" } }, required: ["id", "title"] } } }, required: ["items"] } };
      const prompt = `For each Indian supermarket fruit/vegetable item below, give the exact English Wikipedia article title whose lead image shows that produce.\n` + todo.map((t) => `${t.id}: ${t.name}${t.aliases && t.aliases.length ? " (also called: " + t.aliases.slice(0, 3).join(", ") + ")" : ""}`).join("\n") + `\nCall the titles tool once.`;
      const o = await claude(key, prompt, tool);
      const titles = new Map<number, string>((Array.isArray(o.items) ? o.items : []).map((x: any) => [Number(x.id), String(x.title || "")]));
      const out: any[] = [];
      for (const t of todo) { const ti = titles.get(Number(t.id)); const img = ti ? await wikiImg(ti) : null; out.push({ id: t.id, img: img || "" }); await sleep(150); }
      const done = await srv("veg_img_set", { p: out });
      return json({ ok: true, done, tried: out.length, dbg: dbg.slice(0, 5) });
    }
    return json({ error: "BAD_ACTION" }, 400);
  } catch (e) {
    console.log(String(e));
    return json({ error: "AI_FAILED", detail: String(e).slice(0, 200), dbg: dbg.slice(0, 5) }, 500);
  }
});

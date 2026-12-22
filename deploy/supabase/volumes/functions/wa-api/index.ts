// WhatsApp Cloud API (Meta) outbound + templates + media + connection test.
const SB = "http://api-gw:8000";
const BASE = SB + "/rest/v1/rpc/";
const KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzk3ODc1ODUzLCJleHAiOjIxMTMyMzU4NTN9.lsNXgHUV21jnHkSSxjuXo-SkvyRs7bz1-19u3Bw1-s8";
const SR = () => Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
const GRAPH = "https://graph.facebook.com/" + (Deno.env.get("GRAPH_VER") || "v21.0");
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type, apikey, authorization, x-client-info", "Access-Control-Allow-Methods": "POST, OPTIONS" };
const json = (o: unknown, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { ...CORS, "Content-Type": "application/json" } });
async function rpc(fn: string, body: unknown, srv = false) {
  const k = srv ? SR() : KEY;
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: k, Authorization: "Bearer " + k, "Content-Type": "application/json" }, body: JSON.stringify(body) });
  const t = await r.text();
  if (!r.ok) { let m = ""; try { m = JSON.parse(t).message || JSON.parse(t).error || t; } catch (_) { m = t; } throw new Error(String(m).replace(/^.*?:\s*/, "").slice(0, 120) || ("rpc " + r.status)); }
  return t ? JSON.parse(t) : null;
}
async function cfg() { const c = await rpc("wa_cfg_srv", {}, true); if (!c || !c.configured) throw new Error("WA_NOT_CONFIGURED"); return c; }

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ error: "POST only" }, 405);
  let inp: any;
  try { inp = await req.json(); } catch (_) { return json({ error: "bad json" }, 400); }
  const token = String(inp.token || ""), op = String(inp.op || "");
  try {
    if (op === "send") {
      // session auth + window check + queued row happen inside api_wa_send_begin
      const beg = await rpc("api_wa_send_begin", { p_token: token, p_contact: inp.contact, p_kind: inp.kind || "text", p_body: inp.body || null, p_template: inp.template || null });
      const c = await cfg();
      let payload: any = { messaging_product: "whatsapp", recipient_type: "individual", to: beg.wa_id };
      if ((inp.kind || "text") === "template") {
        payload.type = "template";
        payload.template = { name: inp.template, language: { code: inp.lang || "en_US" } };
        if (Array.isArray(inp.components) && inp.components.length) payload.template.components = inp.components;
      } else {
        payload.type = "text";
        payload.text = { body: String(inp.body || ""), preview_url: true };
      }
      const r = await fetch(GRAPH + "/" + c.phone_id + "/messages", { method: "POST", headers: { Authorization: "Bearer " + c.token, "Content-Type": "application/json" }, body: JSON.stringify(payload) });
      const j = await r.json().catch(() => ({}));
      if (r.ok && j.messages && j.messages[0]) {
        await rpc("wa_send_done", { p_msg_id: beg.msg_id, p_wamid: j.messages[0].id, p_status: "sent", p_err: null }, true);
        return json({ ok: true, wamid: j.messages[0].id });
      }
      const err = (j.error && (j.error.error_user_title || j.error.message)) || ("HTTP " + r.status);
      await rpc("wa_send_done", { p_msg_id: beg.msg_id, p_wamid: null, p_status: "failed", p_err: String(err).slice(0, 180) }, true);
      return json({ error: err });
    }

    // the remaining ops just need a valid WA user session (api_wa_status throws otherwise)
    const st = await rpc("api_wa_status", { p_token: token });

    if (op === "templates") {
      const c = await cfg();
      if (!c.waba_id) return json({ error: "WABA id nahi daali" });
      const r = await fetch(GRAPH + "/" + c.waba_id + "/message_templates?limit=200&fields=name,status,category,language,components", { headers: { Authorization: "Bearer " + c.token } });
      const j = await r.json().catch(() => ({}));
      if (!r.ok) return json({ error: (j.error && j.error.message) || ("HTTP " + r.status) });
      return json({ ok: true, templates: j.data || [] });
    }

    if (op === "test") {
      const c = await cfg();
      const r = await fetch(GRAPH + "/" + c.phone_id + "?fields=display_phone_number,verified_name,quality_rating,code_verification_status", { headers: { Authorization: "Bearer " + c.token } });
      const j = await r.json().catch(() => ({}));
      if (!r.ok) return json({ error: (j.error && j.error.message) || ("HTTP " + r.status) });
      return json({ ok: true, phone: j });
    }

    if (op === "media") {
      const c = await cfg();
      const r = await fetch(GRAPH + "/" + encodeURIComponent(String(inp.media_id || "")), { headers: { Authorization: "Bearer " + c.token } });
      const j = await r.json().catch(() => ({}));
      if (!r.ok || !j.url) return json({ error: "media not found" }, 404);
      const f = await fetch(j.url, { headers: { Authorization: "Bearer " + c.token } });
      if (!f.ok) return json({ error: "media fetch failed" }, 502);
      return new Response(f.body, { status: 200, headers: { ...CORS, "Content-Type": f.headers.get("content-type") || j.mime_type || "application/octet-stream", "Cache-Control": "private, max-age=86400" } });
    }

    return json({ error: "BAD_OP", status: st && st.configured });
  } catch (e) {
    return json({ error: String((e as Error).message || e).slice(0, 160) });
  }
});

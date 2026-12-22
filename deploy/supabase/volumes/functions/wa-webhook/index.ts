// WhatsApp Cloud API (Meta) webhook: GET verify handshake + POST inbound messages / statuses -> our DB.
const SB = "http://api-gw:8000";
const BASE = SB + "/rest/v1/rpc/";
const SR = () => Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
async function srv(fn: string, body: unknown) {
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: SR(), Authorization: "Bearer " + SR(), "Content-Type": "application/json" }, body: JSON.stringify(body) });
  if (!r.ok) { console.log(fn + " " + r.status + " " + (await r.text()).slice(0, 200)); return null; }
  return r.json().catch(() => null);
}
let cfg: any = null, cfgAt = 0;
async function config() { if (cfg && Date.now() - cfgAt < 60000) return cfg; cfg = await srv("wa_cfg_srv", {}); cfgAt = Date.now(); return cfg; }

async function validSig(secret: string, raw: string, header: string | null): Promise<boolean> {
  if (!secret) return true;              // signature check only enforced when app secret is configured
  if (!header || !header.startsWith("sha256=")) return false;
  try {
    const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
    const mac = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(raw));
    const hex = [...new Uint8Array(mac)].map((b) => b.toString(16).padStart(2, "0")).join("");
    return ("sha256=" + hex) === header;
  } catch (_) { return false; }
}

// pull a readable body + media fields out of one Meta message object
function parseMsg(m: any): any {
  const o: any = { wamid: m.id, at: m.timestamp ? new Date(Number(m.timestamp) * 1000).toISOString() : null, kind: m.type || "text" };
  const t = m.type;
  if (t === "text") o.body = m.text?.body;
  else if (t === "image" || t === "sticker") { o.media_id = m[t]?.id; o.media_mime = m[t]?.mime_type; o.body = m.image?.caption; }
  else if (t === "document") { o.media_id = m.document?.id; o.media_mime = m.document?.mime_type; o.media_name = m.document?.filename; o.body = m.document?.caption; }
  else if (t === "audio" || t === "voice") { o.media_id = m.audio?.id; o.media_mime = m.audio?.mime_type; o.kind = "audio"; }
  else if (t === "video") { o.media_id = m.video?.id; o.media_mime = m.video?.mime_type; o.body = m.video?.caption; }
  else if (t === "location") o.body = "📍 " + [m.location?.name, m.location?.address, (m.location?.latitude + "," + m.location?.longitude)].filter(Boolean).join(" · ");
  else if (t === "button") o.body = m.button?.text;
  else if (t === "interactive") o.body = m.interactive?.button_reply?.title || m.interactive?.list_reply?.title || m.interactive?.nfm_reply?.response_json;
  else if (t === "contacts") o.body = "[contact card]";
  else if (t === "reaction") o.body = (m.reaction?.emoji || "") + " (reaction)";
  else o.body = "[" + t + "]";
  return o;
}

Deno.serve(async (req: Request) => {
  const url = new URL(req.url);
  if (req.method === "GET") {
    const c = await config();
    const mode = url.searchParams.get("hub.mode"), tok = url.searchParams.get("hub.verify_token"), ch = url.searchParams.get("hub.challenge");
    if (mode === "subscribe" && c && tok && tok === c.verify_token) return new Response(ch || "", { status: 200 });
    return new Response("forbidden", { status: 403 });
  }
  if (req.method !== "POST") return new Response("ok", { status: 200 });
  const raw = await req.text();
  try {
    const c = await config();
    if (c && c.app_secret && !(await validSig(c.app_secret, raw, req.headers.get("x-hub-signature-256")))) {
      console.log("bad signature"); return new Response("ok", { status: 200 });   // ack but ignore
    }
    const body = JSON.parse(raw);
    for (const entry of body.entry || []) {
      for (const ch of entry.changes || []) {
        const v = ch.value || {};
        const names: Record<string, string> = {};
        for (const ct of v.contacts || []) if (ct.wa_id) names[ct.wa_id] = ct.profile?.name || "";
        for (const m of v.messages || []) {
          const o = parseMsg(m);
          o.wa_id = m.from; o.name = names[m.from] || null;
          await srv("wa_in_message", { p: o });
        }
        for (const s of v.statuses || []) {
          await srv("wa_in_status", { p: { wamid: s.id, status: s.status, err: (s.errors && s.errors[0] && (s.errors[0].title || s.errors[0].message)) || null } });
        }
      }
    }
  } catch (e) { console.log("wa-webhook " + String(e).slice(0, 200)); }
  return new Response("ok", { status: 200 });   // always 200 fast so Meta does not retry-storm
});

// Nightly backup of all app tables -> Google Drive (via the owner's Google Apps Script web app).
// mode=daily: all data, photos/files replaced by "[file]" (small, plain .json)
// mode=full : everything incl. photos (.json.gz), run weekly.
const CRON_SECRET = "374e80cc27b685d35a4244e8a03a55c6";
const DRIVE_KEY = "7da2d08194387e3f5ce4e24952a57fea";
const BASE = "http://api-gw:8000/rest/v1/rpc/";
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { "Content-Type": "application/json" } });

async function srpc(fn: string, body: unknown) {
  const sr = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: sr, Authorization: "Bearer " + sr, "Content-Type": "application/json" }, body: JSON.stringify(body) });
  const t = await r.text();
  if (!r.ok) throw new Error(fn + " " + r.status + " " + t.slice(0, 200));
  return t ? JSON.parse(t) : null;
}
function b64(u8: Uint8Array): string {
  let s = ""; const C = 0x8000;
  for (let i = 0; i < u8.length; i += C) s += String.fromCharCode(...u8.subarray(i, i + C));
  return btoa(s);
}
async function gzip(text: string): Promise<Uint8Array> {
  const cs = new CompressionStream("gzip");
  const out = new Response(new Blob([text]).stream().pipeThrough(cs));
  return new Uint8Array(await out.arrayBuffer());
}
async function fetchTable(n: string, full: boolean): Promise<unknown[]> {
  const all: unknown[] = [];
  let lim = full ? 20 : 200;
  for (let off = 0; ;) {
    let part: unknown[];
    try { part = await srpc("backup_table", { p_name: n, p_offset: off, p_limit: lim, p_strip: !full }); }
    catch (e) { if (String(e).includes("57014") && lim > 1) { lim = Math.max(1, Math.floor(lim / 4)); continue; } throw e; }
    for (const r of part) all.push(r);
    off += part.length;
    if (part.length < lim) break;
  }
  return all;
}

Deno.serve(async (req: Request) => {
  const u = new URL(req.url);
  if (u.searchParams.get("secret") !== CRON_SECRET) return json({ error: "FORBIDDEN" }, 403);
  let mode = u.searchParams.get("mode") || "auto";
  const dry = u.searchParams.get("dry") === "1";
  const now = new Date(Date.now() + 19800000); // IST
  if (mode === "auto") mode = now.getUTCDay() === 0 ? "full" : "daily";
  const full = mode === "full";
  const stamp = now.toISOString().slice(0, 16).replace("T", "_").replace(":", "");
  let tables = 0, rows = 0;
  try {
    const url: string | null = await srpc("backup_url_get", {});
    if (!url && !dry) { await srpc("backup_log_add", { p_mode: mode, p_ok: false, p_bytes: 0, p_tables: 0, p_rows: 0, p_info: "NO_DRIVE_URL" }); return json({ ok: false, error: "NO_DRIVE_URL" }); }
    const names: string[] = await srpc("backup_tables", {});
    const data: Record<string, unknown[]> = {};
    for (const n of names) { data[n] = await fetchTable(n, full); tables++; rows += data[n].length; }
    const doc = JSON.stringify({ app: "Sahara Bazaar Control Center", project: "bthjvebqdfqecgifseeo", mode, created_ist: now.toISOString().replace("Z", "+05:30"), tables, rows, data });
    let payload: string, mime: string, name: string, bytes: number;
    if (full) { const gz = await gzip(doc); payload = b64(gz); mime = "application/gzip"; name = `sahara-backup-FULL-${stamp}.json.gz`; bytes = gz.length; }
    else { const raw = new TextEncoder().encode(doc); payload = b64(raw); mime = "application/json"; name = `sahara-backup-${stamp}.json`; bytes = raw.length; }
    if (dry) return json({ ok: true, dry: true, mode, name, bytes, tables, rows });
    const r = await fetch(url!, { method: "POST", headers: { "Content-Type": "text/plain" }, body: JSON.stringify({ key: DRIVE_KEY, name, mime, data: payload, keep_days: 60 }), redirect: "follow" });
    const t = await r.text();
    let ok = r.ok; let info = t.slice(0, 300);
    try { const j = JSON.parse(t); ok = !!j.ok; info = JSON.stringify(j).slice(0, 300); } catch (_) { ok = false; }
    await srpc("backup_log_add", { p_mode: mode, p_ok: ok, p_bytes: bytes, p_tables: tables, p_rows: rows, p_info: name + " " + info });
    return json({ ok, mode, name, bytes, tables, rows, info });
  } catch (e) {
    const m = String(e).slice(0, 300);
    try { await srpc("backup_log_add", { p_mode: mode, p_ok: false, p_bytes: 0, p_tables: tables, p_rows: rows, p_info: m }); } catch (_) { /* ignore */ }
    return json({ ok: false, error: m }, 500);
  }
});

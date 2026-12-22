import { createClient } from "jsr:@supabase/supabase-js@2";

const sb = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, { auth: { persistSession: false } });
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type, x-webhook-token, authorization, apikey", "Access-Control-Allow-Methods": "POST, GET, OPTIONS" };
const out = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { ...CORS, "content-type": "application/json" } });

type Row = Record<string, any>;
const nk = (s: string) => String(s).toLowerCase().replace(/[^a-z0-9]/g, "");
function flat(o: any, p = "", acc: Row = {}): Row {
  if (Array.isArray(o)) { acc[p] = o; o.forEach((v, i) => flat(v, p ? `${p}.${i}` : String(i), acc)); }
  else if (o && typeof o === "object") { for (const k in o) flat(o[k], p ? `${p}.${k}` : k, acc); }
  else acc[p] = o;
  return acc;
}
function pick(f: Row, aliases: string[]): any {
  const keys = Object.keys(f).map((k) => ({ k, last: nk(k.split(".").pop() || ""), full: nk(k) }));
  for (const a of aliases) {
    const n = nk(a);
    for (const x of keys) {
      const v = f[x.k];
      if ((x.last === n || x.full === n) && v !== null && v !== undefined && v !== "" && typeof v !== "object") return v;
    }
  }
  return undefined;
}
function toDate(v: any): string | null {
  if (!v) return null; const s = String(v).trim();
  let m = s.match(/^(\d{4})-(\d{2})-(\d{2})/); if (m) return `${m[1]}-${m[2]}-${m[3]}`;
  m = s.match(/^(\d{1,2})[\/\-.](\d{1,2})[\/\-.](\d{4})/); if (m) return `${m[3]}-${m[2].padStart(2, "0")}-${m[1].padStart(2, "0")}`;
  const t = Date.parse(s); return isNaN(t) ? null : new Date(t).toISOString().slice(0, 10);
}
function toTs(v: any): string | null {
  if (!v) return null; if (typeof v === "number") return new Date(v < 1e12 ? v * 1000 : v).toISOString();
  const s = String(v).trim(); if (/^\d{10,13}$/.test(s)) return toTs(Number(s));
  const t = Date.parse(s); return isNaN(t) ? null : new Date(t).toISOString();
}
function normPhone(v: any): string | null {
  if (v === undefined || v === null || v === "") return null;
  const d = String(v).replace(/[^\d]/g, ""); if (!d) return null;
  if (d.length === 10) return "+91" + d; if (d.length === 12 && d.startsWith("91")) return "+" + d;
  if (d.length === 11 && d.startsWith("0")) return "+91" + d.slice(1);
  return "+" + d;
}
const istToday = () => new Date(Date.now() + 5.5 * 3600e3).toISOString().slice(0, 10);
const num = (v: any) => { const n = Number(String(v ?? "").replace(/[^\d.\-]/g, "")); return isFinite(n) ? n : 0; };

const A = {
  name: ["guestname", "customername", "fullname", "leadname", "bookername", "contactname", "primaryguestname", "name"],
  first: ["firstname", "givenname", "guestfirstname"], last: ["lastname", "surname", "familyname", "guestlastname"],
  phone: ["phone", "mobile", "mobilenumber", "phonenumber", "contactnumber", "guestphone", "customerphone", "telephone", "msisdn", "whatsapp", "contactno", "mobileno"],
  email: ["email", "emailaddress", "guestemail", "customeremail", "emailid"],
  ref: ["reservationid", "bookingid", "bookingreference", "bookingref", "confirmationnumber", "confirmationno", "reservationnumber", "reference", "referenceid", "leadid", "enquiryid", "orderid", "id"],
  cin: ["checkin", "checkindate", "arrival", "arrivaldate", "startdate", "fromdate"],
  cout: ["checkout", "checkoutdate", "departure", "departuredate", "enddate", "todate"],
  guests: ["guests", "guestcount", "numberofguests", "noofguests", "pax", "totalguests", "adults"],
  room: ["roomtype", "roomname", "roomcategory", "room", "rateplan"],
  amount: ["totalamount", "grandtotal", "bookingamount", "netamount", "totalprice", "totalcost", "amount", "price"],
  status: ["bookingstatus", "reservationstatus", "leadstatus", "status", "action", "eventtype"],
  msg: ["message", "remarks", "specialrequest", "specialrequests", "comments", "requirement", "enquiry", "query", "note", "notes"],
  campaign: ["campaign", "campaignname", "campaignid", "utmcampaign"],
  // calls
  caller: ["callernumber", "customernumber", "customerphonenumber", "callerid", "caller", "from", "ani", "cli", "callfrom", "src", "customerno", "phone", "mobile"],
  tracking: ["trackingnumber", "trackingphonenumber", "virtualnumber", "businessnumber", "dnis", "calledno", "called", "did", "callto", "to", "destination"],
  dur: ["callduration", "conversationduration", "talktime", "billsec", "durationsec", "duration"],
  cstat: ["callstatus", "dialcallstatus", "disposition", "calltype", "answered", "status"],
  rec: ["recordingurl", "recordinglink", "callrecording", "resourceurl", "audiourl", "recording"],
  start: ["starttime", "callstarttime", "calltime", "startedat", "calldate", "datetime", "timestamp", "createdat"],
  dir: ["direction", "calldirection"], cname: ["callername", "customername", "name"], callid: ["callsid", "callid", "uniqueid", "uuid", "id"],
};

const CH_NAME: Record<string, string> = {};

function normalize(ch: Row, body: Row): Row | { skip: string } {
  const f = flat(body);
  const code = ch.code as string, nowIso = new Date().toISOString();
  let r: Row = { source: code, lead_type: "enquiry", stage: "new", interest: "room", raw: body };
  const notes: string[] = [`Via ${ch.name}`];
  const txt = JSON.stringify(body).toLowerCase();

  if (ch.adapter === "google_lead_form") {
    const cols: Row = {}; const extra: string[] = [];
    for (const c of (body.user_column_data || [])) {
      const id = String(c.column_id || c.column_name || "").toUpperCase(); const val = c.string_value ?? c.value ?? "";
      if (id) cols[id] = val; if (!/^(FULL_NAME|FIRST_NAME|LAST_NAME|EMAIL|PHONE_NUMBER)$/.test(id) && val) extra.push(`${c.column_name || id}: ${val}`);
    }
    r.name = cols.FULL_NAME || [cols.FIRST_NAME, cols.LAST_NAME].filter(Boolean).join(" ") || "Google lead";
    r.phone = normPhone(cols.PHONE_NUMBER); r.email = cols.EMAIL || null;
    r.channel_ref = body.lead_id ? String(body.lead_id) : null;
    r.lead_type = "form"; r.campaign = body.campaign_id ? String(body.campaign_id) : null;
    if (body.is_test) notes.push("TEST LEAD from Google");
    notes.push(...extra);
  } else if (ch.adapter === "call") {
    const phone = normPhone(pick(f, A.caller)); if (!phone) return { skip: "no caller number" };
    const dur = Math.round(num(pick(f, A.dur)));
    const rawStat = String(pick(f, A.cstat) ?? "").toLowerCase();
    let status: string;
    if (/voicemail/.test(rawStat)) status = "voicemail";
    else if (/miss|no.?answer|unanswer|busy|fail|cancel|abandon|not.?connect/.test(rawStat) || rawStat === "false" || rawStat === "0") status = "missed";
    else if (/answer|complete|connect|success|true|1/.test(rawStat)) status = "answered";
    else status = dur > 0 ? "answered" : "missed";
    const at = toTs(pick(f, A.start)) || nowIso;
    const dir = String(pick(f, A.dir) ?? "inbound").toLowerCase();
    r.name = String(pick(f, A.cname) ?? "") || `Caller ${phone}`;
    if (r.name === phone) r.name = `Caller ${phone}`;
    r.phone = phone; r.lead_type = "call"; r.call_status = status; r.call_duration_sec = dur; r.call_at = at;
    r.call_recording_url = pick(f, A.rec) || null; r.call_number = normPhone(pick(f, A.tracking)); r.campaign = pick(f, A.campaign) || null;
    const cid = pick(f, A.callid);
    r.channel_ref = cid ? String(cid) : `${phone}|${at}`;
    notes.push(`${dir.includes("out") ? "Outbound" : "Inbound"} call - ${status}${dur ? `, ${Math.floor(dur / 60)}m ${dur % 60}s` : ""}`);
  } else {
    let name = pick(f, A.name);
    if (!name) { const fn = pick(f, A.first), ln = pick(f, A.last); name = [fn, ln].filter(Boolean).join(" "); }
    r.name = String(name || "").trim() || `${ch.name} guest`;
    r.phone = normPhone(pick(f, A.phone)); r.email = pick(f, A.email) || null;
    const ref = pick(f, A.ref); r.channel_ref = ref ? String(ref) : null;
    r.check_in = toDate(pick(f, A.cin)); r.check_out = toDate(pick(f, A.cout));
    const g = Math.round(num(pick(f, A.guests))); r.guests_count = g > 0 ? g : null;
    r.room_type = pick(f, A.room) ? String(pick(f, A.room)) : null;
    const amt = num(pick(f, A.amount)); r.expected_value = amt > 0 ? amt : 0;
    r.campaign = pick(f, A.campaign) || null;
    const status = String(pick(f, A.status) ?? "").toLowerCase();
    const msg = pick(f, A.msg);
    const isBooking = ch.kind === "ota" && !!r.check_in && !/enquir|inquir|lead|message|query/.test(status);
    if (/cancel|no.?show|void|reject|declin/.test(status)) { r.stage = "lost"; notes.push(`Status: ${status}`); r._cancel = true; }
    else if (isBooking) { r.lead_type = "booking"; r.stage = "won"; if (status) notes.push(`Status: ${status}`); }
    else if (ch.kind === "social" || /message|chat/.test(status)) r.lead_type = "message";
    if (r.channel_ref) notes.push(`Ref: ${r.channel_ref}`);
    if (r.room_type) notes.push(`Room: ${r.room_type}`);
    if (r.guests_count) notes.push(`Guests: ${r.guests_count}`);
    if (r.check_in) notes.push(`Stay: ${r.check_in}${r.check_out ? " to " + r.check_out : ""}`);
    if (msg) notes.push(String(msg).slice(0, 500));
  }
  if (/banquet|wedding|marriage|party|conference|function|reception|birthday|event hall/.test(txt)) r.interest = "banquet";
  else if (/corporate|company|gst|business trip/.test(txt) && ch.kind === "corporate") r.interest = "corporate";
  else if (/long.?stay|monthly|month stay/.test(txt)) r.interest = "long_stay";
  r.notes = notes.join("\n");
  if (r.stage === "new" && (r.lead_type !== "call" || r.call_status !== "answered")) r.follow_up_date = istToday();
  return r;
}

async function save(ch: Row, r: Row) {
  const sentRaw = r.raw; const cancel = r._cancel; delete r._cancel;
  // repeat caller: merge into an open lead
  if (r.lead_type === "call" && r.phone) {
    const last10 = r.phone.replace(/\D/g, "").slice(-10);
    const dupRef = await sb.from("ht_leads").select("id").eq("source", r.source).eq("channel_ref", r.channel_ref).maybeSingle();
    if (dupRef.data) return { action: "duplicate", id: dupRef.data.id };
    const since = new Date(Date.now() - 7 * 864e5).toISOString();
    const ex = await sb.from("ht_leads").select("id,stage").like("phone", `%${last10}`).not("stage", "in", "(won,lost)").gte("created_at", since).order("created_at", { ascending: false }).limit(1);
    if (ex.data && ex.data[0]) {
      const id = ex.data[0].id;
      await sb.from("ht_leads").update({ call_status: r.call_status, call_duration_sec: r.call_duration_sec, call_at: r.call_at, call_recording_url: r.call_recording_url, call_number: r.call_number, updated_at: new Date().toISOString(), follow_up_date: r.call_status === "answered" ? undefined : istToday() }).eq("id", id);
      await sb.from("ht_lead_activities").insert({ lead_id: id, note: `Repeat call via ${ch.name}: ${r.call_status}${r.call_duration_sec ? `, ${r.call_duration_sec}s` : ""}`, created_by: "System" });
      return { action: "merged", id };
    }
  }
  if (r.channel_ref) {
    const ex = await sb.from("ht_leads").select("id,stage").eq("source", r.source).eq("channel_ref", r.channel_ref).maybeSingle();
    if (ex.data) {
      const patch: Row = { updated_at: new Date().toISOString(), raw: sentRaw };
      if (cancel) patch.stage = "lost";
      for (const k of ["check_in", "check_out", "guests_count", "room_type"]) if (r[k]) patch[k] = r[k];
      if (r.expected_value > 0) patch.expected_value = r.expected_value;
      await sb.from("ht_leads").update(patch).eq("id", ex.data.id);
      await sb.from("ht_lead_activities").insert({ lead_id: ex.data.id, note: cancel ? `Cancelled by ${ch.name}` : `Updated by ${ch.name}`, created_by: "System" });
      return { action: "updated", id: ex.data.id };
    }
  }
  const ins = await sb.from("ht_leads").insert(r).select("id").single();
  if (ins.error) throw new Error(ins.error.message);
  await sb.from("ht_lead_activities").insert({ lead_id: ins.data.id, note: `Lead received from ${ch.name}`, created_by: "System" });
  return { action: "created", id: ins.data.id };
}

async function readBody(req: Request): Promise<any> {
  const t = await req.text(); if (t.length > 300000) throw new Error("payload too large");
  if (!t.trim()) return {};
  const ct = req.headers.get("content-type") || "";
  if (ct.includes("application/x-www-form-urlencoded")) { const o: Row = {}; new URLSearchParams(t).forEach((v, k) => (o[k] = v)); return o; }
  try { return JSON.parse(t); } catch { const o: Row = {}; new URLSearchParams(t).forEach((v, k) => (o[k] = v)); if (Object.keys(o).length) return o; throw new Error("body is not JSON"); }
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response(null, { headers: CORS });
  const url = new URL(req.url);
  const parts = url.pathname.split("/").filter(Boolean); // [lead-webhook, code]
  const code = (parts[1] || url.searchParams.get("channel") || "").toLowerCase();
  if (!code) return out({ ok: false, error: "channel missing: POST /lead-webhook/<channel_code>" }, 400);
  const { data: ch } = await sb.from("ht_channels").select("*").eq("code", code).maybeSingle();
  let body: any = {};
  try { if (req.method === "POST") body = await readBody(req); } catch (e) { return out({ ok: false, error: String((e as Error).message) }, 400); }
  const auth = (req.headers.get("authorization") || "").replace(/^Bearer\s+/i, "");
  const given = req.headers.get("x-webhook-token") || url.searchParams.get("token") || (body && body.google_key) || auth || "";
  if (!ch || given.length !== ch.webhook_token.length || !crypto.subtle || given !== ch.webhook_token) return out({ ok: false, error: "invalid channel or token" }, 401);
  if (!ch.enabled) return out({ ok: false, error: "channel disabled" }, 403);
  if (req.method === "GET") return out({ ok: true, channel: ch.code, name: ch.name, message: "connection ok" });

  let rows: any[] = [];
  if (Array.isArray(body)) rows = body;
  else { const k = ["leads", "bookings", "reservations", "calls", "items", "data"].find((x) => Array.isArray(body?.[x])); rows = k ? body[k] : [body]; }
  rows = rows.slice(0, 200);
  const results: Row[] = [];
  for (const b of rows) {
    try {
      const n = normalize(ch, b);
      if ((n as any).skip) { results.push({ ok: false, error: (n as any).skip }); await sb.from("ht_webhook_log").insert({ channel_code: code, ok: false, message: (n as any).skip, payload: b }); continue; }
      const res = await save(ch, n as Row);
      results.push({ ok: true, ...res });
      await sb.from("ht_webhook_log").insert({ channel_code: code, ok: true, action: res.action, lead_id: res.id, payload: b });
    } catch (e) {
      const m = String((e as Error).message); results.push({ ok: false, error: m });
      await sb.from("ht_webhook_log").insert({ channel_code: code, ok: false, message: m, payload: b });
    }
  }
  const okAll = results.every((x) => x.ok);
  return out({ ok: okAll, count: results.length, results }, okAll ? 200 : 207);
});

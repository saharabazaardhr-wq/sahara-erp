import { createClient } from "jsr:@supabase/supabase-js@2";

const sb = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, { auth: { persistSession: false } });
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type", "Access-Control-Allow-Methods": "POST, OPTIONS" };
const out = (o: unknown, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { ...CORS, "content-type": "application/json" } });
const clean = (v: unknown, n: number) => String(v ?? "").replace(/[\u0000-\u001f\u007f<>]/g, " ").replace(/\s+/g, " ").trim().slice(0, n);
const istToday = () => new Date(Date.now() + 5.5 * 3600e3).toISOString().slice(0, 10);
const okDate = (v: unknown) => { const s = String(v ?? ""); return /^\d{4}-\d{2}-\d{2}$/.test(s) && !isNaN(Date.parse(s)) ? s : null; };

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response(null, { headers: CORS });
  if (req.method !== "POST") return out({ ok: false, error: "POST only" }, 405);
  let b: Record<string, unknown>;
  try { const t = await req.text(); if (t.length > 20000) return out({ ok: false, error: "too large" }, 413); b = JSON.parse(t); } catch { return out({ ok: false, error: "invalid request" }, 400); }
  if (clean(b.company_site, 50)) return out({ ok: true }); // honeypot: bots fill this hidden field

  const name = clean(b.name, 80);
  const digits = String(b.phone ?? "").replace(/\D/g, "");
  const last10 = digits.slice(-10);
  if (name.length < 2) return out({ ok: false, error: "Please enter your name." }, 422);
  if (last10.length !== 10 || digits.length > 13) return out({ ok: false, error: "Please enter a valid 10-digit mobile number." }, 422);
  const phone = "+91" + last10;
  const email = clean(b.email, 100); if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return out({ ok: false, error: "Please check the email address." }, 422);
  const kind = ["room", "banquet", "corporate"].includes(String(b.kind)) ? String(b.kind) : "room";
  const check_in = okDate(b.check_in), check_out = okDate(b.check_out), event_date = okDate(b.event_date);
  if (check_in && check_out && check_out <= check_in) return out({ ok: false, error: "Check-out must be after check-in." }, 422);
  const g = Math.round(Number(b.guests)); const guests = g > 0 && g <= 500 ? g : null;
  const message = clean(b.message, 800);
  const roomType = clean(b.room_type, 40);

  // abuse guard: overall hourly cap
  const hourAgo = new Date(Date.now() - 3600e3).toISOString();
  const { count } = await sb.from("ht_leads").select("id", { count: "exact", head: true }).eq("source", "website").gte("created_at", hourAgo);
  if ((count ?? 0) >= 40) return out({ ok: false, error: "Too many requests right now. Please call us." }, 429);

  // same person enquiring again within a day: add to the existing lead instead of duplicating
  const dayAgo = new Date(Date.now() - 864e5).toISOString();
  const ex = await sb.from("ht_leads").select("id").eq("source", "website").like("phone", `%${last10}`).gte("created_at", dayAgo).limit(1);
  const summary = [message, roomType && `Room: ${roomType}`, check_in && `Stay: ${check_in}${check_out ? " to " + check_out : ""}`, event_date && `Event date: ${event_date}`, guests && `Guests: ${guests}`].filter(Boolean).join(" | ");
  if (ex.data && ex.data[0]) {
    await sb.from("ht_lead_activities").insert({ lead_id: ex.data[0].id, note: `Enquired again on website. ${summary}`.slice(0, 900), created_by: "Website" });
    return out({ ok: true });
  }
  const notes = ["Via Hotel Website", roomType && `Room: ${roomType}`, check_in && `Stay: ${check_in}${check_out ? " to " + check_out : ""}`, event_date && `Event date: ${event_date}`, guests && `Guests: ${guests}`, message].filter(Boolean).join("\n");
  const ins = await sb.from("ht_leads").insert({ name, phone, email: email || null, source: "website", lead_type: "form", interest: kind, stage: "new", check_in, check_out, event_date, guests_count: guests, room_type: roomType || null, follow_up_date: istToday(), notes, raw: { form: { name, phone, email, kind, check_in, check_out, event_date, guests, roomType, message } } }).select("id").single();
  if (ins.error) return out({ ok: false, error: "Could not save your enquiry. Please call us." }, 500);
  await sb.from("ht_lead_activities").insert({ lead_id: ins.data.id, note: "Lead received from Hotel Website", created_by: "Website" });
  return out({ ok: true });
});

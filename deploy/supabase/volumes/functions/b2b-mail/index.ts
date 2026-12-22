import { createClient } from "npm:@supabase/supabase-js@2";
import { SMTPClient } from "https://deno.land/x/denomailer@1.6.0/mod.ts";
import { buildPdf } from "./pdf.ts";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, content-type, apikey, x-client-info" };
const json = (o: unknown, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { ...cors, "Content-Type": "application/json" } });
const b64 = (u: Uint8Array) => { let s = ""; for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode(...u.subarray(i, i + 0x8000)); return btoa(s); };
const LABEL: Record<string, string> = { quote: "Quotation", invoice: "Invoice", receipt: "Receipt" };

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });

  // preview: render a PDF from data supplied in the request (reads nothing from the database)
  if (req.method === "POST") {
    let body: any = null;
    try { body = await req.clone().json(); } catch (_) { /* no body */ }
    if (body?.preview) {
      try {
        const pdf = await buildPdf(body.preview.lead || {}, body.preview.items || [], body.preview.kind || "quote");
        return json({ ok: true, bytes: pdf.length, b64: b64(pdf) });
      } catch (e) { return json({ ok: false, error: String((e as any)?.message || e) }, 500); }
    }
  }

  const user = Deno.env.get("GMAIL_USER") || "saharahomestay.dhr@gmail.com";
  const pass = (Deno.env.get("GMAIL_APP_PASSWORD") || "").replace(/\s+/g, "");
  const sb = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  const { data: rows, error } = await sb.from("b2b_email_log").select("*").eq("status", "queued").lt("attempts", 5).order("created_at").limit(20);
  if (error) return json({ ok: false, error: error.message }, 500);
  if (!rows?.length) return json({ ok: true, sent: 0, queued: 0 });
  if (!pass) return json({ ok: false, sent: 0, queued: rows.length, reason: "GMAIL_APP_PASSWORD not set" });
  const client = new SMTPClient({ connection: { hostname: "smtp.gmail.com", port: 465, tls: true, auth: { username: user, password: pass } } });
  let sent = 0, failed = 0;
  for (const r of rows) {
    try {
      const attachments: any[] = [];
      if (r.attach_kind) {
        const { data: lead, error: le } = await sb.from("b2b_leads").select("*").eq("id", r.lead_id).single();
        if (le || !lead) throw new Error("PDF: lead not found");
        const { data: items } = await sb.from("b2b_quote_items").select("*").eq("lead_id", r.lead_id).order("sort");
        const pdf = await buildPdf(lead, items || [], r.attach_kind);
        const nm = `${LABEL[r.attach_kind] || "Document"}-${lead.lead_no}.pdf`;
        attachments.push({ filename: nm, content: b64(pdf), encoding: "base64", contentType: "application/pdf" });
      }
      await client.send({ from: `Sahara Homestay PG <${user}>`, to: r.to_addr, cc: r.cc_addr || undefined, subject: r.subject, content: "Please view this email in an HTML-capable client.", html: r.body_html, attachments });
      await sb.from("b2b_email_log").update({ status: "sent", sent_at: new Date().toISOString(), attempts: r.attempts + 1, error: null }).eq("id", r.id);
      sent++;
    } catch (e) {
      await sb.from("b2b_email_log").update({ attempts: r.attempts + 1, error: String((e as any)?.message || e).slice(0, 300), status: r.attempts + 1 >= 5 ? "failed" : "queued" }).eq("id", r.id);
      failed++;
    }
  }
  try { await client.close(); } catch (_) { /* ignore */ }
  return json({ ok: true, sent, failed });
});

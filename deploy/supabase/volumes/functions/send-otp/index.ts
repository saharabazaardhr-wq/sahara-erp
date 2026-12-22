import { createClient } from "jsr:@supabase/supabase-js@2";

// Sends a PIN-reset OTP to the employee's registered mobile through Sent (WhatsApp / SMS).
// The OTP is generated in the database and is never returned to the browser or written to logs.
// Key: edge secret SENT_API_KEY, else Vault secret 'sent_api_key'.
const admin = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
const TEMPLATE = Deno.env.get("SENT_OTP_TEMPLATE_ID") ?? "810b96a4-eeed-47ad-a4c6-3de38311efdc";
const PARAM = Deno.env.get("SENT_OTP_PARAM") ?? "var_1";
let cached = Deno.env.get("SENT_API_KEY") ?? "";
async function sentKey(): Promise<string> {
  if (cached) return cached;
  const { data } = await admin.rpc("sent_key_get");
  cached = typeof data === "string" ? data : "";
  return cached;
}

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response(null, { headers: cors });
  if (req.method !== "POST") return json({ ok: false, error: "METHOD" }, 405);
  let login = "";
  try { login = String((await req.json()).login ?? "").slice(0, 40); } catch { return json({ ok: false, error: "BAD_REQUEST" }, 400); }
  if (login.trim().length < 3) return json({ ok: false, error: "BAD_REQUEST" }, 400);
  const KEY = await sentKey();
  if (!KEY) return json({ ok: false, error: "NOT_CONFIGURED" });

  const { data, error } = await admin.rpc("api_otp_issue", { p_login: login });
  if (error || !data) return json({ ok: false, error: "FAILED" });
  if (!data.ok) {
    if (data.error === "WAIT" || data.error === "LIMIT") return json({ ok: false, error: data.error });
    return json({ ok: true });
  }

  const to = "+91" + String(data.phone).replace(/\D/g, "").slice(-10);
  let res: Response;
  try {
    res = await fetch("https://api.sent.dm/v3/messages", {
      method: "POST",
      headers: { "x-api-key": KEY, "Content-Type": "application/json" },
      body: JSON.stringify({ to: [to], template: { id: TEMPLATE, parameters: { [PARAM]: data.code } } }),
    });
  } catch (_e) {
    return json({ ok: false, error: "SEND_FAILED" });
  }
  if (!res.ok) {
    let code = "";
    try { code = (await res.json())?.error?.code ?? ""; } catch { /* ignore */ }
    console.error("sent send failed", res.status, code);
    return json({ ok: false, error: code === "BUSINESS_003" ? "NO_BALANCE" : "SEND_FAILED" });
  }
  return json({ ok: true });
});

// AI work-coach nudges: staff on duty with pending required tasks get a short personal push; managers get a summary.
// Called by pg_cron with ?secret=...; dry=1 returns the messages without sending.
const SECRET = "3aef8ae6b7bbf06a003d9a5821cbe79c1d1b7922";
const BASE = "http://api-gw:8000/rest/v1/rpc/";
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { "Content-Type": "application/json" } });

async function srpc(fn: string, body: unknown) {
  const sr = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: sr, Authorization: "Bearer " + sr, "Content-Type": "application/json" }, body: JSON.stringify(body) });
  const t = await r.text();
  if (!r.ok) throw new Error(fn + " " + r.status + " " + t.slice(0, 200));
  return t ? JSON.parse(t) : null;
}

function plain(s: any) {
  const n = s.next || [], first = n[0];
  return { emp: s.emp, pending: s.pending, title: `📋 ${s.name}, ${s.pending} kaam baaki`, body: first ? `Agla kaam: ${first.title}${first.slot ? " (" + first.slot + ")" : ""}. Done karke app me tick karein 👍` : "App kholkar Today's Work dekhein." };
}

Deno.serve(async (req: Request) => {
  const u = new URL(req.url);
  if (u.searchParams.get("secret") !== SECRET) return json({ error: "FORBIDDEN" }, 403);
  const dry = u.searchParams.get("dry") === "1";
  try {
    const d = await srpc("ai_nudge_data", {});
    const staff: any[] = d.staff || [];
    if (!staff.length) return json({ ok: true, sent: 0 });
    let msgs: any[] = staff.map(plain), ai = false;
    let key = Deno.env.get("ANTHROPIC_API_KEY") || null;
    if (!key) { try { key = await srpc("ai_key_get", {}); } catch (_) { key = null; } }
    if (key) {
      try {
        const tool = { name: "send", description: "Push messages, one per staff member.", input_schema: { type: "object", properties: { messages: { type: "array", items: { type: "object", properties: { emp: { type: "string" }, title: { type: "string", description: "max 45 chars" }, body: { type: "string", description: "max 140 chars" } }, required: ["emp", "title", "body"] } } }, required: ["messages"] } };
        const prompt = `Time now ${d.now} IST at Sahara Bazaar Hyper Mart (supermarket, Dharuhera). For each staff member below write ONE short phone push notification in simple Hinglish (Roman script) to help them finish today's pending tasks. Use their first name, say how many required tasks are pending, and name the next task (shorten the title). If tasks are late, say so gently. Friendly coach tone, never scolding, no threats. Title max 45 chars, body max 140 chars, at most one emoji each. Do not invent tasks. Call the send tool.\n\n${JSON.stringify(staff.map((s) => ({ emp: s.emp, name: s.name, role: s.role, done: s.done, pending: s.pending, next: s.next })))}`;
        const r = await fetch("https://api.anthropic.com/v1/messages", { method: "POST", headers: { "x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json" }, body: JSON.stringify({ model: Deno.env.get("NUDGE_MODEL") || "claude-haiku-5-5", max_tokens: 4000, tools: [tool], messages: [{ role: "user", content: prompt }] }) });
        const t = await r.text();
        if (r.ok) {
          const o = JSON.parse(t), tu = (o.content || []).find((b: any) => b.type === "tool_use");
          const got: any[] = tu?.input?.messages || [];
          const byEmp = new Map(got.filter((m) => m && m.emp && m.body).map((m) => [String(m.emp), m]));
          msgs = staff.map((s) => { const m: any = byEmp.get(String(s.emp)); return m ? { emp: s.emp, pending: s.pending, title: String(m.title).slice(0, 60), body: String(m.body).slice(0, 180) } : plain(s); });
          ai = byEmp.size > 0;
        } else console.log("anthropic " + r.status + " " + t.slice(0, 200));
      } catch (e) { console.log("ai fail " + String(e).slice(0, 200)); }
    }
    if (dry) return json({ ok: true, dry: true, ai, msgs });
    const n = await srpc("ai_nudge_send", { p_items: msgs, p_ai: ai });
    return json({ ok: true, sent: n, ai });
  } catch (e) {
    console.log(String(e));
    return json({ error: String(e).slice(0, 200) }, 500);
  }
});

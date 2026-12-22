import webpush from "npm:web-push@3.6.7";

// Sends push notifications to staff phones: (1) instant ones queued when a task is given, (2) "task pending" reminders. Called every 5 minutes by pg_cron and instantly by the database when a task is assigned.
const SECRET = "cafe9e74770c5f65ca3d1091fc82eaa6b5d44063b5f68c0e";
const BASE = "http://api-gw:8000/rest/v1/rpc/";
const KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJyb2xlIjoiYW5vbiIsImlzcyI6InN1cGFiYXNlIiwiaWF0IjoxNzk3ODc1ODUzLCJleHAiOjIxMTMyMzU4NTN9.lsNXgHUV21jnHkSSxjuXo-SkvyRs7bz1-19u3Bw1-s8";

const rpc = async (fn: string, body: unknown) => {
  const r = await fetch(BASE + fn, { method: "POST", headers: { apikey: KEY, "Content-Type": "application/json" }, body: JSON.stringify(body) });
  const t = await r.text();
  if (!r.ok) throw new Error(fn + " " + r.status + " " + t);
  return JSON.parse(t);
};
const json = (o: unknown, status = 200) => new Response(JSON.stringify(o), { status, headers: { "Content-Type": "application/json" } });

async function send(pub: string, priv: string, endpoint: string, p256dh: string, auth: string, payload: unknown, dead: string[]) {
  webpush.setVapidDetails("https://sahara-bazaar-control-center.vercel.app", pub, priv);
  try {
    await webpush.sendNotification({ endpoint, keys: { p256dh, auth } }, JSON.stringify(payload), { TTL: 3600, urgency: "high" });
    return true;
  } catch (e) {
    const sc = (e as any).statusCode;
    if (sc === 404 || sc === 410) dead.push(endpoint);
    else console.log("push fail", sc, String((e as any).body || e).slice(0, 200));
    return false;
  }
}

Deno.serve(async (req: Request) => {
  if (req.headers.get("x-push-secret") !== SECRET) return json({ error: "forbidden" }, 403);
  try {
    const dead: string[] = [];
    let queued = 0, sentQ = 0;
    // 1) instant pushes (new task given)
    const q = await rpc("api_push_queue_take", { p_secret: SECRET });
    const qi: any[] = q.items || [];
    queued = qi.length;
    await Promise.all(qi.map(async (it) => {
      if (await send(q.pub, q.priv, it.endpoint, it.p256dh, it.auth, { title: it.title, body: it.body, url: it.url || "/", tag: it.tag || "sahara-new", alarm: true }, dead)) sentQ++;
    }));
    // 2) pending-task reminders
    const d = await rpc("api_push_due", { p_secret: SECRET });
    const items: any[] = d.items || [];
    const ok = new Set<string>();
    await Promise.all(items.map(async (it) => {
      const more = it.n > 2 ? ` +${it.n - 2} more` : "";
      const body = it.n === 1 ? it.first : `${it.first}${it.second ? " • " + it.second : ""}${more}`;
      const payload = { title: it.n === 1 ? "⏰ Task pending - please complete" : `⏰ ${it.n} tasks pending - please complete`, body, url: "/", tag: "sahara-tasks", alarm: true };
      if (await send(d.pub, d.priv, it.endpoint, it.p256dh, it.auth, payload, dead)) ok.add(it.emp);
    }));
    if (ok.size) await rpc("api_push_mark", { p_secret: SECRET, p_emps: [...ok] });
    if (dead.length) await rpc("api_push_drop", { p_secret: SECRET, p_endpoints: dead });
    return json({ queued, sentQ, sent: ok.size, dead: dead.length, due: items.length });
  } catch (e) {
    console.log(String(e));
    return json({ error: String(e) }, 500);
  }
});

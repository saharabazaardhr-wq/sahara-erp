// DoubleTick proxy for the Sahara Control Center + webhook receiver.
// The DoubleTick API key never leaves the server.
const SB = Deno.env.get('SUPABASE_URL')!, SRK = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const DT = 'https://public.doubletick.io';
const CORS = {'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'content-type, apikey, authorization', 'Access-Control-Allow-Methods': 'POST, OPTIONS'};
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), {status: s, headers: {...CORS, 'Content-Type': 'application/json'}});
async function db(fn: string, args: unknown) {
  const r = await fetch(`${SB}/rest/v1/rpc/${fn}`, {method: 'POST', headers: {'Content-Type': 'application/json', apikey: SRK, Authorization: 'Bearer ' + SRK}, body: JSON.stringify(args)});
  if (!r.ok) throw new Error('DB ' + r.status);
  return r.json();
}
const sleep = (ms: number) => new Promise(r => setTimeout(r, ms));
async function dt(key: string, method: string, path: string, q?: Record<string, unknown>, body?: unknown) {
  const u = new URL(DT + path);
  for (const [k, v] of Object.entries(q || {})) if (v !== undefined && v !== null && v !== '') u.searchParams.set(k, String(v));
  for (let i = 0; i < 3; i++) {
    const r = await fetch(u, {method, headers: {Authorization: key, 'Content-Type': 'application/json', Accept: 'application/json'}, body: body ? JSON.stringify(body) : undefined});
    if (r.status === 429) { await sleep(1100); continue; }
    const t = await r.text(); let j: any = null; try { j = JSON.parse(t); } catch { j = {raw: t.slice(0, 300)}; }
    if (!r.ok) { const m = (j && (Array.isArray(j.message) ? j.message.join(', ') : j.message)) || ('HTTP ' + r.status); const e: any = new Error(String(m)); e.status = r.status; throw e; }
    return j;
  }
  throw new Error('DoubleTick busy hai (rate limit). 1 minute baad try karein');
}
const safe = async (p: Promise<any>) => { try { return {ok: true, data: await p}; } catch (e) { return {ok: false, error: (e as Error).message}; } };
const digits = (s: unknown) => String(s || '').replace(/\D/g, '');
const ddmmyyyy = (d: Date) => [String(d.getUTCDate()).padStart(2, '0'), String(d.getUTCMonth() + 1).padStart(2, '0'), d.getUTCFullYear()].join('-');

Deno.serve(async (req: Request) => {
  if (req.method === 'OPTIONS') return new Response('ok', {headers: CORS});
  const url = new URL(req.url);

  // ---- webhook from DoubleTick (MESSAGE_RECEIVED) ----
  if (url.searchParams.has('hook')) {
    const ctx = await db('dt_hook_ctx', {});
    if (!ctx || url.searchParams.get('hook') !== ctx.secret) return new Response('forbidden', {status: 403});
    let p: any = {}; try { p = await req.json(); } catch { return new Response('ok'); }
    const list = Array.isArray(p) ? p : [p];
    const rows = list.filter(x => x && (x.messageId || x.dtMessageId)).map(x => {
      const m = x.message || {};
      const text = m.text || m.caption || (m.type ? '[' + m.type + ']' : '');
      return {msg_id: String(x.dtMessageId || x.messageId), contact: x.contact?.name || null, phone: digits(x.from), direction: 'in', message: text, category: 'WhatsApp (' + (x.to || '') + ')', at: x.receivedAt || null};
    });
    if (rows.length) await db('dt_hook_save', {p_rows: rows});
    return new Response('ok');
  }

  if (req.method !== 'POST') return json({error: 'bad request'}, 400);
  let b: any; try { b = await req.json(); } catch { return json({error: 'bad json'}, 400); }
  const ctx = await db('dt_ctx', {p_token: b.token});
  if (!ctx.ok) return json({error: ctx.err}, ctx.err === 'SESSION_INVALID' ? 401 : 403);
  if (!ctx.key) return json({error: 'DT_NO_KEY'}, 400);
  const key: string = ctx.key, op = String(b.op || '');
  try {
    if (op === 'overview') {
      const out: Record<string, unknown> = {};
      out.channels = await safe(dt(key, 'GET', '/organization/channel/profile'));
      out.wallet = await safe(dt(key, 'GET', '/wallet/balance'));
      for (const st of ['unread', 'waiting_for_response', 'unresolved']) out['chats_' + st] = await safe(dt(key, 'GET', '/chats', {status: st, limit: 100}));
      out.templates = await safe(dt(key, 'GET', '/v2/templates', {status: 'ALL', allWabaPhoneNumbers: true}));
      out.groups = await safe(dt(key, 'GET', '/groups'));
      out.team = await safe(dt(key, 'GET', '/team'));
      return json(out);
    }
    if (op === 'chats') return json(await dt(key, 'GET', '/chats', {status: b.status || 'all', limit: Math.min(Number(b.limit) || 30, 100), wabaNumbers: b.wabaNumbers, nextChatId: b.nextChatId, nextChatTimestamp: b.nextChatTimestamp, tags: b.tags}));
    if (op === 'messages') {
      const days = Math.min(Math.max(Number(b.days) || 7, 1), 60), now = new Date(Date.now() + 19800000);
      return json(await dt(key, 'GET', '/chat-messages', {wabaNumber: digits(b.wabaNumber), customerNumber: digits(b.customerNumber), startDate: ddmmyyyy(new Date(now.getTime() - (days - 1) * 86400000)), endDate: ddmmyyyy(now)}));
    }
    if (op === 'send_text') {
      const text = String(b.text || '').trim(); if (!text) return json({error: 'Message khali hai'}, 400);
      return json(await dt(key, 'POST', '/whatsapp/message/text', undefined, {from: '+' + digits(b.from), to: '+' + digits(b.to), messageId: crypto.randomUUID(), content: {text: text.slice(0, 4000)}}));
    }
    if (op === 'embed') return json(await dt(key, 'POST', '/embed/url', undefined, {phone: digits(b.phone), wabaNumber: b.wabaNumber ? digits(b.wabaNumber) : undefined}));
    if (op === 'templates') return json(await dt(key, 'GET', '/v2/templates', {status: b.status || 'ALL', allWabaPhoneNumbers: true}));
    if (op === 'groups') return json(await dt(key, 'GET', '/groups', {searchQuery: b.q}));
    if (op === 'team') return json(await dt(key, 'GET', '/team'));
    if (op === 'connect_hook') {
      if (!ctx.admin) return json({error: 'FORBIDDEN'}, 403);
      const hk = await db('dt_hook_ctx', {}), ch = await dt(key, 'GET', '/organization/channel/profile');
      const nums = (ch.channels || []).map((c: any) => '+' + digits(c.wabaNumber)).filter((n: string) => n.length > 10);
      if (!nums.length) return json({error: 'Koi connected WhatsApp number nahi mila'}, 400);
      return json(await dt(key, 'POST', '/v2/webhook/register', undefined, {name: 'Sahara Control Center', url: `${SB}/functions/v1/doubletick?hook=${hk.secret}`, method: 'POST', bodyFormat: 'JSON', webhookEvents: ['MESSAGE_RECEIVED'], retryOnTimeout: true, wabaNumbers: nums}));
    }
    return json({error: 'unknown op'}, 400);
  } catch (e) {
    const st = (e as any).status;
    return json({error: st === 401 ? 'DT_BAD_KEY' : (e as Error).message}, st === 401 ? 400 : 502);
  }
});

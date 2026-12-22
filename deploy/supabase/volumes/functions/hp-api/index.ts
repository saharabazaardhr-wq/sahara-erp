import { createClient } from 'npm:@supabase/supabase-js@2';

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
};
const json = (o: unknown, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { ...CORS, 'Content-Type': 'application/json' } });
const MODEL = 'claude-haiku-5-5';
const DAILY_LIMIT = 60;
const ROLES = ['owner', 'manager', 'accountant', 'captain', 'cook', 'bazaar', 'electrician', 'plumber', 'maintenance', 'cleaner', 'helper', 'sweeper', 'watchman'];
const CATS = ['electrical', 'plumbing', 'cleaning', 'cooking', 'maintenance', 'grocery', 'ac', 'wifi', 'painting', 'pest', 'security', 'admin', 'other'];
// staff sign in with mobile number + 4-digit PIN; behind the scenes it is a normal login with a derived email/password
const DOM = '@staff.saharahomestay.in';
const pinPw = (p: string) => p + '-sahara';
const EASY = ['1234', '4321', '0123', '2345', '3456', '1212', '2580', '0852'];
const pinOk = (p: string) => /^\d{4}$/.test(p) && !/^(\d)\1{3}$/.test(p) && !EASY.includes(p);

async function claude(key: string, system: string, content: unknown[], max = 1200) {
  const r = await fetch('https://api.anthropic.com/v1/messages', {
    method: 'POST',
    headers: { 'x-api-key': key, 'anthropic-version': '2023-06-01', 'content-type': 'application/json' },
    body: JSON.stringify({ model: MODEL, max_tokens: max, system, messages: [{ role: 'user', content }] }),
  });
  if (!r.ok) throw new Error('AI error ' + r.status);
  const j = await r.json();
  const t = (j.content || []).map((c: any) => c.text || '').join('');
  const m = t.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
  if (!m) throw new Error('AI returned no JSON');
  return JSON.parse(m[0]);
}

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: CORS });
  try {
    const url = Deno.env.get('SUPABASE_URL')!;
    const anon = Deno.env.get('SUPABASE_ANON_KEY')!;
    const svc = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
    const auth = req.headers.get('Authorization') || '';
    const userClient = createClient(url, anon, { global: { headers: { Authorization: auth } } });
    const admin = createClient(url, svc);
    const { data: u } = await userClient.auth.getUser();
    const email = u?.user?.email?.toLowerCase();
    if (!email) return json({ error: 'Not signed in' }, 401);
    const { data: role } = await userClient.rpc('hp_role');
    if (!role) return json({ error: 'No staff access' }, 403);
    const body = await req.json();
    const action = body.action;

    // ---------- staff admin (owner only) ----------
    if (action === 'create_staff' || action === 'reset_password' || action === 'set_active') {
      if (role !== 'owner') return json({ error: 'Owner only' }, 403);
      const ph = String(body.phone || '').replace(/\D/g, '').slice(-10);
      const pin = String(body.pin ?? '');
      let em = String(body.email || '').trim().toLowerCase();
      let pw = String(body.password || '');
      const mobile = pin !== '' || (action === 'create_staff' && !em);
      if (mobile) {
        if (em.endsWith(DOM)) { /* existing mobile login */ }
        else {
          if (!/^[6-9]\d{9}$/.test(ph)) return json({ error: 'Enter a valid 10-digit mobile number' }, 400);
          em = ph + DOM;
        }
        if (action !== 'set_active') {
          if (!pinOk(pin)) return json({ error: 'PIN must be 4 digits and not too easy (not 1234, 1111, 0000 ...)' }, 400);
          pw = pinPw(pin);
        }
      } else if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(em)) return json({ error: 'Valid email required' }, 400);
      if (action === 'create_staff') {
        if (!mobile && pw.length < 8) return json({ error: 'Password must be at least 8 characters' }, 400);
        if (!ROLES.includes(body.role)) return json({ error: 'Invalid role' }, 400);
        const { error: ce } = await admin.auth.admin.createUser({ email: em, password: pw, email_confirm: true });
        if (ce && !/already/i.test(ce.message)) return json({ error: ce.message }, 400);
        if (ce) {
          const { data: list } = await admin.auth.admin.listUsers({ page: 1, perPage: 1000 });
          const ex = list?.users?.find((x: any) => x.email?.toLowerCase() === em);
          if (ex) await admin.auth.admin.updateUserById(ex.id, { password: pw, email_confirm: true });
        }
        const { error: se } = await admin.from('hs_staff').upsert({
          email: em, role: body.role, name: body.name || null, phone: mobile ? (ph || null) : (body.phone || null),
          active: true, property_ids: Array.isArray(body.property_ids) ? body.property_ids : [],
        }, { onConflict: 'email' });
        if (se) return json({ error: se.message }, 400);
        return json({ ok: true, login: mobile ? ph : em });
      }
      if (action === 'reset_password') {
        if (!mobile && pw.length < 8) return json({ error: 'Password must be at least 8 characters' }, 400);
        const { data: list } = await admin.auth.admin.listUsers({ page: 1, perPage: 1000 });
        const ex = list?.users?.find((x: any) => x.email?.toLowerCase() === em);
        if (!ex) return json({ error: 'User not found' }, 404);
        const { error } = await admin.auth.admin.updateUserById(ex.id, { password: pw });
        if (error) return json({ error: error.message }, 400);
        return json({ ok: true });
      }
      if (action === 'set_active') {
        if (em === email) return json({ error: 'You cannot deactivate yourself' }, 400);
        const { error } = await admin.from('hs_staff').update({ active: !!body.active }).eq('email', em);
        if (error) return json({ error: error.message }, 400);
        return json({ ok: true });
      }
    }

    // ---------- AI helpers ----------
    if (action === 'ai_parse_order' || action === 'ai_read_expense' || action === 'ai_parse_task' || action === 'ai_suggest_recipe') {
      const since = new Date(Date.now() - 24 * 3600 * 1000).toISOString();
      const { count } = await admin.from('hp_ai_log').select('id', { count: 'exact', head: true }).eq('user_email', email).gte('created_at', since);
      if ((count ?? 0) >= DAILY_LIMIT) return json({ error: 'Daily AI limit reached' }, 429);
      const { data: key, error: ke } = await admin.rpc('ai_key_get');
      if (ke || !key) return json({ error: 'AI not configured' }, 500);
      let ok = false;
      try {
        if (action === 'ai_parse_order') {
          if (!['owner', 'manager', 'captain', 'cook'].includes(role)) return json({ error: 'Not allowed' }, 403);
          const text = String(body.text || '').slice(0, 3000);
          if (!text.trim()) return json({ error: 'Empty text' }, 400);
          const out = await claude(key as string,
            'You read a PG kitchen cook\'s grocery/vegetable/supplies request written in Hindi, Hinglish or English. Return ONLY JSON: {"items":[{"name":"item name in simple English with Hindi in brackets if useful, e.g. Aloo (Potato)","qty":number,"unit":"kg|ltr|pcs|pkt|gm|dozen"}]}. Convert gm to kg (500 gm = 0.5 kg). If no unit is given, use kg for vegetables/grains and pcs for countable things. Ignore chit-chat.',
            [{ type: 'text', text }]);
          ok = true;
          return json({ ok: true, items: out.items || [] });
        } else if (action === 'ai_parse_task') {
          if (!['owner', 'manager', 'captain'].includes(role)) return json({ error: 'Not allowed' }, 403);
          const text = String(body.text || '').slice(0, 1500);
          if (!text.trim()) return json({ error: 'Empty text' }, 400);
          const out = await claude(key as string,
            'You turn a PG (paying guest house) manager\'s instruction written in Hindi, Hinglish or English into ONE work task. Return ONLY JSON: {"title":"short clear English title, max 80 chars","description":"details or empty string","category":one of ' + JSON.stringify(CATS) + ',"priority":"low|normal|high|urgent","role":"electrician|plumber|maintenance|cleaner|sweeper|helper|watchman|cook|captain|null (who should do it)","due_hours":number of hours from now or null,"room_no":string or null,"requires_photo":boolean,"checklist":[short steps, max 6, only if the job clearly has steps]}. Never invent details that were not said.',
            [{ type: 'text', text }], 700);
          ok = true;
          if (!CATS.includes(out.category)) out.category = 'other';
          if (!['low', 'normal', 'high', 'urgent'].includes(out.priority)) out.priority = 'normal';
          return json({ ok: true, task: out });
        } else if (action === 'ai_suggest_recipe') {
          if (!['owner', 'manager', 'captain'].includes(role)) return json({ error: 'Not allowed' }, 403);
          const dish = String(body.dish || '').trim().slice(0, 120);
          if (!dish) return json({ error: 'Dish name required' }, 400);
          const meal = ['breakfast', 'lunch', 'snack', 'dinner'].includes(body.meal_type) ? body.meal_type : 'lunch';
          const items = (Array.isArray(body.items) ? body.items : []).map((x: unknown) => String(x).slice(0, 90)).slice(0, 300);
          const out = await claude(key as string,
            'You are the kitchen planner of an Indian PG (paying guest house). Given a dish, return the ingredients needed for ONE person, ONE serving, as ONLY JSON: {"lines":[{"item":"exact item name from the allowed list","qty":number}],"missing":["ingredients that are not in the allowed list"],"note":"one short line"}. Each allowed list entry looks like "Name | unit". In "lines" use ONLY the exact Name part, and give qty in that entry\'s unit (kg, ltr, pcs ...). Use realistic PG portions (e.g. rice 0.08 kg, dal 0.03 kg, oil 0.01 ltr, milk 0.1 ltr). Max 12 lines. Anything not in the list goes to "missing", never invent names in "lines".',
            [{ type: 'text', text: 'Meal: ' + meal + '\nDish: ' + dish + '\nAllowed items: ' + JSON.stringify(items) }], 900);
          ok = true;
          return json({ ok: true, lines: Array.isArray(out.lines) ? out.lines : [], missing: Array.isArray(out.missing) ? out.missing : [], note: out.note || '' });
        } else {
          if (!['owner', 'manager', 'accountant', 'captain', 'cook'].includes(role)) return json({ error: 'Not allowed' }, 403);
          const img = String(body.image || '');
          const m = img.match(/^data:(image\/[a-z+.-]+);base64,(.+)$/i);
          if (!m) return json({ error: 'Image required' }, 400);
          const heads = (body.heads || []).slice(0, 30);
          const out = await claude(key as string,
            'You read a photo of a bill or receipt for a PG (paying guest house) expense in India. Return ONLY JSON: {"amount":number or null (final payable total in INR),"vendor":string or null,"date":"YYYY-MM-DD" or null,"head":one value from the allowed head codes or null,"description":short string}. Allowed head codes: ' + JSON.stringify(heads) + '. Never invent a number you cannot see; use null.',
            [{ type: 'image', source: { type: 'base64', media_type: m[1], data: m[2] } }, { type: 'text', text: 'Read this bill.' }], 600);
          ok = true;
          return json({ ok: true, ...out });
        }
      } finally {
        await admin.from('hp_ai_log').insert({ user_email: email, kind: action, ok });
      }
    }
    return json({ error: 'Unknown action' }, 400);
  } catch (e) {
    return json({ error: String((e as Error).message || e) }, 500);
  }
});

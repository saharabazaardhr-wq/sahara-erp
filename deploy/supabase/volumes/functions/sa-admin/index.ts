import { createClient } from 'npm:@supabase/supabase-js@2';

// Sahara & Associates: user management for the books app.
// Callers must be logged in and listed in public.sa_allowed (emails stored in lower case). Only admins may add users, reset passwords or remove access.
// It never deletes auth accounts (the same login may be used by other apps) and only resets passwords of accounts created from this app.
// Roles: admin (everything + users), user (Accountant: enter and edit books), operator (Data Entry Operator: Transactions and Inventory screens only; the database lets it write like an accountant), viewer (read only, enforced by the database).

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
};
const json = (b: unknown, status = 200) => new Response(JSON.stringify(b), { status, headers: { ...CORS, 'Content-Type': 'application/json' } });
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const roleOf = (r: unknown) => (r === 'admin' ? 'admin' : r === 'viewer' ? 'viewer' : r === 'operator' ? 'operator' : 'user');

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
  if (req.method !== 'POST') return json({ error: 'POST only' }, 405);
  const admin = createClient(Deno.env.get('SUPABASE_URL')!, Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!, { auth: { persistSession: false, autoRefreshToken: false } });

  const token = (req.headers.get('Authorization') || '').replace(/^Bearer\s+/i, '');
  const { data: u, error: ue } = await admin.auth.getUser(token);
  const email = u?.user?.email?.toLowerCase();
  if (ue || !email) return json({ error: 'Login required' }, 401);
  const { data: me } = await admin.from('sa_allowed').select('email, role').eq('email', email).maybeSingle();
  if (!me) return json({ error: 'No access' }, 403);

  let body: any = {};
  try { body = await req.json(); } catch (_) { /* empty */ }
  const action = body.action;
  if (action === 'me') return json({ email, role: me.role });
  if (me.role !== 'admin') return json({ error: 'Only an admin can do this' }, 403);

  const target = String(body.email || '').trim().toLowerCase();
  const password = String(body.password || '');

  if (action === 'list') {
    const { data, error } = await admin.from('sa_allowed').select('email, role, managed, created_at').order('created_at');
    if (error) return json({ error: error.message }, 500);
    return json({ users: data });
  }

  if (action === 'create') {
    if (!EMAIL.test(target)) return json({ error: 'Enter a valid email' }, 400);
    if (password.length < 8) return json({ error: 'The password must be at least 8 characters' }, 400);
    const role = roleOf(body.role);
    const { data: have } = await admin.from('sa_allowed').select('email').eq('email', target).maybeSingle();
    if (have) return json({ error: 'This user is already in the list' }, 409);
    const { error: ce } = await admin.auth.admin.createUser({ email: target, password, email_confirm: true });
    let managed = true, note = 'User created';
    if (ce) {
      if (/already|exists|registered/i.test(ce.message)) { managed = false; note = 'This email was already registered: access was given, but its password was not changed'; }
      else return json({ error: ce.message }, 400);
    }
    const { error: ie } = await admin.from('sa_allowed').insert({ email: target, role, managed });
    if (ie) return json({ error: ie.message }, 500);
    return json({ ok: true, note });
  }

  if (action === 'password') {
    if (password.length < 8) return json({ error: 'The password must be at least 8 characters' }, 400);
    const { data: row } = await admin.from('sa_allowed').select('email, managed').eq('email', target).maybeSingle();
    if (!row) return json({ error: 'User is not in the list' }, 404);
    if (!row.managed) return json({ error: 'This account is shared with other apps. Its owner must change the password from the Security page.' }, 403);
    let found: any = null;
    for (let page = 1; page <= 20 && !found; page++) {
      const { data, error } = await admin.auth.admin.listUsers({ page, perPage: 200 });
      if (error) return json({ error: error.message }, 500);
      found = data.users.find((x: any) => (x.email || '').toLowerCase() === target);
      if (data.users.length < 200) break;
    }
    if (!found) return json({ error: 'Account not found' }, 404);
    const { error: pe } = await admin.auth.admin.updateUserById(found.id, { password });
    if (pe) return json({ error: pe.message }, 400);
    return json({ ok: true });
  }

  if (action === 'role') {
    const role = roleOf(body.role);
    if (target === email && role !== 'admin') return json({ error: 'You cannot remove your own admin role' }, 400);
    const { error } = await admin.from('sa_allowed').update({ role }).eq('email', target);
    if (error) return json({ error: error.message }, 500);
    return json({ ok: true });
  }

  if (action === 'remove') {
    if (target === email) return json({ error: 'You cannot remove your own access' }, 400);
    const { error } = await admin.from('sa_allowed').delete().eq('email', target);
    if (error) return json({ error: error.message }, 500);
    return json({ ok: true, note: 'Access removed (the login account is not deleted)' });
  }

  return json({ error: 'Unknown action' }, 400);
});

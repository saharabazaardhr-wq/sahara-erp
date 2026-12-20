'use client';

import { useCallback, useEffect, useState } from 'react';
import { adminApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function UsersPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [roles, setRoles] = useState<string[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ username: '', password: '', fullName: '', role: 'HR_EXECUTIVE' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const [u, r] = await Promise.all([adminApi.users(), adminApi.roles().catch(() => [])]);
      setRows(u); setRoles(r.length ? r : ['OWNER', 'HR_MANAGER', 'HR_EXECUTIVE', 'PAYROLL_MANAGER', 'ACCOUNTS', 'STORE_MANAGER', 'CASHIER', 'POSH_COMMITTEE', 'AUDITOR']);
    } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await adminApi.createUser({ username: form.username, password: form.password, fullName: form.fullName || null, role: form.role });
      setOk(`User ${form.username} created (${form.role})`);
      setForm({ username: '', password: '', fullName: '', role: 'HR_EXECUTIVE' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function toggle(id: string, active: boolean) {
    setErr(''); setOk('');
    try { await adminApi.setUserActive(id, active); setOk(active ? 'Enabled' : 'Disabled'); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Users &amp; Roles</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New user</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Username *" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} required />
            <input placeholder="Password *" type="text" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
              {roles.map((r) => <option key={r} value={r}>{r}</option>)}
            </select>
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create user</button>
          <p style={{ color: 'var(--mut)', fontSize: 12, marginBottom: 0 }}>Share the password with the user securely; they can sign in immediately. POSH_COMMITTEE sees only POSH cases.</p>
        </form>
      </div>
      <div className="card">
        <DataTable rows={rows} empty="No users."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => toggle(r.id as string, false)}>Disable</button>{' '}
              <button className="sec" onClick={() => toggle(r.id as string, true)}>Enable</button>
            </>
          )} />
      </div>
    </>
  );
}

'use client';

import { useCallback, useEffect, useState } from 'react';
import { accountsApi, Account } from '@/lib/api';

const TYPES = ['ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE'];

export default function CoaPage() {
  const [rows, setRows] = useState<Account[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ code: '', name: '', accountType: 'ASSET' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await accountsApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await accountsApi.create({ code: form.code, name: form.name, accountType: form.accountType });
      setOk(`Account ${form.code} added`); setForm({ code: '', name: '', accountType: 'ASSET' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  const byType = (t: string) => rows.filter((r) => r.accountType === t);

  return (
    <>
      <h2>Chart of Accounts</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New ledger account</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code (e.g. 1001)" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required />
            <input placeholder="Name (e.g. Cash in Hand)" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            <select value={form.accountType} onChange={(e) => setForm({ ...form, accountType: e.target.value })}>
              {TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Add account</button>
        </form>
      </div>

      {TYPES.map((t) => byType(t).length > 0 && (
        <div className="card" key={t}>
          <strong>{t}</strong>
          <table style={{ marginTop: 8 }}>
            <thead><tr><th>Code</th><th>Name</th></tr></thead>
            <tbody>
              {byType(t).map((a) => <tr key={a.id}><td>{a.code}</td><td>{a.name}</td></tr>)}
            </tbody>
          </table>
        </div>
      ))}
      {rows.length === 0 && <div className="card" style={{ color: 'var(--mut)' }}>No accounts yet. Add your ledgers above.</div>}
    </>
  );
}

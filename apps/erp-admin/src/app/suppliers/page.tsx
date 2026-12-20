'use client';

import { useCallback, useEffect, useState } from 'react';
import { suppliersApi, Supplier } from '@/lib/api';

export default function SuppliersPage() {
  const [rows, setRows] = useState<Supplier[]>([]);
  const [q, setQ] = useState('');
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ code: '', legalName: '', gstin: '', creditDays: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await suppliersApi.list(q)).content); }
    catch (e) { setErr((e as Error).message); }
  }, [q]);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setOk('');
    try {
      await suppliersApi.create({
        code: form.code,
        legalName: form.legalName,
        gstin: form.gstin || null,
        creditDays: form.creditDays ? Number(form.creditDays) : 0,
      });
      setOk(`Created ${form.code}`);
      setForm({ code: '', legalName: '', gstin: '', creditDays: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function setStatus(id: string, status: string) {
    setErr(''); setOk('');
    try { await suppliersApi.setOnboarding(id, status); setOk(`Marked ${status}`); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Suppliers</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New supplier</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required />
            <input placeholder="Legal name" value={form.legalName} onChange={(e) => setForm({ ...form, legalName: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="GSTIN" value={form.gstin} onChange={(e) => setForm({ ...form, gstin: e.target.value })} />
            <input placeholder="Credit days" type="number" value={form.creditDays} onChange={(e) => setForm({ ...form, creditDays: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create supplier</button>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <input placeholder="Search name or code" value={q} onChange={(e) => setQ(e.target.value)} style={{ margin: 0 }} />
          <button onClick={load}>Search</button>
        </div>
        <p style={{ color: 'var(--mut)', fontSize: 13, marginTop: 0 }}>
          New suppliers start as <b>DRAFT</b>. Submit → Approve to activate them (maker-checker).
        </p>
        <table>
          <thead><tr><th>Code</th><th>Legal name</th><th>GSTIN</th><th>Onboarding</th><th>Actions</th></tr></thead>
          <tbody>
            {rows.map((s) => (
              <tr key={s.id}>
                <td>{s.code}</td>
                <td>{s.legalName}</td>
                <td>{s.gstin ?? '—'}</td>
                <td><span className="chip">{s.onboardingStatus}</span></td>
                <td>
                  <button className="sec" onClick={() => setStatus(s.id, 'PENDING_APPROVAL')}>Submit</button>{' '}
                  <button className="sec" onClick={() => setStatus(s.id, 'APPROVED')}>Approve</button>{' '}
                  <button className="sec" onClick={() => setStatus(s.id, 'HOLD')}>Hold</button>
                </td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No suppliers.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

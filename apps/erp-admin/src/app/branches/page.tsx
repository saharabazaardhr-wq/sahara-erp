'use client';

import { useCallback, useEffect, useState } from 'react';
import { storesApi, Row } from '@/lib/api';

export default function BranchesPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState(''); const [ok, setOk] = useState('');
  const [f, setF] = useState({ code: '', name: '', gstin: '', phone: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows(await storesApi.list()); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try { await storesApi.create(f); setOk(`Branch ${f.code} added`); setF({ code: '', name: '', gstin: '', phone: '' }); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Branches (Multi-Branch)</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New branch / store</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code (e.g. BR1)" value={f.code} onChange={(e) => setF({ ...f, code: e.target.value })} required />
            <input placeholder="Name" value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="GSTIN" value={f.gstin} onChange={(e) => setF({ ...f, gstin: e.target.value })} />
            <input placeholder="Phone" value={f.phone} onChange={(e) => setF({ ...f, phone: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Add branch</button>
          <p style={{ color: 'var(--mut)', fontSize: 12, marginBottom: 0 }}>Branch-wise P&amp;L dekhne ke liye vouchers me cost-centre/branch tag karo. Consolidated reports sab branches mila ke dikhte hain.</p>
        </form>
      </div>
      <div className="card">
        <table>
          <thead><tr><th>Code</th><th>Name</th><th>GSTIN</th><th>Phone</th><th>Type</th></tr></thead>
          <tbody>
            {rows.map((s) => (
              <tr key={String(s.id)}>
                <td style={{ fontWeight: 600 }}>{String(s.code)}</td><td>{String(s.name)}</td>
                <td>{String(s.gstin ?? '—')}</td><td>{String(s.phone ?? '—')}</td>
                <td>{s.warehouse ? 'Warehouse' : 'Store'}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No branches yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

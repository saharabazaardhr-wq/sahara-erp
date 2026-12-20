'use client';

import { useCallback, useEffect, useState } from 'react';
import { customersApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function CustomersPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [q, setQ] = useState('');
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ mobile: '', name: '', email: '', segmentCode: '' });
  const [loyalty, setLoyalty] = useState<Row | null>(null);

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await customersApi.list(q)).content); }
    catch (e) { setErr((e as Error).message); }
  }, [q]);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setOk('');
    try {
      await customersApi.create({
        mobile: form.mobile,
        name: form.name || null,
        email: form.email || null,
        segmentCode: form.segmentCode || null,
        consentGiven: true,
        consentSource: 'ADMIN',
      });
      setOk(`Added ${form.mobile}`);
      setForm({ mobile: '', name: '', email: '', segmentCode: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function showLoyalty(id: string) {
    setErr(''); setLoyalty(null);
    try { setLoyalty(await customersApi.loyalty(id)); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Customers & Loyalty</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New customer</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Mobile *" value={form.mobile} onChange={(e) => setForm({ ...form, mobile: e.target.value })} required />
            <input placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </div>
          <div className="row">
            <input placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <input placeholder="Segment code" value={form.segmentCode} onChange={(e) => setForm({ ...form, segmentCode: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Add customer</button>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <input placeholder="Search mobile or name" value={q} onChange={(e) => setQ(e.target.value)} style={{ margin: 0 }} />
          <button onClick={load}>Search</button>
        </div>
        <DataTable
          rows={rows}
          empty="No customers yet."
          actions={(r) => <button className="sec" onClick={() => showLoyalty(r.id as string)}>Loyalty</button>}
        />
      </div>

      {loyalty && (
        <div className="card">
          <strong>Loyalty balance</strong>
          <div style={{ marginTop: 10 }}><DataTable rows={[loyalty]} /></div>
        </div>
      )}
    </>
  );
}

'use client';

import { useState } from 'react';
import { salesApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function PosPage() {
  const [id, setId] = useState('');
  const [sale, setSale] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  async function lookup(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setSale(null);
    try { setSale(await salesApi.get(id.trim())); }
    catch (e) { setErr((e as Error).message); }
  }

  const lines = (sale?.lines as Row[] | undefined) ?? [];

  return (
    <>
      <h2>POS — Sales</h2>

      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0 }}>
          Live sales are rung up at the till and on the customer app, then settle here in real time.
          Look up any receipt by its sale ID to see the full bill.
        </p>
        <form onSubmit={lookup} style={{ display: 'flex', gap: 10 }}>
          <input placeholder="Sale ID" value={id} onChange={(e) => setId(e.target.value)} style={{ margin: 0 }} required />
          <button type="submit">Look up</button>
        </form>
        {err && <div className="err">{err}</div>}
      </div>

      {sale && (
        <>
          <div className="card">
            <strong>Receipt</strong>
            <div style={{ marginTop: 10 }}>
              <DataTable rows={[Object.fromEntries(Object.entries(sale).filter(([k]) => k !== 'lines'))]} />
            </div>
          </div>
          {lines.length > 0 && (
            <div className="card">
              <strong>Items</strong>
              <div style={{ marginTop: 10 }}><DataTable rows={lines} /></div>
            </div>
          )}
        </>
      )}
    </>
  );
}

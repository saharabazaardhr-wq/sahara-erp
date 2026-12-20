'use client';

import { useState } from 'react';
import { reportsApi } from '@/lib/api';

type Row = Record<string, unknown>;

function Table({ rows }: { rows: Row[] }) {
  if (rows.length === 0) return <p style={{ color: 'var(--mut)' }}>No rows.</p>;
  const cols = Object.keys(rows[0]);
  return (
    <table>
      <thead><tr>{cols.map((c) => <th key={c}>{c}</th>)}</tr></thead>
      <tbody>
        {rows.map((r, i) => <tr key={i}>{cols.map((c) => <td key={c}>{String(r[c] ?? '—')}</td>)}</tr>)}
      </tbody>
    </table>
  );
}

export default function ReportsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [title, setTitle] = useState('');
  const [err, setErr] = useState('');

  async function run(name: string, fn: () => Promise<Row[]>) {
    setErr(''); setTitle(name);
    try { setRows(await fn()); }
    catch (e) { setErr((e as Error).message); setRows([]); }
  }

  return (
    <>
      <h2>Reports & Dashboards</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <button onClick={() => run('Daily sales', reportsApi.dailySales)}>Daily sales</button>
          <button onClick={() => run('Supplier ageing', reportsApi.supplierAgeing)}>Supplier ageing</button>
          <button onClick={() => run('Near expiry', reportsApi.nearExpiry)}>Near expiry</button>
        </div>
        {err && <div className="err">{err}</div>}
      </div>
      {title && <div className="card"><strong>{title}</strong><div style={{ marginTop: 10 }}><Table rows={rows} /></div></div>}
    </>
  );
}

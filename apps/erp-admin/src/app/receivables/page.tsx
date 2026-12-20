'use client';

import { useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const n = (v: unknown) => '₹' + Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export default function ReceivablesPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  useEffect(() => { financeApi.receivables().then(setRows).catch((e) => setErr((e as Error).message)); }, []);
  const total = rows.reduce((s, r) => s + Number(r.balance || 0), 0);

  return (
    <>
      <h2>Accounts Receivable</h2>
      <div className="card">
        <table>
          <thead><tr><th>Customer (party)</th><th style={{ textAlign: 'right' }}>Outstanding</th></tr></thead>
          <tbody>
            {rows.map((r, i) => <tr key={i}><td>{String(r.partyId)}</td><td style={{ textAlign: 'right' }}>{n(r.balance)}</td></tr>)}
            {rows.length === 0 && <tr><td colSpan={2} style={{ color: 'var(--mut)' }}>No outstanding receivables. (Vouchers me customer party tag karne par yahan aayega.)</td></tr>}
            <tr style={{ fontWeight: 700, borderTop: '2px solid var(--line,#ccc)' }}><td>Total</td><td style={{ textAlign: 'right' }}>{n(total)}</td></tr>
          </tbody>
        </table>
        {err && <div className="err">{err}</div>}
      </div>
    </>
  );
}

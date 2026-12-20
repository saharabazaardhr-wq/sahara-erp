'use client';

import { useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const n = (v: unknown) => Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export default function TrialBalancePage() {
  const [asOf, setAsOf] = useState(new Date().toISOString().slice(0, 10));
  const [data, setData] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  const load = () => { setErr(''); financeApi.trialBalance(asOf).then(setData).catch((e) => setErr((e as Error).message)); };
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const rows = (data?.rows as Row[]) ?? [];

  return (
    <>
      <h2>Trial Balance</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <label style={{ color: 'var(--mut)' }}>As of:</label>
          <input type="date" value={asOf} onChange={(e) => setAsOf(e.target.value)} style={{ margin: 0, maxWidth: 200 }} />
          <button className="sec" onClick={load}>Show</button>
        </div>
        {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
      </div>
      <div className="card">
        <table>
          <thead><tr><th>Code</th><th>Account</th><th>Type</th><th style={{ textAlign: 'right' }}>Debit</th><th style={{ textAlign: 'right' }}>Credit</th></tr></thead>
          <tbody>
            {rows.map((r, i) => (
              <tr key={i}>
                <td>{String(r.code)}</td><td>{String(r.name)}</td><td>{String(r.accountType)}</td>
                <td style={{ textAlign: 'right' }}>{n(r.debit)}</td>
                <td style={{ textAlign: 'right' }}>{n(r.credit)}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No posted entries.</td></tr>}
            <tr style={{ fontWeight: 700, borderTop: '2px solid var(--line,#ccc)' }}>
              <td colSpan={3} style={{ textAlign: 'right' }}>Total</td>
              <td style={{ textAlign: 'right' }}>{n(data?.totalDebit)}</td>
              <td style={{ textAlign: 'right' }}>{n(data?.totalCredit)}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </>
  );
}

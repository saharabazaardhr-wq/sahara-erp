'use client';
import { useCallback, useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';
const n = (v: unknown) => Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
export default function BranchPnlPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [rows, setRows] = useState<Row[]>([]); const [err, setErr] = useState('');
  const load = useCallback(() => { financeApi.branchPnl(from, to).then(setRows).catch((e) => setErr((e as Error).message)); }, [from, to]);
  useEffect(() => { load(); }, [load]);
  return (<>
    <h2>Branch Profitability</h2>
    <div className="card" style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
      <label style={{ color: 'var(--mut)' }}>From</label><input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
      <label style={{ color: 'var(--mut)' }}>To</label><input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
      <button className="sec" onClick={load}>Show</button>
    </div>
    <div className="card">
      <table><thead><tr><th>Branch / Cost Centre</th><th style={{ textAlign: 'right' }}>Income</th><th style={{ textAlign: 'right' }}>Expense</th><th style={{ textAlign: 'right' }}>Profit</th></tr></thead>
      <tbody>
        {rows.map((r, i) => <tr key={i}><td>{String(r.name)}</td><td style={{ textAlign: 'right' }}>{n(r.income)}</td><td style={{ textAlign: 'right' }}>{n(r.expense)}</td><td style={{ textAlign: 'right', fontWeight: 700, color: Number(r.profit) >= 0 ? '#1a7f37' : '#cf222e' }}>{n(r.profit)}</td></tr>)}
        {rows.length === 0 && <tr><td colSpan={4} style={{ color: 'var(--mut)' }}>Voucher lines me cost-centre tag karne par branch-wise P&amp;L yahan aayega.</td></tr>}
      </tbody></table>
    </div>
    {err && <div className="err">{err}</div>}
  </>);
}

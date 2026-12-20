'use client';

import { useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const n = (v: unknown) => '₹' + Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

function Section({ title, items, total }: { title: string; items: Row[]; total: unknown }) {
  return (
    <div className="card">
      <strong>{title}</strong>
      <table style={{ marginTop: 8 }}>
        <tbody>
          {items.map((r, i) => (
            <tr key={i}><td>{String(r.code)} · {String(r.name)}</td><td style={{ textAlign: 'right' }}>{n(r.amount)}</td></tr>
          ))}
          {items.length === 0 && <tr><td style={{ color: 'var(--mut)' }}>None</td><td></td></tr>}
          <tr style={{ fontWeight: 700, borderTop: '1px solid var(--line,#ccc)' }}>
            <td>Total {title}</td><td style={{ textAlign: 'right' }}>{n(total)}</td>
          </tr>
        </tbody>
      </table>
    </div>
  );
}

export default function PnlPage() {
  const today = new Date().toISOString().slice(0, 10);
  const monthStart = today.slice(0, 8) + '01';
  const [from, setFrom] = useState(monthStart);
  const [to, setTo] = useState(today);
  const [d, setD] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  const load = () => { setErr(''); financeApi.pnl(from, to).then(setD).catch((e) => setErr((e as Error).message)); };
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const net = Number(d?.netProfit ?? 0);

  return (
    <>
      <h2>Profit &amp; Loss</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
          <label style={{ color: 'var(--mut)' }}>From</label>
          <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ margin: 0, maxWidth: 170 }} />
          <label style={{ color: 'var(--mut)' }}>To</label>
          <input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ margin: 0, maxWidth: 170 }} />
          <button className="sec" onClick={load}>Show</button>
        </div>
        {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
      </div>
      <Section title="Income" items={(d?.income as Row[]) ?? []} total={d?.totalIncome} />
      <Section title="Expense" items={(d?.expense as Row[]) ?? []} total={d?.totalExpense} />
      <div className="card" style={{ fontSize: 18, fontWeight: 700 }}>
        Net {net >= 0 ? 'Profit' : 'Loss'}: <span style={{ color: net >= 0 ? '#1a7f37' : '#cf222e' }}>{n(Math.abs(net))}</span>
      </div>
    </>
  );
}

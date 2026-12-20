'use client';

import { useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const n = (v: unknown) => '₹' + Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

function Block({ title, items, total }: { title: string; items: Row[]; total: unknown }) {
  return (
    <div className="card" style={{ flex: '1 1 280px', minWidth: 260 }}>
      <strong>{title}</strong>
      <table style={{ marginTop: 8 }}>
        <tbody>
          {items.map((r, i) => <tr key={i}><td>{String(r.code)} · {String(r.name)}</td><td style={{ textAlign: 'right' }}>{n(r.amount)}</td></tr>)}
          {items.length === 0 && <tr><td style={{ color: 'var(--mut)' }}>None</td><td></td></tr>}
          <tr style={{ fontWeight: 700, borderTop: '1px solid var(--line,#ccc)' }}><td>Total</td><td style={{ textAlign: 'right' }}>{n(total)}</td></tr>
        </tbody>
      </table>
    </div>
  );
}

export default function BalanceSheetPage() {
  const [asOf, setAsOf] = useState(new Date().toISOString().slice(0, 10));
  const [d, setD] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  const load = () => { setErr(''); financeApi.balanceSheet(asOf).then(setD).catch((e) => setErr((e as Error).message)); };
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const tl = Number(d?.totalLiabilities ?? 0) + Number(d?.totalEquity ?? 0);

  return (
    <>
      <h2>Balance Sheet</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <label style={{ color: 'var(--mut)' }}>As of:</label>
          <input type="date" value={asOf} onChange={(e) => setAsOf(e.target.value)} style={{ margin: 0, maxWidth: 200 }} />
          <button className="sec" onClick={load}>Show</button>
        </div>
        {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
      </div>
      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <Block title="Assets" items={(d?.assets as Row[]) ?? []} total={d?.totalAssets} />
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12, flex: '1 1 280px', minWidth: 260 }}>
          <Block title="Liabilities" items={(d?.liabilities as Row[]) ?? []} total={d?.totalLiabilities} />
          <Block title="Equity" items={(d?.equity as Row[]) ?? []} total={d?.totalEquity} />
        </div>
      </div>
      <div className="card" style={{ color: 'var(--mut)' }}>
        Assets: <b>{n(d?.totalAssets)}</b> &nbsp;·&nbsp; Liabilities + Equity: <b>{n(tl)}</b>
      </div>
    </>
  );
}

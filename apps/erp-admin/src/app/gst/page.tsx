'use client';
import { useCallback, useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';
const inr = (v: unknown) => '₹' + Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
export default function GstPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [d, setD] = useState<Row | null>(null); const [err, setErr] = useState('');
  const load = useCallback(() => { financeApi.gstSummary(from, to).then(setD).catch((e) => setErr((e as Error).message)); }, [from, to]);
  useEffect(() => { load(); }, [load]);
  const net = Number(d?.netPayable ?? 0);
  return (<>
    <h2>GST Summary</h2>
    <div className="card" style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
      <label style={{ color: 'var(--mut)' }}>From</label><input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
      <label style={{ color: 'var(--mut)' }}>To</label><input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
      <button className="sec" onClick={load}>Show</button>
    </div>
    <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
      <div className="card" style={{ flex: '1 1 180px', margin: 0 }}><div style={{ color: 'var(--mut)', fontSize: 12 }}>OUTPUT TAX (collected)</div><div style={{ fontSize: 24, fontWeight: 700, color: '#1a7f37' }}>{inr(d?.outputTax)}</div></div>
      <div className="card" style={{ flex: '1 1 180px', margin: 0 }}><div style={{ color: 'var(--mut)', fontSize: 12 }}>INPUT TAX (ITC)</div><div style={{ fontSize: 24, fontWeight: 700, color: '#0969da' }}>{inr(d?.inputTax)}</div></div>
      <div className="card" style={{ flex: '1 1 180px', margin: 0 }}><div style={{ color: 'var(--mut)', fontSize: 12 }}>NET PAYABLE</div><div style={{ fontSize: 24, fontWeight: 700, color: net >= 0 ? '#cf222e' : '#1a7f37' }}>{inr(Math.abs(net))}</div></div>
    </div>
    <div className="card" style={{ color: 'var(--mut)', fontSize: 13 }}>Output/Input tax un journal lines se aata hai jinka sub-ledger <b>TAX</b> hai. Voucher me tax line par sub-ledger TAX set karo. (GSTR-1/3B filing workflow agli depth me.)</div>
    {err && <div className="err">{err}</div>}
  </>);
}

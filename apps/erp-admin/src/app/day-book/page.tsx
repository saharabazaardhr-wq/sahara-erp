'use client';

import { useCallback, useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const n = (v: unknown) => Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

const TYPE_CLR: Record<string, { bg: string; fg: string }> = {
  SALES: { bg: '#e7f4ec', fg: '#1a7f37' },
  RECEIPT: { bg: '#e3f3f0', fg: '#0d7d6c' },
  PAYMENT: { bg: '#fbe9ec', fg: '#b4243a' },
  PURCHASE: { bg: '#fdf1dc', fg: '#9a6700' },
  CONTRA: { bg: '#eef1f5', fg: '#55607a' },
  JOURNAL: { bg: '#e9f0fb', fg: '#2a6ad1' },
  DEBIT_NOTE: { bg: '#fdf1dc', fg: '#9a6700' },
  CREDIT_NOTE: { bg: '#f3eafc', fg: '#7b3fe4' },
};

function TypeChip({ t }: { t: string }) {
  const c = TYPE_CLR[t] ?? { bg: '#eef2ee', fg: '#4a5a52' };
  const label = t.replace('_', ' ').replace(/\b\w/g, (m) => m[0] + m.slice(1).toLowerCase());
  return <span style={{ background: c.bg, color: c.fg, padding: '3px 11px', borderRadius: 20, fontSize: 11, fontWeight: 600 }}>{label}</span>;
}

export default function DayBookPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [rows, setRows] = useState<Row[]>([]);
  const [tb, setTb] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try {
      const [db, trial] = await Promise.all([financeApi.dayBook(from, to), financeApi.trialBalance(to)]);
      setRows(db); setTb(trial);
    } catch (e) { setErr((e as Error).message); }
  }, [from, to]);
  useEffect(() => { load(); }, [load]);

  const tallies = tb ? Number(tb.totalDebit) === Number(tb.totalCredit) : false;

  return (
    <>
      <h2>Day Book</h2>

      <div className="card" style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
        <label style={{ color: 'var(--mut)' }}>From</label>
        <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
        <label style={{ color: 'var(--mut)' }}>To</label>
        <input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
        <button className="sec" onClick={load}>Show</button>
        {tb && (
          <span style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 7, fontSize: 13, fontWeight: 600 }}>
            <span style={{ width: 9, height: 9, borderRadius: '50%', background: tallies ? '#1a7f37' : '#cf222e', display: 'inline-block' }} />
            {tallies ? 'Trial balance tallies' : 'Trial balance mismatch'}
          </span>
        )}
      </div>

      <div className="card">
        <strong>Recent vouchers</strong>
        <table style={{ marginTop: 10 }}>
          <thead><tr>
            <th>Date</th><th>Type</th><th>No.</th><th>Narration</th>
            <th style={{ textAlign: 'right' }}>Debit</th><th style={{ textAlign: 'right' }}>Credit</th>
          </tr></thead>
          <tbody>
            {rows.map((r, i) => (
              <tr key={i}>
                <td>{new Date(String(r.date) + 'T00:00:00').toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })}</td>
                <td><TypeChip t={String(r.voucherType)} /></td>
                <td style={{ fontWeight: 600, color: 'var(--green)' }}>{String(r.documentNo)}</td>
                <td>{String(r.narration ?? '—')}</td>
                <td style={{ textAlign: 'right' }}>{n(r.debit)}</td>
                <td style={{ textAlign: 'right' }}>{n(r.credit)}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={6} style={{ color: 'var(--mut)' }}>No vouchers in this period.</td></tr>}
          </tbody>
        </table>
      </div>
      {err && <div className="err">{err}</div>}
    </>
  );
}

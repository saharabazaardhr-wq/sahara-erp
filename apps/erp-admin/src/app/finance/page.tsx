'use client';

import { useEffect, useState } from 'react';
import { financeApi, Row } from '@/lib/api';

const inr = (v: unknown) => '₹' + Number(v ?? 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function Tile({ label, value, color }: { label: string; value: unknown; color?: string }) {
  return (
    <div className="card" style={{ margin: 0, flex: '1 1 160px', minWidth: 160 }}>
      <div style={{ color: 'var(--mut)', fontSize: 12, textTransform: 'uppercase', letterSpacing: '.03em' }}>{label}</div>
      <div style={{ fontSize: 24, fontWeight: 700, color: color ?? 'inherit', marginTop: 4 }}>{inr(value)}</div>
    </div>
  );
}

export default function FinanceDashboardPage() {
  const [d, setD] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  useEffect(() => {
    financeApi.dashboard().then(setD).catch((e) => setErr((e as Error).message));
  }, []);

  return (
    <>
      <h2>Finance Dashboard</h2>
      {err && <div className="err">{err}</div>}
      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <Tile label="Cash & Bank" value={d?.cashAndBank} color="#1a7f37" />
        <Tile label="Receivable (AR)" value={d?.receivable} color="#0969da" />
        <Tile label="Payable (AP)" value={d?.payable} color="#cf222e" />
        <Tile label="Income (MTD)" value={d?.incomeMtd} color="#1a7f37" />
        <Tile label="Expense (MTD)" value={d?.expenseMtd} color="#9a6700" />
        <Tile label="Net (MTD)" value={d?.netMtd} color={Number(d?.netMtd ?? 0) >= 0 ? '#1a7f37' : '#cf222e'} />
      </div>
      <div className="card" style={{ marginTop: 14 }}>
        <p style={{ color: 'var(--mut)', margin: 0 }}>
          Posted journals: <b>{String(d?.postedJournals ?? 0)}</b>. Ye sab figures posted journal vouchers se live calculate hote hain —
          koi bhi voucher (sales, purchase, payment, receipt, journal) post karte hi Ledger, Trial Balance, P&amp;L, Balance Sheet
          aur ye dashboard apne aap update ho jaate hain.
        </p>
      </div>
    </>
  );
}

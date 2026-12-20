'use client';

import { useEffect, useState } from 'react';
import { accountsApi, financeApi, Account, Row } from '@/lib/api';

const n = (v: unknown) => Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export default function GeneralLedgerPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [accountId, setAccountId] = useState('');
  const [from, setFrom] = useState(today.slice(0, 5) + '01-01');
  const [to, setTo] = useState(today);
  const [d, setD] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  useEffect(() => { accountsApi.list().then((r) => setAccounts(r.content)).catch(() => {}); }, []);

  function load() {
    if (!accountId) { setErr('Account select karo'); return; }
    setErr('');
    financeApi.generalLedger(accountId, from, to).then(setD).catch((e) => setErr((e as Error).message));
  }

  const rows = (d?.rows as Row[]) ?? [];

  return (
    <>
      <h2>General Ledger</h2>
      <div className="card">
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
          <select value={accountId} onChange={(e) => setAccountId(e.target.value)} style={{ margin: 0, minWidth: 220 }}>
            <option value="">— select account —</option>
            {accounts.map((a) => <option key={a.id} value={a.id}>{a.code} · {a.name}</option>)}
          </select>
          <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
          <input type="date" value={to} onChange={(e) => setTo(e.target.value)} style={{ margin: 0, maxWidth: 160 }} />
          <button className="sec" onClick={load}>Show</button>
        </div>
        {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
      </div>

      {d && (
        <div className="card">
          <strong>{String(d.code)} · {String(d.name)}</strong>
          <table style={{ marginTop: 8 }}>
            <thead><tr><th>Date</th><th>Voucher</th><th>Narration</th><th style={{ textAlign: 'right' }}>Debit</th><th style={{ textAlign: 'right' }}>Credit</th><th style={{ textAlign: 'right' }}>Balance</th></tr></thead>
            <tbody>
              <tr style={{ fontStyle: 'italic', color: 'var(--mut)' }}>
                <td colSpan={5}>Opening balance</td><td style={{ textAlign: 'right' }}>{n(d.opening)}</td>
              </tr>
              {rows.map((r, i) => (
                <tr key={i}>
                  <td>{String(r.date)}</td>
                  <td>{String(r.documentNo)} <span style={{ color: 'var(--mut)' }}>{String(r.voucherType)}</span></td>
                  <td>{String(r.narration ?? '')}</td>
                  <td style={{ textAlign: 'right' }}>{Number(r.debit) ? n(r.debit) : ''}</td>
                  <td style={{ textAlign: 'right' }}>{Number(r.credit) ? n(r.credit) : ''}</td>
                  <td style={{ textAlign: 'right' }}>{n(r.balance)}</td>
                </tr>
              ))}
              <tr style={{ fontWeight: 700, borderTop: '2px solid var(--line,#ccc)' }}>
                <td colSpan={5}>Closing balance</td><td style={{ textAlign: 'right' }}>{n(d.closing)}</td>
              </tr>
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}

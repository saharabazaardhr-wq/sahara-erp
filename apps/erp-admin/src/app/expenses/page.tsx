'use client';

import { useCallback, useEffect, useState } from 'react';
import { accountsApi, journalsApi, financeApi, Account, Row } from '@/lib/api';

const n = (v: unknown) => Number(v ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export default function ExpensesPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState(''); const [ok, setOk] = useState('');
  const [f, setF] = useState({ date: today, expenseAccountId: '', payFromId: '', amount: '', narration: '' });

  const load = useCallback(async () => {
    try {
      setAccounts((await accountsApi.list()).content);
      setRows((await financeApi.dayBook(today.slice(0, 8) + '01', today)).filter((r) => r.voucherType === 'PAYMENT'));
    } catch (e) { setErr((e as Error).message); }
  }, [today]);
  useEffect(() => { load(); }, [load]);

  const expenseAccts = accounts.filter((a) => a.accountType === 'EXPENSE');
  const payAccts = accounts.filter((a) => a.accountType === 'ASSET');

  async function save(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    const amt = Number(f.amount);
    if (!f.expenseAccountId || !f.payFromId || !amt) { setErr('Expense account, pay-from aur amount zaroori'); return; }
    try {
      const j = await journalsApi.create({
        voucherType: 'PAYMENT', postingDate: f.date, narration: f.narration || 'Expense',
        lines: [
          { accountId: f.expenseAccountId, debit: amt, credit: 0 },
          { accountId: f.payFromId, debit: 0, credit: amt, subledger: 'CASH' },
        ],
      });
      await journalsApi.post(j.id);
      setOk('Expense recorded'); setF({ ...f, amount: '', narration: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Daily Expenses</h2>
      <div className="card">
        <form onSubmit={save}>
          <strong>Record an expense</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <select value={f.expenseAccountId} onChange={(e) => setF({ ...f, expenseAccountId: e.target.value })}>
              <option value="">— expense head —</option>
              {expenseAccts.map((a) => <option key={a.id} value={a.id}>{a.code} · {a.name}</option>)}
            </select>
            <select value={f.payFromId} onChange={(e) => setF({ ...f, payFromId: e.target.value })}>
              <option value="">— pay from (cash/bank) —</option>
              {payAccts.map((a) => <option key={a.id} value={a.id}>{a.code} · {a.name}</option>)}
            </select>
          </div>
          <div className="row">
            <input type="date" value={f.date} onChange={(e) => setF({ ...f, date: e.target.value })} />
            <input type="number" placeholder="Amount ₹" value={f.amount} onChange={(e) => setF({ ...f, amount: e.target.value })} />
          </div>
          <input placeholder="Narration (e.g. Diesel, Tea, Repair)" value={f.narration} onChange={(e) => setF({ ...f, narration: e.target.value })} />
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Save expense</button>
          <p style={{ color: 'var(--mut)', fontSize: 12, marginBottom: 0 }}>Har expense ek double-entry voucher banata hai (Dr expense / Cr cash-bank) — P&amp;L aur ledger me apne aap chadh jaata hai.</p>
        </form>
      </div>

      <div className="card">
        <strong>This month&apos;s payments</strong>
        <table style={{ marginTop: 8 }}>
          <thead><tr><th>Date</th><th>No.</th><th>Narration</th><th style={{ textAlign: 'right' }}>Amount</th></tr></thead>
          <tbody>
            {rows.map((r, i) => (
              <tr key={i}>
                <td>{String(r.date)}</td><td>{String(r.documentNo)}</td><td>{String(r.narration ?? '')}</td>
                <td style={{ textAlign: 'right' }}>{n(r.debit)}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={4} style={{ color: 'var(--mut)' }}>No expenses yet this month.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

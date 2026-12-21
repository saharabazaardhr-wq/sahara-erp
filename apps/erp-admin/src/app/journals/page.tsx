'use client';

import { useCallback, useEffect, useState } from 'react';
import { accountsApi, journalsApi, Account, Journal } from '@/lib/api';

const VTYPES = ['JOURNAL', 'SALES', 'PURCHASE', 'RECEIPT', 'PAYMENT', 'CONTRA', 'DEBIT_NOTE', 'CREDIT_NOTE'];
const SUBLEDGERS = ['', 'CASH', 'BANK', 'AR', 'AP', 'SALES', 'INVENTORY', 'TAX'];
type Line = { accountId: string; debit: string; credit: string; subledger: string };

const emptyLine = (): Line => ({ accountId: '', debit: '', credit: '', subledger: '' });

export default function JournalsPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [journals, setJournals] = useState<Journal[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [voucherType, setVoucherType] = useState('JOURNAL');
  const [postingDate, setPostingDate] = useState(new Date().toISOString().slice(0, 10));
  const [narration, setNarration] = useState('');
  const [lines, setLines] = useState<Line[]>([emptyLine(), emptyLine()]);

  const load = useCallback(async () => {
    setErr('');
    try {
      setAccounts((await accountsApi.list()).content);
      setJournals((await journalsApi.list()).content);
    } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  const totDr = lines.reduce((s, l) => s + (Number(l.debit) || 0), 0);
  const totCr = lines.reduce((s, l) => s + (Number(l.credit) || 0), 0);
  const balanced = totDr > 0 && totDr === totCr;

  function setLine(i: number, patch: Partial<Line>) {
    setLines(lines.map((l, idx) => (idx === i ? { ...l, ...patch } : l)));
  }

  async function createAndPost(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    if (!balanced) { setErr('Debit aur Credit barabar hone chahiye (balanced entry).'); return; }
    try {
      const body = {
        voucherType, postingDate, narration,
        lines: lines
          .filter((l) => l.accountId && (Number(l.debit) || Number(l.credit)))
          .map((l) => ({
            accountId: l.accountId,
            debit: Number(l.debit) || 0,
            credit: Number(l.credit) || 0,
            subledger: l.subledger || null,
          })),
      };
      const j = await journalsApi.create(body);
      await journalsApi.post(j.id);
      setOk(`Voucher ${j.documentNo ?? ''} posted`);
      setNarration(''); setLines([emptyLine(), emptyLine()]);
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function reverse(id: string, doc: string) {
    setErr(''); setOk('');
    try {
      const r = await journalsApi.reverse(id);
      setOk(`Reversed ${doc} → ${r.documentNo ?? ''}`);
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Journal Vouchers</h2>

      <div className="card">
        <form onSubmit={createAndPost}>
          <strong>New voucher</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <select value={voucherType} onChange={(e) => setVoucherType(e.target.value)}>
              {VTYPES.map((v) => <option key={v} value={v}>{v}</option>)}
            </select>
            <input type="date" value={postingDate} onChange={(e) => setPostingDate(e.target.value)} required />
            <input placeholder="Narration" value={narration} onChange={(e) => setNarration(e.target.value)} />
          </div>

          <table style={{ marginTop: 10 }}>
            <thead><tr><th>Account</th><th>Sub-ledger</th><th>Debit</th><th>Credit</th><th></th></tr></thead>
            <tbody>
              {lines.map((l, i) => (
                <tr key={i}>
                  <td>
                    <select value={l.accountId} onChange={(e) => setLine(i, { accountId: e.target.value })} style={{ margin: 0, minWidth: 200 }}>
                      <option value="">— select account —</option>
                      {accounts.map((a) => <option key={a.id} value={a.id}>{a.code} · {a.name}</option>)}
                    </select>
                  </td>
                  <td>
                    <select value={l.subledger} onChange={(e) => setLine(i, { subledger: e.target.value })} style={{ margin: 0 }}>
                      {SUBLEDGERS.map((s) => <option key={s} value={s}>{s || '—'}</option>)}
                    </select>
                  </td>
                  <td><input type="number" value={l.debit} onChange={(e) => setLine(i, { debit: e.target.value, credit: '' })} style={{ margin: 0, maxWidth: 120 }} /></td>
                  <td><input type="number" value={l.credit} onChange={(e) => setLine(i, { credit: e.target.value, debit: '' })} style={{ margin: 0, maxWidth: 120 }} /></td>
                  <td>{lines.length > 2 && <button type="button" className="sec" onClick={() => setLines(lines.filter((_, idx) => idx !== i))}>✕</button>}</td>
                </tr>
              ))}
              <tr>
                <td colSpan={2} style={{ textAlign: 'right', fontWeight: 600 }}>Totals</td>
                <td style={{ fontWeight: 700 }}>{totDr.toLocaleString('en-IN')}</td>
                <td style={{ fontWeight: 700 }}>{totCr.toLocaleString('en-IN')}</td>
                <td>{balanced ? <span style={{ color: '#1a7f37' }}>✓</span> : <span style={{ color: '#cf222e' }}>≠</span>}</td>
              </tr>
            </tbody>
          </table>

          <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
            <button type="button" className="sec" onClick={() => setLines([...lines, emptyLine()])}>+ Add line</button>
            <button type="submit" disabled={!balanced}>Post voucher</button>
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
        </form>
      </div>

      <div className="card">
        <strong>Recent vouchers</strong>
        <table style={{ marginTop: 8 }}>
          <thead><tr><th>Doc No</th><th>Type</th><th>Debit</th><th>Credit</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {journals.map((j) => (
              <tr key={j.id}>
                <td>{j.documentNo}</td>
                <td>{j.voucherType}</td>
                <td>{Number(j.totalDebit ?? 0).toLocaleString('en-IN')}</td>
                <td>{Number(j.totalCredit ?? 0).toLocaleString('en-IN')}</td>
                <td><span className="chip">{j.status}</span></td>
                <td>{j.status === 'POSTED' && j.voucherType !== 'REVERSAL'
                  ? <button className="sec" onClick={() => reverse(j.id, String(j.documentNo ?? ''))}>Reverse</button>
                  : '—'}</td>
              </tr>
            ))}
            {journals.length === 0 && <tr><td colSpan={6} style={{ color: 'var(--mut)' }}>No vouchers yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

'use client';

import { useCallback, useEffect, useState } from 'react';
import { cashApi, storesApi, accountsApi, Row } from '@/lib/api';

const BOOK_TYPES = ['MAIN', 'PETTY', 'TILL'];
const MOVE_TYPES = ['SALE', 'PAYOUT', 'DEPOSIT_TO_BANK', 'TRANSFER_OUT', 'PETTY_EXPENSE', 'PETTY_TOPUP', 'OPENING_FLOAT', 'ADJUSTMENT'];
const money = (v: unknown) => (v == null ? '—' : `₹${Number(v).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`);

export default function CashPage() {
  const [books, setBooks] = useState<Row[]>([]);
  const [stores, setStores] = useState<Row[]>([]);
  const [accts, setAccts] = useState<Row[]>([]);
  const [tills, setTills] = useState<Row[]>([]);
  const [err, setErr] = useState(''); const [ok, setOk] = useState('');

  // daily cash book view
  const [dayBook, setDayBook] = useState(''); const [dayDate, setDayDate] = useState('');
  const [day, setDay] = useState<Row | null>(null);

  // forms
  const [bk, setBk] = useState({ branchId: '', code: '', name: '', bookType: 'MAIN', glAccountId: '', imprestLimit: '' });
  const [mv, setMv] = useState({ cashBookId: '', txnType: 'SALE', amount: '', counterCashBookId: '', bankAccountId: '', contraAccountId: '', referenceNo: '', narration: '' });
  const [tl, setTl] = useState({ branchId: '', cashBookId: '', terminalCode: '', openingFloat: '' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const [b, s, a, t] = await Promise.all([
        cashApi.books(), storesApi.list(),
        accountsApi.list(0, 200).then((p) => p.content as unknown as Row[]), cashApi.tills(),
      ]);
      setBooks(b); setStores(s); setAccts(a); setTills(t);
    } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  const storeName = (id: unknown) => String(stores.find((s) => s.id === id)?.name ?? String(id ?? '—'));
  const bookName = (id: unknown) => String(books.find((b) => b.id === id)?.name ?? '—');

  async function createBook(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await cashApi.createBook({ ...bk, imprestLimit: bk.imprestLimit ? Number(bk.imprestLimit) : null });
      setOk(`Cash book ${bk.code} created`); setBk({ branchId: '', code: '', name: '', bookType: 'MAIN', glAccountId: '', imprestLimit: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }
  async function move(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await cashApi.move({
        cashBookId: mv.cashBookId, txnType: mv.txnType, amount: Number(mv.amount),
        counterCashBookId: mv.counterCashBookId || null, bankAccountId: mv.bankAccountId || null,
        contraAccountId: mv.contraAccountId || null, referenceNo: mv.referenceNo || null, narration: mv.narration || null,
      });
      setOk('Movement posted to GL'); setMv({ ...mv, amount: '', referenceNo: '', narration: '' });
      if (dayBook) openDay(); load();
    } catch (e) { setErr((e as Error).message); }
  }
  async function openDay() {
    if (!dayBook) return; setErr('');
    try { setDay(await cashApi.day(dayBook, dayDate)); } catch (e) { setErr((e as Error).message); }
  }
  async function lockDay() {
    try { await cashApi.lockDay({ cashBookId: dayBook, bookDate: dayDate || new Date().toISOString().slice(0, 10) }); setOk('Day locked'); openDay(); }
    catch (e) { setErr((e as Error).message); }
  }
  async function reopenDay() {
    try { await cashApi.reopenDay({ cashBookId: dayBook, bookDate: dayDate || new Date().toISOString().slice(0, 10) }); setOk('Day reopened'); openDay(); }
    catch (e) { setErr((e as Error).message); }
  }
  async function openTill(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try { await cashApi.openTill({ ...tl, openingFloat: Number(tl.openingFloat || 0) }); setOk('Till opened'); setTl({ branchId: '', cashBookId: '', terminalCode: '', openingFloat: '' }); load(); }
    catch (e) { setErr((e as Error).message); }
  }
  async function closeTill(id: string) {
    const counted = typeof window !== 'undefined' ? window.prompt('Counted cash in drawer (₹)?') : null;
    if (counted == null) return;
    try { await cashApi.closeTill(id, { countedCash: Number(counted) }); setOk('Till counted — awaiting approval'); load(); }
    catch (e) { setErr((e as Error).message); }
  }
  async function approveTill(id: string, approve: boolean) {
    try { await cashApi.approveTill(id, { approve }); setOk(approve ? 'Till approved (short/excess booked)' : 'Till rejected'); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  const tillChip = (s: string) => ({
    OPEN: { background: '#e7f0fb', color: '#1b5fb0' }, COUNTED: { background: '#fff4e5', color: '#9a5b00' },
    APPROVED: { background: '#e7f4ec', color: '#1a7f37' }, REJECTED: { background: '#fbe9ec', color: '#b4243a' },
  }[s] ?? {});

  const txns = (day?.txns as Row[]) ?? [];

  return (
    <>
      <h2>Cash Management</h2>
      {err && <div className="err">{err}</div>}
      {ok && <div className="ok">{ok}</div>}

      {/* Cash books */}
      <div className="card">
        <strong>Cash books</strong>
        <table style={{ marginTop: 8 }}>
          <thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Branch</th><th style={{ textAlign: 'right' }}>Balance</th></tr></thead>
          <tbody>
            {books.map((b) => (
              <tr key={String(b.id)}>
                <td style={{ fontWeight: 600 }}>{String(b.code)}</td><td>{String(b.name)}</td>
                <td><span className="chip">{String(b.bookType)}</span></td><td>{storeName(b.branchId)}</td>
                <td style={{ textAlign: 'right' }}>{money(b.balance)}</td>
              </tr>
            ))}
            {books.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No cash books yet.</td></tr>}
          </tbody>
        </table>
        <form onSubmit={createBook} style={{ marginTop: 10 }}>
          <div className="row">
            <select value={bk.branchId} onChange={(e) => setBk({ ...bk, branchId: e.target.value })} required>
              <option value="">Branch…</option>{stores.map((s) => <option key={String(s.id)} value={String(s.id)}>{String(s.name)}</option>)}
            </select>
            <select value={bk.bookType} onChange={(e) => setBk({ ...bk, bookType: e.target.value })}>{BOOK_TYPES.map((t) => <option key={t}>{t}</option>)}</select>
          </div>
          <div className="row">
            <input placeholder="Code (e.g. CASH-B1)" value={bk.code} onChange={(e) => setBk({ ...bk, code: e.target.value })} required />
            <input placeholder="Name" value={bk.name} onChange={(e) => setBk({ ...bk, name: e.target.value })} required />
          </div>
          <div className="row">
            <select value={bk.glAccountId} onChange={(e) => setBk({ ...bk, glAccountId: e.target.value })} required>
              <option value="">GL cash ledger…</option>{accts.map((a) => <option key={String(a.id)} value={String(a.id)}>{String(a.code)} — {String(a.name)}</option>)}
            </select>
            <input placeholder="Imprest limit (PETTY, optional)" value={bk.imprestLimit} onChange={(e) => setBk({ ...bk, imprestLimit: e.target.value })} />
          </div>
          <button type="submit">Add cash book</button>
        </form>
      </div>

      {/* Movement */}
      <div className="card">
        <strong>New cash movement</strong>
        <form onSubmit={move} style={{ marginTop: 8 }}>
          <div className="row">
            <select value={mv.cashBookId} onChange={(e) => setMv({ ...mv, cashBookId: e.target.value })} required>
              <option value="">Cash book…</option>{books.map((b) => <option key={String(b.id)} value={String(b.id)}>{String(b.code)} — {String(b.name)}</option>)}
            </select>
            <select value={mv.txnType} onChange={(e) => setMv({ ...mv, txnType: e.target.value })}>{MOVE_TYPES.map((t) => <option key={t}>{t}</option>)}</select>
          </div>
          <div className="row">
            <input placeholder="Amount ₹" value={mv.amount} onChange={(e) => setMv({ ...mv, amount: e.target.value })} required />
            <input placeholder="Reference no" value={mv.referenceNo} onChange={(e) => setMv({ ...mv, referenceNo: e.target.value })} />
          </div>
          <div className="row">
            <select value={mv.counterCashBookId} onChange={(e) => setMv({ ...mv, counterCashBookId: e.target.value })}>
              <option value="">Counter cash book (transfer)…</option>{books.map((b) => <option key={String(b.id)} value={String(b.id)}>{String(b.code)}</option>)}
            </select>
            <select value={mv.contraAccountId} onChange={(e) => setMv({ ...mv, contraAccountId: e.target.value })}>
              <option value="">Contra ledger (expense/income)…</option>{accts.map((a) => <option key={String(a.id)} value={String(a.id)}>{String(a.code)} — {String(a.name)}</option>)}
            </select>
          </div>
          <input placeholder="Narration" value={mv.narration} onChange={(e) => setMv({ ...mv, narration: e.target.value })} />
          <button type="submit">Post movement</button>
          <p style={{ color: 'var(--mut)', fontSize: 12, marginBottom: 0 }}>Deposit-to-bank: bank ledger via Module 9. Transfer: pick a counter cash book. Payout/petty expense: pick a contra ledger.</p>
        </form>
      </div>

      {/* Daily cash book */}
      <div className="card">
        <strong>Daily cash book</strong>
        <div className="row" style={{ marginTop: 8 }}>
          <select value={dayBook} onChange={(e) => setDayBook(e.target.value)}>
            <option value="">Cash book…</option>{books.map((b) => <option key={String(b.id)} value={String(b.id)}>{String(b.code)} — {String(b.name)}</option>)}
          </select>
          <input type="date" value={dayDate} onChange={(e) => setDayDate(e.target.value)} />
        </div>
        <div className="row">
          <button className="sec" type="button" onClick={openDay} disabled={!dayBook}>View day</button>
          <div style={{ display: 'flex', gap: 8 }}>
            <button className="sec" type="button" onClick={lockDay} disabled={!dayBook}>Lock</button>
            <button className="sec" type="button" onClick={reopenDay} disabled={!dayBook}>Reopen</button>
          </div>
        </div>
        {day && (
          <div style={{ marginTop: 10 }}>
            <p style={{ margin: '4px 0' }}>
              Opening <b>{money(day.openingBalance)}</b> · Closing <b>{money(day.closingBalance)}</b> ·
              Status <span className="chip" style={String(day.status) === 'LOCKED' ? { background: '#fbe9ec', color: '#b4243a' } : { background: '#e7f4ec', color: '#1a7f37' }}>{String(day.status)}</span>
            </p>
            <table>
              <thead><tr><th>Type</th><th>Dir</th><th style={{ textAlign: 'right' }}>Amount</th><th>Ref</th><th>Narration</th></tr></thead>
              <tbody>
                {txns.map((t) => (
                  <tr key={String(t.id)}>
                    <td>{String(t.txnType)}</td><td>{String(t.direction)}</td>
                    <td style={{ textAlign: 'right' }}>{money(t.amount)}</td>
                    <td>{String(t.referenceNo ?? '—')}</td><td>{String(t.narration ?? '—')}</td>
                  </tr>
                ))}
                {txns.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No movements this day.</td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Till sessions */}
      <div className="card">
        <strong>POS till sessions</strong>
        <table style={{ marginTop: 8 }}>
          <thead><tr><th>Terminal</th><th>Book</th><th style={{ textAlign: 'right' }}>Float</th><th style={{ textAlign: 'right' }}>Expected</th><th style={{ textAlign: 'right' }}>Counted</th><th style={{ textAlign: 'right' }}>Short/Excess</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {tills.map((s) => (
              <tr key={String(s.id)}>
                <td>{String(s.terminalCode ?? '—')}</td><td>{bookName(s.cashBookId)}</td>
                <td style={{ textAlign: 'right' }}>{money(s.openingFloat)}</td>
                <td style={{ textAlign: 'right' }}>{money(s.expectedCash)}</td>
                <td style={{ textAlign: 'right' }}>{money(s.countedCash)}</td>
                <td style={{ textAlign: 'right', color: Number(s.shortExcess) < 0 ? '#b4243a' : '#1a7f37' }}>{s.shortExcess == null ? '—' : money(s.shortExcess)}</td>
                <td><span className="chip" style={tillChip(String(s.status))}>{String(s.status)}</span></td>
                <td style={{ display: 'flex', gap: 6 }}>
                  {String(s.status) === 'OPEN' && <button className="sec" onClick={() => closeTill(String(s.id))}>Close</button>}
                  {String(s.status) === 'COUNTED' && <>
                    <button className="sec" onClick={() => approveTill(String(s.id), true)}>Approve</button>
                    <button className="sec" onClick={() => approveTill(String(s.id), false)}>Reject</button>
                  </>}
                </td>
              </tr>
            ))}
            {tills.length === 0 && <tr><td colSpan={8} style={{ color: 'var(--mut)' }}>No open till sessions.</td></tr>}
          </tbody>
        </table>
        <form onSubmit={openTill} style={{ marginTop: 10 }}>
          <div className="row">
            <select value={tl.branchId} onChange={(e) => setTl({ ...tl, branchId: e.target.value })} required>
              <option value="">Branch…</option>{stores.map((s) => <option key={String(s.id)} value={String(s.id)}>{String(s.name)}</option>)}
            </select>
            <select value={tl.cashBookId} onChange={(e) => setTl({ ...tl, cashBookId: e.target.value })} required>
              <option value="">Till cash book…</option>{books.filter((b) => b.bookType === 'TILL').map((b) => <option key={String(b.id)} value={String(b.id)}>{String(b.code)} — {String(b.name)}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="Terminal code" value={tl.terminalCode} onChange={(e) => setTl({ ...tl, terminalCode: e.target.value })} />
            <input placeholder="Opening float ₹" value={tl.openingFloat} onChange={(e) => setTl({ ...tl, openingFloat: e.target.value })} />
          </div>
          <button type="submit">Open till</button>
        </form>
      </div>
    </>
  );
}

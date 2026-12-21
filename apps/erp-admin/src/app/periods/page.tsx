'use client';

import { useCallback, useEffect, useState } from 'react';
import { periodsApi, Row } from '@/lib/api';

export default function PeriodsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState(''); const [ok, setOk] = useState('');
  const [f, setF] = useState({ code: '', startDate: '', endDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows(await periodsApi.list()); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try { await periodsApi.create(f); setOk(`Period ${f.code} created`); setF({ code: '', startDate: '', endDate: '' }); load(); }
    catch (e) { setErr((e as Error).message); }
  }
  async function close(id: string) { try { await periodsApi.close(id); setOk('Period locked'); load(); } catch (e) { setErr((e as Error).message); } }
  async function reopen(id: string) {
    const reason = typeof window !== 'undefined' ? window.prompt('Reopen reason?') || '' : '';
    try { await periodsApi.reopen(id, reason); setOk('Period reopened'); load(); } catch (e) { setErr((e as Error).message); }
  }

  const chip = (s: string) => ({ background: s === 'LOCKED' ? '#fbe9ec' : '#e7f4ec', color: s === 'LOCKED' ? '#b4243a' : '#1a7f37' });

  return (
    <>
      <h2>Financial Periods / Year-end</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New period</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code (e.g. 2026-12 or FY2026-27)" value={f.code} onChange={(e) => setF({ ...f, code: e.target.value })} required />
            <div />
          </div>
          <div className="row">
            <label style={{ fontSize: 12, color: 'var(--mut)', display: 'flex', flexDirection: 'column' }}>Start<input type="date" value={f.startDate} onChange={(e) => setF({ ...f, startDate: e.target.value })} required /></label>
            <label style={{ fontSize: 12, color: 'var(--mut)', display: 'flex', flexDirection: 'column' }}>End<input type="date" value={f.endDate} onChange={(e) => setF({ ...f, endDate: e.target.value })} required /></label>
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create period</button>
          <p style={{ color: 'var(--mut)', fontSize: 12, marginBottom: 0 }}>Period LOCK karne par us date-range me koi voucher post nahi hoga (year-end control). Reopen se dobara khulega.</p>
        </form>
      </div>
      <div className="card">
        <table>
          <thead><tr><th>Code</th><th>Start</th><th>End</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {rows.map((p) => (
              <tr key={String(p.id)}>
                <td style={{ fontWeight: 600 }}>{String(p.code)}</td>
                <td>{String(p.startDate)}</td><td>{String(p.endDate)}</td>
                <td><span className="chip" style={chip(String(p.status))}>{String(p.status)}</span></td>
                <td>{String(p.status) === 'LOCKED'
                  ? <button className="sec" onClick={() => reopen(String(p.id))}>Reopen</button>
                  : <button className="sec" onClick={() => close(String(p.id))}>Lock</button>}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No periods yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

'use client';

import { useCallback, useEffect, useState } from 'react';
import { promotionsApi, Promotion } from '@/lib/api';

export default function PromotionsPage() {
  const [rows, setRows] = useState<Promotion[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [f, setF] = useState({ code: '', name: '', promoType: 'PERCENT', startAt: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await promotionsApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      const startAt = f.startAt ? new Date(f.startAt).toISOString() : new Date().toISOString();
      const p = await promotionsApi.create({ code: f.code, name: f.name, promoType: f.promoType, startAt });
      setOk(`Created ${p.code}`);
      setF({ code: '', name: '', promoType: 'PERCENT', startAt: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function activate(id: string) {
    setErr('');
    try { await promotionsApi.activate(id); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Pricing — Promotions</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New promotion</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code" value={f.code} onChange={(e) => setF({ ...f, code: e.target.value })} required />
            <input placeholder="Name" value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} required />
          </div>
          <div className="row">
            <select value={f.promoType} onChange={(e) => setF({ ...f, promoType: e.target.value })}>
              {['PERCENT', 'FIXED', 'MULTIBUY', 'BUNDLE', 'QTY_BREAK', 'COUPON', 'LOYALTY_REDEEM'].map((t) => <option key={t}>{t}</option>)}
            </select>
            <input type="datetime-local" value={f.startAt} onChange={(e) => setF({ ...f, startAt: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create promotion</button>
        </form>
      </div>
      <div className="card">
        <table>
          <thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {rows.map((p) => (
              <tr key={p.id}>
                <td>{p.code}</td><td>{p.name}</td><td>{p.promoType}</td>
                <td><span className="chip">{p.status}</span></td>
                <td>{p.status !== 'ACTIVE' && <button onClick={() => activate(p.id)}>Activate</button>}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={5} style={{ color: 'var(--mut)' }}>No promotions.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

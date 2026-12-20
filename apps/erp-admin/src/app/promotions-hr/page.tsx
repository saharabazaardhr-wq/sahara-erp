'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { lifecycleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function PromotionsHrPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', changeType: 'PROMOTION', fromValue: '', toValue: '', effectiveDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await lifecycleApi.promotions()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await lifecycleApi.createPromotion({
        employeeId: form.employeeId, changeType: form.changeType,
        fromValue: form.fromValue || null, toValue: form.toValue || null, effectiveDate: form.effectiveDate || null,
      });
      setOk('Record created'); setForm({ employeeId: '', changeType: 'PROMOTION', fromValue: '', toValue: '', effectiveDate: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Promotion &amp; Transfer</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New change</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.changeType} onChange={(e) => setForm({ ...form, changeType: e.target.value })}>
              {['PROMOTION', 'TRANSFER', 'DESIGNATION', 'GRADE'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="From (current)" value={form.fromValue} onChange={(e) => setForm({ ...form, fromValue: e.target.value })} />
            <input placeholder="To (new)" value={form.toValue} onChange={(e) => setForm({ ...form, toValue: e.target.value })} />
          </div>
          <input placeholder="Effective date" type="date" value={form.effectiveDate} onChange={(e) => setForm({ ...form, effectiveDate: e.target.value })} />
          <button type="submit">Create</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No records."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => run(() => lifecycleApi.promotionStatus(r.id as string, 'APPROVED'), 'Approved')}>Approve</button>{' '}
              <button className="sec" onClick={() => run(() => lifecycleApi.promotionStatus(r.id as string, 'REJECTED'), 'Rejected')}>Reject</button>
            </>
          )} />
      </div>
    </>
  );
}

'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { peopleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function PerformancePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', periodCode: '', kpiArea: '', score: '', rating: 'MEETS', remarks: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await peopleApi.kpis()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await peopleApi.createKpi({
        employeeId: form.employeeId, periodCode: form.periodCode, kpiArea: form.kpiArea || null,
        score: form.score ? Number(form.score) : null, rating: form.rating, remarks: form.remarks || null,
      });
      setOk('Review saved'); setForm({ employeeId: '', periodCode: '', kpiArea: '', score: '', rating: 'MEETS', remarks: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Performance &amp; KPI</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New review</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Period (2026-Q4) *" value={form.periodCode} onChange={(e) => setForm({ ...form, periodCode: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="KPI area (Sales, Billing accuracy…)" value={form.kpiArea} onChange={(e) => setForm({ ...form, kpiArea: e.target.value })} />
            <input placeholder="Score (0-100)" type="number" value={form.score} onChange={(e) => setForm({ ...form, score: e.target.value })} />
          </div>
          <div className="row">
            <select value={form.rating} onChange={(e) => setForm({ ...form, rating: e.target.value })}>
              {['EXCEEDS', 'MEETS', 'BELOW'].map((r) => <option key={r} value={r}>{r}</option>)}
            </select>
            <input placeholder="Remarks" value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} />
          </div>
          <button type="submit">Save review</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No reviews."
          actions={(r) => <button className="sec" onClick={() => run(() => peopleApi.finalizeKpi(r.id as string), 'Finalized')}>Finalize</button>} />
      </div>
    </>
  );
}

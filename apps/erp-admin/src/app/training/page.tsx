'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { peopleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function TrainingPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ title: '', trainingType: 'INDUCTION', employeeId: '', assignedDate: '', expiryDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await peopleApi.trainings()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await peopleApi.createTraining({
        title: form.title, trainingType: form.trainingType, employeeId: form.employeeId || null,
        assignedDate: form.assignedDate || null, expiryDate: form.expiryDate || null,
      });
      setOk('Training assigned'); setForm({ title: '', trainingType: 'INDUCTION', employeeId: '', assignedDate: '', expiryDate: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Training &amp; Development</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Assign training</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Title *" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
            <select value={form.trainingType} onChange={(e) => setForm({ ...form, trainingType: e.target.value })}>
              {['INDUCTION', 'SAFETY', 'POSH', 'PRODUCT', 'CUSTOMER', 'FIRE', 'FIRST_AID'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Assigned date" type="date" value={form.assignedDate} onChange={(e) => setForm({ ...form, assignedDate: e.target.value })} />
          </div>
          <input placeholder="Expiry date (for refresher)" type="date" value={form.expiryDate} onChange={(e) => setForm({ ...form, expiryDate: e.target.value })} />
          <button type="submit">Assign</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No training records."
          actions={(r) => <button className="sec" onClick={() => run(() => peopleApi.completeTraining(r.id as string), 'Completed')}>Mark completed</button>} />
      </div>
    </>
  );
}

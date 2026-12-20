'use client';

import { useCallback, useEffect, useState } from 'react';
import { peopleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function StaffTasksPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ title: '', detail: '', taskType: 'ADHOC', assignedTo: '', dueDate: '', priority: 'NORMAL' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await peopleApi.tasks()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await peopleApi.createTask({
        title: form.title, detail: form.detail || null, taskType: form.taskType,
        assignedTo: form.assignedTo || null, dueDate: form.dueDate || null, priority: form.priority,
      });
      setOk('Task created'); setForm({ title: '', detail: '', taskType: 'ADHOC', assignedTo: '', dueDate: '', priority: 'NORMAL' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Task &amp; Responsibility</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New task</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Title *" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
            <select value={form.taskType} onChange={(e) => setForm({ ...form, taskType: e.target.value })}>
              {['ADHOC', 'DAILY', 'OPENING', 'CLOSING'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="Assign to (Employee ID)" value={form.assignedTo} onChange={(e) => setForm({ ...form, assignedTo: e.target.value })} />
            <input placeholder="Due date" type="date" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} />
          </div>
          <div className="row">
            <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>
              {['NORMAL', 'HIGH'].map((p) => <option key={p} value={p}>{p}</option>)}
            </select>
            <input placeholder="Detail" value={form.detail} onChange={(e) => setForm({ ...form, detail: e.target.value })} />
          </div>
          <button type="submit">Create task</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No tasks."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => run(() => peopleApi.taskStatus(r.id as string, 'DONE'), 'Done')}>Done</button>{' '}
              <button className="sec" onClick={() => run(() => peopleApi.taskStatus(r.id as string, 'CANCELLED'), 'Cancelled')}>Cancel</button>
            </>
          )} />
      </div>
    </>
  );
}

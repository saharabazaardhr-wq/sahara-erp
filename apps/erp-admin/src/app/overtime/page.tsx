'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { timeApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function OvertimePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', businessDate: '', hours: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await timeApi.overtime()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function request(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await timeApi.requestOvertime({
        employeeId: form.employeeId, businessDate: form.businessDate, hours: Number(form.hours),
      });
      setOk('Overtime logged'); setForm({ employeeId: '', businessDate: '', hours: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function decide(id: string, status: string) {
    setErr(''); setOk('');
    try { await timeApi.decideOvertime(id, status); setOk(status); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Overtime</h2>

      <div className="card">
        <form onSubmit={request}>
          <strong>Log overtime</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Date *" type="date" value={form.businessDate} onChange={(e) => setForm({ ...form, businessDate: e.target.value })} required />
          </div>
          <input placeholder="Hours *" type="number" step="0.5" value={form.hours} onChange={(e) => setForm({ ...form, hours: e.target.value })} required />
          <button type="submit">Log overtime</button>
        </form>
      </div>

      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0 }}>Overtime needs a separate approval — it is not auto-passed from attendance.</p>
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No overtime records."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => decide(r.id as string, 'APPROVED')}>Approve</button>{' '}
              <button className="sec" onClick={() => decide(r.id as string, 'REJECTED')}>Reject</button>
            </>
          )}
        />
      </div>
    </>
  );
}

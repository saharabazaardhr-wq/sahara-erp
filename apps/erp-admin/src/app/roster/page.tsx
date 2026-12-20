'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { timeApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function RosterPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', rosterDate: '', shiftStart: '', shiftEnd: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await timeApi.roster()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function assign(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await timeApi.createRoster({
        employeeId: form.employeeId,
        rosterDate: form.rosterDate,
        shiftStart: form.shiftStart || null,
        shiftEnd: form.shiftEnd || null,
      });
      setOk('Shift assigned'); setForm({ employeeId: '', rosterDate: '', shiftStart: '', shiftEnd: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Shift &amp; Duty Roster</h2>

      <div className="card">
        <form onSubmit={assign}>
          <strong>Assign shift</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Roster date *" type="date" value={form.rosterDate} onChange={(e) => setForm({ ...form, rosterDate: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Shift start" type="time" value={form.shiftStart} onChange={(e) => setForm({ ...form, shiftStart: e.target.value })} />
            <input placeholder="Shift end" type="time" value={form.shiftEnd} onChange={(e) => setForm({ ...form, shiftEnd: e.target.value })} />
          </div>
          <button type="submit">Assign shift</button>
        </form>
      </div>

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No roster entries." />
      </div>
    </>
  );
}

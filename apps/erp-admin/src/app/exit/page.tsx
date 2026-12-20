'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { lifecycleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function ExitPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', resignationDate: '', lastWorkingDay: '', reason: '', noticeDays: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await lifecycleApi.exits()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await lifecycleApi.createExit({
        employeeId: form.employeeId, resignationDate: form.resignationDate || null,
        lastWorkingDay: form.lastWorkingDay || null, reason: form.reason || null,
        noticeDays: form.noticeDays ? Number(form.noticeDays) : null,
      });
      setOk('Exit initiated'); setForm({ employeeId: '', resignationDate: '', lastWorkingDay: '', reason: '', noticeDays: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function settle(id: string) {
    setErr(''); setOk('');
    const le = Number(prompt('Leave encashment (₹)?') || '0');
    const gr = Number(prompt('Gratuity (₹)?') || '0');
    const od = Number(prompt('Other dues (₹)?') || '0');
    const de = Number(prompt('Deductions (₹)?') || '0');
    try {
      await lifecycleApi.settleExit(id, { leaveEncashment: le, gratuity: gr, otherDues: od, deductions: de });
      setOk('F&F settled'); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Exit &amp; Full &amp; Final Settlement</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Initiate exit</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Resignation date" type="date" value={form.resignationDate} onChange={(e) => setForm({ ...form, resignationDate: e.target.value })} />
          </div>
          <div className="row">
            <input placeholder="Last working day" type="date" value={form.lastWorkingDay} onChange={(e) => setForm({ ...form, lastWorkingDay: e.target.value })} />
            <input placeholder="Notice days" type="number" value={form.noticeDays} onChange={(e) => setForm({ ...form, noticeDays: e.target.value })} />
          </div>
          <input placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          <button type="submit">Initiate</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No exits."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => lifecycleApi.exitStatus(id, 'CLEARED').then(load).catch((e) => setErr((e as Error).message))}>Clearance done</button>{' '}
                <button className="sec" onClick={() => settle(id)}>Settle F&amp;F</button>
              </>
            );
          }} />
      </div>
    </>
  );
}

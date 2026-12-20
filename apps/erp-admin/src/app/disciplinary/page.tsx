'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { complianceApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function DisciplinaryPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', incidentType: '', description: '', actionTaken: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await complianceApi.disciplinary()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await complianceApi.createDisciplinary({
        employeeId: form.employeeId, incidentType: form.incidentType,
        description: form.description || null, actionTaken: form.actionTaken || null,
      });
      setOk('Case opened'); setForm({ employeeId: '', incidentType: '', description: '', actionTaken: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Disciplinary</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New case</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Incident type *" value={form.incidentType} onChange={(e) => setForm({ ...form, incidentType: e.target.value })} required />
          </div>
          <input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <input placeholder="Action taken" value={form.actionTaken} onChange={(e) => setForm({ ...form, actionTaken: e.target.value })} />
          <button type="submit">Open case</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No cases."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => run(() => complianceApi.disciplinaryStatus(id, 'SHOW_CAUSE'), 'Show cause')}>Show cause</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.disciplinaryStatus(id, 'INQUIRY'), 'Inquiry')}>Inquiry</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.disciplinaryStatus(id, 'CLOSED'), 'Closed')}>Close</button>
              </>
            );
          }} />
      </div>
    </>
  );
}

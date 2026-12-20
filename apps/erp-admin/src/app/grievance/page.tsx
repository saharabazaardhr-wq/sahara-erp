'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { complianceApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function GrievancePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', category: '', description: '', confidential: false });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await complianceApi.grievances()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await complianceApi.createGrievance({
        employeeId: form.employeeId || null, category: form.category,
        description: form.description || null, confidential: form.confidential,
      });
      setOk('Grievance logged'); setForm({ employeeId: '', category: '', description: '', confidential: false }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function resolve(id: string, status: string) {
    setErr(''); setOk('');
    try {
      const res = status === 'RESOLVED' ? (prompt('Resolution note?') ?? '') : '';
      await complianceApi.resolveGrievance(id, { status, resolution: res || null });
      setOk(status); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Grievance</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Log grievance</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <input placeholder="Category *" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} required />
          </div>
          <input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 8 }}>
            <input type="checkbox" checked={form.confidential} onChange={(e) => setForm({ ...form, confidential: e.target.checked })} style={{ width: 'auto', margin: 0 }} /> Confidential
          </label>
          <button type="submit">Log</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No grievances."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => resolve(id, 'IN_PROGRESS')}>In progress</button>{' '}
                <button className="sec" onClick={() => resolve(id, 'RESOLVED')}>Resolve</button>
              </>
            );
          }} />
      </div>
    </>
  );
}

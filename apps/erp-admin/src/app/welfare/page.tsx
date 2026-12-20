'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { lifecycleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function WelfarePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', benefitType: 'EMP_OF_MONTH', description: '', benefitDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await lifecycleApi.welfare()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await lifecycleApi.createWelfare({
        employeeId: form.employeeId || null, benefitType: form.benefitType,
        description: form.description || null, benefitDate: form.benefitDate || null,
      });
      setOk('Recorded'); setForm({ employeeId: '', benefitType: 'EMP_OF_MONTH', description: '', benefitDate: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Staff Welfare &amp; Recognition</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New record</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.benefitType} onChange={(e) => setForm({ ...form, benefitType: e.target.value })}>
              {['EMP_OF_MONTH', 'FESTIVAL_BONUS', 'MEDICAL', 'INSURANCE', 'AWARD', 'OTHER'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
            <input placeholder="Date" type="date" value={form.benefitDate} onChange={(e) => setForm({ ...form, benefitDate: e.target.value })} />
          </div>
          <button type="submit">Add</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No welfare records." />
      </div>
    </>
  );
}

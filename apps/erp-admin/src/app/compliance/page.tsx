'use client';

import { useCallback, useEffect, useState } from 'react';
import { complianceApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function CompliancePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ lawName: '', activity: '', frequency: 'MONTHLY', dueDate: '', responsible: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await complianceApi.obligations()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await complianceApi.createObligation({
        lawName: form.lawName, activity: form.activity, frequency: form.frequency,
        dueDate: form.dueDate || null, responsible: form.responsible || null,
      });
      setOk('Obligation added'); setForm({ lawName: '', activity: '', frequency: 'MONTHLY', dueDate: '', responsible: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Legal Compliance &amp; Registers</h2>
      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0, fontSize: 13 }}>
          Track statutory activities, returns and registers with their due dates and Green/Amber/Red status.
          Have a CA / labour-law professional confirm the actual applicability and due dates.
        </p>
        <form onSubmit={create}>
          <strong>New obligation / register</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Law / Code *" value={form.lawName} onChange={(e) => setForm({ ...form, lawName: e.target.value })} required />
            <input placeholder="Activity (PF ECR filing, Wage register…) *" value={form.activity} onChange={(e) => setForm({ ...form, activity: e.target.value })} required />
          </div>
          <div className="row">
            <select value={form.frequency} onChange={(e) => setForm({ ...form, frequency: e.target.value })}>
              {['DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL'].map((f) => <option key={f} value={f}>{f}</option>)}
            </select>
            <input placeholder="Due date" type="date" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} />
          </div>
          <input placeholder="Responsible person" value={form.responsible} onChange={(e) => setForm({ ...form, responsible: e.target.value })} />
          <button type="submit">Add</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No obligations tracked."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => run(() => complianceApi.obligationStatus(id, 'GREEN'), 'Done')}>Done</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.obligationStatus(id, 'AMBER'), 'Due soon')}>Due soon</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.obligationStatus(id, 'RED'), 'Overdue')}>Overdue</button>
              </>
            );
          }} />
      </div>
    </>
  );
}

'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker, CandidatePicker } from '@/components/Pickers';
import { joiningApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

const CHECKS: [string, string][] = [
  ['docsVerified', 'Documents verified'],
  ['idCardIssued', 'ID card issued'],
  ['deviceMapped', 'Attendance device mapped'],
  ['departmentAllocated', 'Department allocated'],
  ['trainingAssigned', 'Training assigned'],
];

export default function JoiningPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ candidateId: '', employeeId: '', joinDate: '' });
  const [sel, setSel] = useState<Row | null>(null);

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await joiningApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await joiningApi.create({
        candidateId: form.candidateId || null,
        employeeId: form.employeeId || null,
        joinDate: form.joinDate || null,
      });
      setForm({ candidateId: '', employeeId: '', joinDate: '' });
      setOk('Joining started'); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function toggle(id: string, key: string, value: boolean) {
    setErr('');
    try {
      const updated = await joiningApi.checklist(id, { [key]: value });
      setSel(updated); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function setStatus(id: string, status: string) {
    setErr(''); setOk('');
    try { const u = await joiningApi.checklist(id, { status }); setSel(u); setOk(status); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Joining &amp; Onboarding</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>Start a joining</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <CandidatePicker value={form.candidateId} onChange={(id) => setForm({ ...form, candidateId: id })} />
            <input placeholder="Join date" type="date" value={form.joinDate} onChange={(e) => setForm({ ...form, joinDate: e.target.value })} />
          </div>
          <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} placeholder="Employee (if already created)" />
          <button type="submit">Start joining</button>
        </form>
      </div>

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No joinings yet."
          actions={(r) => <button className="sec" onClick={() => setSel(r)}>Checklist</button>}
        />
      </div>

      {sel && (
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center' }}>
            <strong>Onboarding checklist</strong>
            <button className="sec" style={{ marginLeft: 'auto' }} onClick={() => setSel(null)}>Close</button>
          </div>
          <div style={{ marginTop: 12, display: 'grid', gap: 8 }}>
            {CHECKS.map(([key, label]) => (
              <label key={key} style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <input
                  type="checkbox"
                  checked={!!sel[key]}
                  onChange={(e) => toggle(sel.id as string, key, e.target.checked)}
                  style={{ width: 'auto', margin: 0 }}
                />
                {label}
              </label>
            ))}
          </div>
          <div style={{ marginTop: 14, display: 'flex', gap: 10 }}>
            <button onClick={() => setStatus(sel.id as string, 'COMPLETED')}>Mark completed</button>
            <button className="sec" onClick={() => setStatus(sel.id as string, 'CANCELLED')}>Cancel joining</button>
          </div>
        </div>
      )}
    </>
  );
}

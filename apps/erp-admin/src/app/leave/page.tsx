'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { timeApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function LeavePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', leaveType: 'CL', fromDate: '', toDate: '', reason: '' });
  const [balEmp, setBalEmp] = useState('');
  const [bal, setBal] = useState<Row[]>([]);

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await timeApi.leaves()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function apply(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await timeApi.applyLeave({
        employeeId: form.employeeId, leaveType: form.leaveType,
        fromDate: form.fromDate, toDate: form.toDate, reason: form.reason || null,
      });
      setOk('Leave applied'); setForm({ employeeId: '', leaveType: 'CL', fromDate: '', toDate: '', reason: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function decide(id: string, status: string) {
    setErr(''); setOk('');
    try { await timeApi.decideLeave(id, status); setOk(status); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  async function showBalance() {
    setErr('');
    try { setBal(await timeApi.leaveBalance(balEmp.trim())); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Leave Management</h2>

      <div className="card">
        <form onSubmit={apply}>
          <strong>Apply for leave</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.leaveType} onChange={(e) => setForm({ ...form, leaveType: e.target.value })}>
              {['CL', 'SL', 'EL', 'LWP', 'COMP_OFF', 'MATERNITY', 'PATERNITY'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="From *" type="date" value={form.fromDate} onChange={(e) => setForm({ ...form, fromDate: e.target.value })} required />
            <input placeholder="To *" type="date" value={form.toDate} onChange={(e) => setForm({ ...form, toDate: e.target.value })} required />
          </div>
          <input placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          <button type="submit">Apply</button>
        </form>
      </div>

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No leave applications."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => decide(r.id as string, 'APPROVED')}>Approve</button>{' '}
              <button className="sec" onClick={() => decide(r.id as string, 'REJECTED')}>Reject</button>
            </>
          )}
        />
      </div>

      <div className="card">
        <strong>Leave balance</strong>
        <div style={{ display: 'flex', gap: 10, margin: '10px 0' }}>
          <input placeholder="Employee ID" value={balEmp} onChange={(e) => setBalEmp(e.target.value)} style={{ margin: 0 }} />
          <button onClick={showBalance}>Show</button>
        </div>
        <DataTable rows={bal} empty="No balances yet (set when leaves are approved)." />
      </div>
    </>
  );
}

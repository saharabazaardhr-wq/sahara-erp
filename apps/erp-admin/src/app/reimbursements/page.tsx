'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { benefitsApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function ReimbursementsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', expenseType: 'TRAVEL', amount: '', description: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await benefitsApi.reimbursements()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await benefitsApi.createReimbursement({
        employeeId: form.employeeId, expenseType: form.expenseType, amount: Number(form.amount), description: form.description || null,
      });
      setOk('Claim submitted'); setForm({ employeeId: '', expenseType: 'TRAVEL', amount: '', description: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Expense &amp; Reimbursement</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New claim</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.expenseType} onChange={(e) => setForm({ ...form, expenseType: e.target.value })}>
              {['TRAVEL', 'MEDICAL', 'FOOD', 'UNIFORM', 'OTHER'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="Amount *" type="number" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} required />
            <input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </div>
          <button type="submit">Submit claim</button>
        </form>
      </div>

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No claims."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => run(() => benefitsApi.decideReimbursement(id, 'APPROVED'), 'Approved')}>Approve</button>{' '}
                <button className="sec" onClick={() => run(() => benefitsApi.decideReimbursement(id, 'REJECTED'), 'Rejected')}>Reject</button>{' '}
                <button className="sec" onClick={() => run(() => benefitsApi.decideReimbursement(id, 'PAID'), 'Paid')}>Paid</button>
              </>
            );
          }}
        />
      </div>
    </>
  );
}

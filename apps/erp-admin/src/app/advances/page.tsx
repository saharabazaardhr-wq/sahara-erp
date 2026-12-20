'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker } from '@/components/Pickers';
import { benefitsApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function AdvancesPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ employeeId: '', advanceType: 'ADVANCE', amount: '', installments: '', reason: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await benefitsApi.advances()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await benefitsApi.createAdvance({
        employeeId: form.employeeId, advanceType: form.advanceType, amount: Number(form.amount),
        installments: form.installments ? Number(form.installments) : 1, reason: form.reason || null,
      });
      setOk('Advance requested'); setForm({ employeeId: '', advanceType: 'ADVANCE', amount: '', installments: '', reason: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Advances &amp; Loans</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New advance / loan</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.advanceType} onChange={(e) => setForm({ ...form, advanceType: e.target.value })}>
              {['ADVANCE', 'LOAN', 'FESTIVAL'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="row">
            <input placeholder="Amount *" type="number" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} required />
            <input placeholder="Installments" type="number" value={form.installments} onChange={(e) => setForm({ ...form, installments: e.target.value })} />
          </div>
          <input placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          <button type="submit">Request</button>
        </form>
      </div>

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No advances."
          actions={(r) => {
            const id = r.id as string;
            return (
              <>
                <button className="sec" onClick={() => run(() => benefitsApi.decideAdvance(id, 'APPROVED'), 'Approved')}>Approve</button>{' '}
                <button className="sec" onClick={() => run(() => benefitsApi.decideAdvance(id, 'REJECTED'), 'Rejected')}>Reject</button>{' '}
                <button className="sec" onClick={() => { const a = prompt('Recovery amount this month?'); if (a) run(() => benefitsApi.recoverAdvance(id, Number(a)), 'Recovery recorded'); }}>Recover</button>
              </>
            );
          }}
        />
      </div>
    </>
  );
}

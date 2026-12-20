'use client';

import { useCallback, useEffect, useState } from 'react';
import { complianceApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function PoshPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ complaintNo: '', summary: '', reportedAt: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await complianceApi.posh()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await complianceApi.createPosh({ complaintNo: form.complaintNo, summary: form.summary || null, reportedAt: form.reportedAt || null });
      setOk('Case registered'); setForm({ complaintNo: '', summary: '', reportedAt: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>POSH &amp; Safety — Internal Committee</h2>
      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0, fontSize: 13 }}>
          Confidential. Access should be limited to the Internal Committee — role-based restriction is set up in Phase 8.
        </p>
        <form onSubmit={create}>
          <strong>Register a case</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Complaint no *" value={form.complaintNo} onChange={(e) => setForm({ ...form, complaintNo: e.target.value })} required />
            <input placeholder="Reported on" type="date" value={form.reportedAt} onChange={(e) => setForm({ ...form, reportedAt: e.target.value })} />
          </div>
          <input placeholder="Summary (kept confidential)" value={form.summary} onChange={(e) => setForm({ ...form, summary: e.target.value })} />
          <button type="submit">Register</button>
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
                <button className="sec" onClick={() => run(() => complianceApi.poshStatus(id, 'INQUIRY'), 'Inquiry')}>Inquiry</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.poshStatus(id, 'COMPLETED'), 'Completed')}>Complete</button>{' '}
                <button className="sec" onClick={() => run(() => complianceApi.poshStatus(id, 'CLOSED'), 'Closed')}>Close</button>
              </>
            );
          }} />
      </div>
    </>
  );
}

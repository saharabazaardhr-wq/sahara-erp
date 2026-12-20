'use client';

import { useCallback, useEffect, useState } from 'react';
import { lifecycleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function ContractorsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ agencyName: '', serviceType: '', contact: '', licenseNo: '', pfCompliant: false, esiCompliant: false, contractEnd: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await lifecycleApi.contractors()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await lifecycleApi.createContractor({
        agencyName: form.agencyName, serviceType: form.serviceType || null, contact: form.contact || null,
        licenseNo: form.licenseNo || null, pfCompliant: form.pfCompliant, esiCompliant: form.esiCompliant,
        contractEnd: form.contractEnd || null,
      });
      setOk('Contractor added'); setForm({ agencyName: '', serviceType: '', contact: '', licenseNo: '', pfCompliant: false, esiCompliant: false, contractEnd: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Contractor / Outsourced Staff</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New agency</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Agency name *" value={form.agencyName} onChange={(e) => setForm({ ...form, agencyName: e.target.value })} required />
            <input placeholder="Service (HOUSEKEEPING/SECURITY)" value={form.serviceType} onChange={(e) => setForm({ ...form, serviceType: e.target.value })} />
          </div>
          <div className="row">
            <input placeholder="Contact" value={form.contact} onChange={(e) => setForm({ ...form, contact: e.target.value })} />
            <input placeholder="Licence no" value={form.licenseNo} onChange={(e) => setForm({ ...form, licenseNo: e.target.value })} />
          </div>
          <div className="row">
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <input type="checkbox" checked={form.pfCompliant} onChange={(e) => setForm({ ...form, pfCompliant: e.target.checked })} style={{ width: 'auto', margin: 0 }} /> PF compliant
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <input type="checkbox" checked={form.esiCompliant} onChange={(e) => setForm({ ...form, esiCompliant: e.target.checked })} style={{ width: 'auto', margin: 0 }} /> ESI compliant
            </label>
          </div>
          <input placeholder="Contract end date" type="date" value={form.contractEnd} onChange={(e) => setForm({ ...form, contractEnd: e.target.value })} />
          <button type="submit">Add agency</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No contractors."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => run(() => lifecycleApi.contractorStatus(r.id as string, 'SUSPENDED'), 'Suspended')}>Suspend</button>{' '}
              <button className="sec" onClick={() => run(() => lifecycleApi.contractorStatus(r.id as string, 'ENDED'), 'Ended')}>End</button>
            </>
          )} />
      </div>
    </>
  );
}

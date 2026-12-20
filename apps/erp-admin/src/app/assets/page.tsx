'use client';

import { useCallback, useEffect, useState } from 'react';
import { lifecycleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function AssetsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ assetType: 'ID_CARD', code: '', assignedTo: '', issueDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await lifecycleApi.assets()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await lifecycleApi.createAsset({
        assetType: form.assetType, code: form.code || null,
        assignedTo: form.assignedTo || null, issueDate: form.issueDate || null,
      });
      setOk('Asset issued'); setForm({ assetType: 'ID_CARD', code: '', assignedTo: '', issueDate: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Assets &amp; Uniform</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Issue asset</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <select value={form.assetType} onChange={(e) => setForm({ ...form, assetType: e.target.value })}>
              {['ID_CARD', 'UNIFORM', 'DEVICE', 'SHOES', 'OTHER'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
            <input placeholder="Code / serial" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} />
          </div>
          <div className="row">
            <input placeholder="Assign to (Employee ID)" value={form.assignedTo} onChange={(e) => setForm({ ...form, assignedTo: e.target.value })} />
            <input placeholder="Issue date" type="date" value={form.issueDate} onChange={(e) => setForm({ ...form, issueDate: e.target.value })} />
          </div>
          <button type="submit">Issue</button>
        </form>
      </div>
      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable rows={rows} empty="No assets."
          actions={(r) => <button className="sec" onClick={() => lifecycleApi.returnAsset(r.id as string).then(() => { setOk('Returned'); load(); }).catch((e) => setErr((e as Error).message))}>Mark returned</button>} />
      </div>
    </>
  );
}

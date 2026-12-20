'use client';

import { useCallback, useEffect, useState } from 'react';
import { adminApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function CompaniesPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ code: '', legalName: '', tradeName: '', gstin: '', pan: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows(await adminApi.companies()); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await adminApi.createCompany({
        code: form.code, legalName: form.legalName, tradeName: form.tradeName || null,
        gstin: form.gstin || null, pan: form.pan || null,
      });
      setOk(`Company ${form.code} added`);
      setForm({ code: '', legalName: '', tradeName: '', gstin: '', pan: '' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Companies / Entities</h2>
      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0, fontSize: 13 }}>
          Add other legal entities (e.g. Sahara Homestay PG). Each company's data stays isolated.
          Create a user for the new company from Users &amp; Roles (set its company).
        </p>
        <form onSubmit={create}>
          <strong>New company</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Code * (e.g. PG)" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required />
            <input placeholder="Legal name *" value={form.legalName} onChange={(e) => setForm({ ...form, legalName: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Trade name" value={form.tradeName} onChange={(e) => setForm({ ...form, tradeName: e.target.value })} />
            <input placeholder="GSTIN" value={form.gstin} onChange={(e) => setForm({ ...form, gstin: e.target.value })} />
          </div>
          <input placeholder="PAN" value={form.pan} onChange={(e) => setForm({ ...form, pan: e.target.value })} />
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Add company</button>
        </form>
      </div>
      <div className="card">
        <DataTable rows={rows} empty="No companies." />
      </div>
    </>
  );
}

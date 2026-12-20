'use client';

import { useCallback, useEffect, useState } from 'react';
import { peopleApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function NoticesPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ title: '', body: '', audience: 'ALL' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await peopleApi.comms()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await peopleApi.createComm({ title: form.title, body: form.body || null, audience: form.audience });
      setOk('Notice published'); setForm({ title: '', body: '', audience: 'ALL' }); load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Staff Communication — Notices &amp; Circulars</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>New notice</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Title *" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
            <select value={form.audience} onChange={(e) => setForm({ ...form, audience: e.target.value })}>
              {['ALL', 'BRANCH', 'DEPARTMENT'].map((a) => <option key={a} value={a}>{a}</option>)}
            </select>
          </div>
          <textarea placeholder="Message" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} rows={4} style={{ width: '100%', padding: 10, borderRadius: 8, border: '1px solid var(--line, #ddd)', fontFamily: 'inherit' }} />
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Publish notice</button>
        </form>
      </div>
      <div className="card">
        <strong>Published notices</strong>
        <div style={{ marginTop: 10 }}><DataTable rows={rows} empty="No notices yet." /></div>
      </div>
    </>
  );
}

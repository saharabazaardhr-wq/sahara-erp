'use client';

import { useCallback, useEffect, useState } from 'react';
import { adminApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function AuditPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await adminApi.audit()).content); } catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  return (
    <>
      <h2>Audit &amp; Security Log</h2>
      <div className="card">
        <div style={{ display: 'flex', marginBottom: 12 }}>
          <p style={{ color: 'var(--mut)', margin: 0, fontSize: 13 }}>Every sensitive admin action (user &amp; company changes) is logged here with who and when.</p>
          <button className="sec" style={{ marginLeft: 'auto' }} onClick={load}>Refresh</button>
        </div>
        {err && <div className="err">{err}</div>}
        <DataTable rows={rows} empty="No audit entries yet." />
      </div>
    </>
  );
}

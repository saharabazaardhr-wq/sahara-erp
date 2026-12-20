'use client';

import { useCallback, useEffect, useState } from 'react';
import { returnsApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function ReturnsPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await returnsApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function process(id: string) {
    setErr(''); setOk('');
    try { await returnsApi.process(id); setOk('Processed'); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Returns</h2>
      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0 }}>
          Returns are raised at the counter and the customer app. Approve and settle refunds here.
        </p>
        <div style={{ display: 'flex', marginBottom: 12 }}>
          <button className="sec" onClick={load} style={{ marginLeft: 'auto' }}>Refresh</button>
        </div>
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No returns yet."
          actions={(r) => <button className="sec" onClick={() => process(r.id as string)}>Process</button>}
        />
      </div>
    </>
  );
}

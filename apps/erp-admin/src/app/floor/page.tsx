'use client';

import { useCallback, useEffect, useState } from 'react';
import { opsApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

type Tab = 'tasks' | 'wastage';

export default function FloorPage() {
  const [tab, setTab] = useState<Tab>('tasks');
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ storeId: '', taskType: '', title: '', priority: '' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const data = tab === 'tasks' ? await opsApi.tasks() : await opsApi.wastage();
      setRows(data.content);
    } catch (e) { setErr((e as Error).message); }
  }, [tab]);

  useEffect(() => { load(); }, [load]);

  async function createTask(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await opsApi.createTask({
        storeId: form.storeId,
        taskType: form.taskType,
        title: form.title,
        priority: form.priority || 'NORMAL',
        requiresEvidence: false,
      });
      setOk(`Task created`);
      setForm({ storeId: '', taskType: '', title: '', priority: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Floor Ops & Wastage</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10 }}>
          <button className={tab === 'tasks' ? '' : 'sec'} onClick={() => setTab('tasks')}>Floor tasks</button>
          <button className={tab === 'wastage' ? '' : 'sec'} onClick={() => setTab('wastage')}>Wastage</button>
          <button className="sec" onClick={load} style={{ marginLeft: 'auto' }}>Refresh</button>
        </div>
      </div>

      {tab === 'tasks' && (
        <div className="card">
          <form onSubmit={createTask}>
            <strong>New floor task</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Store ID *" value={form.storeId} onChange={(e) => setForm({ ...form, storeId: e.target.value })} required />
              <input placeholder="Task type * (e.g. RESTOCK)" value={form.taskType} onChange={(e) => setForm({ ...form, taskType: e.target.value })} required />
            </div>
            <div className="row">
              <input placeholder="Title *" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
              <input placeholder="Priority (NORMAL/HIGH)" value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })} />
            </div>
            <button type="submit">Create task</button>
          </form>
        </div>
      )}

      <div className="card">
        {tab === 'wastage' && (
          <p style={{ color: 'var(--mut)', marginTop: 0 }}>
            Wastage entries are captured on the floor (perishables, damages). Approve and post them to stock & finance here.
          </p>
        )}
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty={tab === 'tasks' ? 'No tasks yet.' : 'No wastage entries yet.'}
          actions={tab === 'tasks'
            ? (r) => (
              <>
                <button className="sec" onClick={() => doAction(r.id as string, 'START')}>Start</button>{' '}
                <button className="sec" onClick={() => doAction(r.id as string, 'COMPLETE')}>Complete</button>
              </>
            )
            : (r) => <button className="sec" onClick={async () => { try { await opsApi.postWastage(r.id as string); setOk('Posted'); load(); } catch (e) { setErr((e as Error).message); } }}>Post</button>}
        />
      </div>
    </>
  );

  async function doAction(id: string, action: string) {
    setErr(''); setOk('');
    try { await opsApi.taskAction(id, { action }); setOk(action); load(); }
    catch (e) { setErr((e as Error).message); }
  }
}

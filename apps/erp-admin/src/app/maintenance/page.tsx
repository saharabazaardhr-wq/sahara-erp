'use client';

import { useCallback, useEffect, useState } from 'react';
import { maintenanceApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

type Tab = 'equipment' | 'tickets' | 'incidents';

export default function MaintenancePage() {
  const [tab, setTab] = useState<Tab>('equipment');
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [eq, setEq] = useState({ code: '', name: '', equipType: '', serialNo: '' });
  const [tk, setTk] = useState({ equipmentId: '', issue: '', severity: '' });
  const [inc, setInc] = useState({ incidentType: '', severity: '', description: '' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const data = tab === 'equipment' ? await maintenanceApi.equipment()
        : tab === 'tickets' ? await maintenanceApi.tickets()
          : await maintenanceApi.incidents();
      setRows(data.content);
    } catch (e) { setErr((e as Error).message); }
  }, [tab]);

  useEffect(() => { load(); }, [load]);

  async function submit(e: React.FormEvent, fn: () => Promise<Row>, done: () => void, msg: string) {
    e.preventDefault(); setErr(''); setOk('');
    try { await fn(); setOk(msg); done(); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Maintenance & Security</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10 }}>
          <button className={tab === 'equipment' ? '' : 'sec'} onClick={() => setTab('equipment')}>Equipment</button>
          <button className={tab === 'tickets' ? '' : 'sec'} onClick={() => setTab('tickets')}>Breakdown tickets</button>
          <button className={tab === 'incidents' ? '' : 'sec'} onClick={() => setTab('incidents')}>Incidents</button>
        </div>
      </div>

      {tab === 'equipment' && (
        <div className="card">
          <form onSubmit={(e) => submit(e, () => maintenanceApi.createEquipment({ ...eq, serialNo: eq.serialNo || null }), () => setEq({ code: '', name: '', equipType: '', serialNo: '' }), `Added ${eq.name}`)}>
            <strong>New equipment</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Code *" value={eq.code} onChange={(e) => setEq({ ...eq, code: e.target.value })} required />
              <input placeholder="Name *" value={eq.name} onChange={(e) => setEq({ ...eq, name: e.target.value })} required />
            </div>
            <div className="row">
              <input placeholder="Type * (e.g. CHILLER)" value={eq.equipType} onChange={(e) => setEq({ ...eq, equipType: e.target.value })} required />
              <input placeholder="Serial no" value={eq.serialNo} onChange={(e) => setEq({ ...eq, serialNo: e.target.value })} />
            </div>
            <button type="submit">Add equipment</button>
          </form>
        </div>
      )}

      {tab === 'tickets' && (
        <div className="card">
          <form onSubmit={(e) => submit(e, () => maintenanceApi.raiseTicket({ equipmentId: tk.equipmentId, issue: tk.issue, severity: tk.severity || null }), () => setTk({ equipmentId: '', issue: '', severity: '' }), 'Ticket raised')}>
            <strong>Raise breakdown ticket</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Equipment ID *" value={tk.equipmentId} onChange={(e) => setTk({ ...tk, equipmentId: e.target.value })} required />
              <input placeholder="Severity (LOW/HIGH)" value={tk.severity} onChange={(e) => setTk({ ...tk, severity: e.target.value })} />
            </div>
            <input placeholder="Issue *" value={tk.issue} onChange={(e) => setTk({ ...tk, issue: e.target.value })} required />
            <button type="submit">Raise ticket</button>
          </form>
        </div>
      )}

      {tab === 'incidents' && (
        <div className="card">
          <form onSubmit={(e) => submit(e, () => maintenanceApi.logIncident({ incidentType: inc.incidentType, severity: inc.severity || null, description: inc.description || null }), () => setInc({ incidentType: '', severity: '', description: '' }), 'Incident logged')}>
            <strong>Log incident</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Type * (e.g. THEFT)" value={inc.incidentType} onChange={(e) => setInc({ ...inc, incidentType: e.target.value })} required />
              <input placeholder="Severity" value={inc.severity} onChange={(e) => setInc({ ...inc, severity: e.target.value })} />
            </div>
            <input placeholder="Description" value={inc.description} onChange={(e) => setInc({ ...inc, description: e.target.value })} />
            <button type="submit">Log incident</button>
          </form>
        </div>
      )}

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No records yet."
          actions={tab === 'tickets'
            ? (r) => <button className="sec" onClick={async () => { try { await maintenanceApi.resolveTicket(r.id as string); setOk('Resolved'); load(); } catch (e) { setErr((e as Error).message); } }}>Resolve</button>
            : undefined}
        />
      </div>
    </>
  );
}

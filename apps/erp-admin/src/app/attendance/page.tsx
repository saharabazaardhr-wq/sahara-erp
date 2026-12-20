'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker, getEmployeeMap, employeeLabel } from '@/components/Pickers';
import { timeApi, Row } from '@/lib/api';

const STATUSES = ['PRESENT', 'ABSENT', 'LATE', 'HALF_DAY', 'LEAVE', 'HOLIDAY', 'WEEKOFF'];

export default function AttendancePage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [empMap, setEmpMap] = useState<Map<string, Row>>(new Map());
  const [filterDate, setFilterDate] = useState('');
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({
    employeeId: '', markDate: new Date().toISOString().slice(0, 10),
    inTime: '', outTime: '', status: 'PRESENT', lateMinutes: '', reason: '',
  });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await timeApi.attendance(filterDate)).content); }
    catch (e) { setErr((e as Error).message); }
  }, [filterDate]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { getEmployeeMap().then(setEmpMap).catch(() => {}); }, []);

  function iso(dateStr: string, timeStr: string): string | null {
    if (!timeStr) return null;
    const d = dateStr || new Date().toISOString().slice(0, 10);
    const dt = new Date(`${d}T${timeStr}`);
    return isNaN(dt.getTime()) ? null : dt.toISOString();
  }

  async function mark(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      await timeApi.mark({
        employeeId: form.employeeId,
        businessDate: form.markDate || null,
        status: form.status,
        lateMinutes: form.lateMinutes ? Number(form.lateMinutes) : null,
        reason: form.reason || null,
        source: 'MANUAL',
        checkIn: iso(form.markDate, form.inTime),
        checkOut: iso(form.markDate, form.outTime),
      });
      setOk('Attendance marked');
      setForm({ ...form, employeeId: '', inTime: '', outTime: '', lateMinutes: '', reason: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  function gpsMark() {
    setErr(''); setOk('');
    if (!form.employeeId) { setErr('Pehle employee select karo'); return; }
    if (!navigator.geolocation) { setErr('Is device par GPS available nahi hai'); return; }
    setBusy(true);
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          await timeApi.mark({
            employeeId: form.employeeId,
            businessDate: form.markDate || null,
            status: 'PRESENT',
            source: 'GEO',
            checkIn: new Date().toISOString(),
            latitude: pos.coords.latitude,
            longitude: pos.coords.longitude,
          });
          setOk(`GPS attendance marked (±${Math.round(pos.coords.accuracy)}m)`);
          setForm({ ...form, employeeId: '' });
          load();
        } catch (e) { setErr((e as Error).message); }
        finally { setBusy(false); }
      },
      (e) => { setErr('GPS error: ' + e.message); setBusy(false); },
      { enableHighAccuracy: true, timeout: 10000 },
    );
  }

  const t = (v: unknown) => v ? new Date(String(v)).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) : '—';

  return (
    <>
      <h2>Attendance</h2>

      <div className="card">
        <form onSubmit={mark}>
          <strong>Manual mark / regularize</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <EmployeePicker value={form.employeeId} onChange={(id) => setForm({ ...form, employeeId: id })} required />
            <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
          <div className="row">
            <label style={{ display: 'flex', flexDirection: 'column', fontSize: 12, color: 'var(--mut)' }}>
              Date<input type="date" value={form.markDate} onChange={(e) => setForm({ ...form, markDate: e.target.value })} required />
            </label>
            <label style={{ display: 'flex', flexDirection: 'column', fontSize: 12, color: 'var(--mut)' }}>
              In time<input type="time" value={form.inTime} onChange={(e) => setForm({ ...form, inTime: e.target.value })} />
            </label>
            <label style={{ display: 'flex', flexDirection: 'column', fontSize: 12, color: 'var(--mut)' }}>
              Out time<input type="time" value={form.outTime} onChange={(e) => setForm({ ...form, outTime: e.target.value })} />
            </label>
          </div>
          <div className="row">
            <input placeholder="Late minutes" type="number" value={form.lateMinutes} onChange={(e) => setForm({ ...form, lateMinutes: e.target.value })} />
            <input placeholder="Reason (for correction)" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button type="submit">Mark (manual)</button>
            <button type="button" className="sec" onClick={gpsMark} disabled={busy}>
              {busy ? 'Getting location…' : '📍 Mark present with GPS'}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12, alignItems: 'center' }}>
          <label style={{ color: 'var(--mut)' }}>Date:</label>
          <input type="date" value={filterDate} onChange={(e) => setFilterDate(e.target.value)} style={{ margin: 0, maxWidth: 200 }} />
          <button className="sec" onClick={load}>Show</button>
          <button className="sec" onClick={() => setFilterDate('')}>All</button>
        </div>
        <table>
          <thead><tr>
            <th>Employee</th><th>Date</th><th>In</th><th>Out</th><th>Status</th><th>Late</th><th>Source</th><th>Location</th>
          </tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={String(r.id)}>
                <td>{employeeLabel(empMap.get(String(r.employeeId)))}</td>
                <td>{String(r.businessDate ?? '—')}</td>
                <td>{t(r.checkIn)}</td>
                <td>{t(r.checkOut)}</td>
                <td><span className="chip">{String(r.status ?? '')}</span></td>
                <td>{r.lateMinutes ? `${r.lateMinutes}m` : '—'}</td>
                <td>{String(r.source ?? '')}</td>
                <td>{r.latitude && r.longitude
                  ? <a href={`https://maps.google.com/?q=${r.latitude},${r.longitude}`} target="_blank" rel="noreferrer">map</a>
                  : '—'}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={8} style={{ color: 'var(--mut)' }}>No attendance records.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

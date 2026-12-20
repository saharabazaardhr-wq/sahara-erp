'use client';

import { useCallback, useEffect, useState } from 'react';
import { getEmployeeMap, employeeLabel } from '@/components/Pickers';
import { timeApi, Row } from '@/lib/api';

const CODE: Record<string, string> = {
  PRESENT: 'P', LATE: 'L', HALF_DAY: 'H', ABSENT: 'A', LEAVE: 'LV', HOLIDAY: 'HO', WEEKOFF: 'WO',
};
const COLOR: Record<string, string> = {
  P: '#1a7f37', L: '#9a6700', H: '#9a6700', A: '#cf222e', LV: '#0969da', HO: '#6e7781', WO: '#6e7781',
};

export default function AttendanceSheetPage() {
  const [month, setMonth] = useState(new Date().toISOString().slice(0, 7)); // YYYY-MM
  const [rows, setRows] = useState<Row[]>([]);
  const [empMap, setEmpMap] = useState<Map<string, Row>>(new Map());
  const [err, setErr] = useState('');

  useEffect(() => { getEmployeeMap().then(setEmpMap).catch(() => {}); }, []);

  const load = useCallback(async () => {
    setErr('');
    try {
      const [y, m] = month.split('-').map(Number);
      const from = `${month}-01`;
      const to = `${month}-${String(new Date(y, m, 0).getDate()).padStart(2, '0')}`;
      setRows(await timeApi.range(from, to));
    } catch (e) { setErr((e as Error).message); }
  }, [month]);

  useEffect(() => { load(); }, [load]);

  const [y, m] = month.split('-').map(Number);
  const daysInMonth = new Date(y, m, 0).getDate();
  const days = Array.from({ length: daysInMonth }, (_, i) => i + 1);

  // employeeId -> { day -> code }
  const byEmp = new Map<string, Record<number, string>>();
  for (const r of rows) {
    const eid = String(r.employeeId);
    const day = Number(String(r.businessDate).slice(8, 10));
    const code = CODE[String(r.status)] ?? '·';
    if (!byEmp.has(eid)) byEmp.set(eid, {});
    byEmp.get(eid)![day] = code;
  }
  const empIds = [...byEmp.keys()].sort((a, b) =>
    employeeLabel(empMap.get(a)).localeCompare(employeeLabel(empMap.get(b))));

  const presentCount = (d: Record<number, string>) =>
    Object.values(d).filter((c) => c === 'P' || c === 'L' || c === 'H').length;

  const cell: React.CSSProperties = { border: '1px solid var(--line,#e2e2e2)', padding: '4px 6px', textAlign: 'center', fontSize: 12, minWidth: 26 };
  const head: React.CSSProperties = { ...cell, background: 'var(--muted-bg,#f6f8fa)', fontWeight: 600, position: 'sticky', top: 0 };

  return (
    <>
      <h2>Monthly Attendance Sheet</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
          <label style={{ color: 'var(--mut)' }}>Month:</label>
          <input type="month" value={month} onChange={(e) => setMonth(e.target.value)} style={{ margin: 0, maxWidth: 200 }} />
          <button className="sec" onClick={load}>Show</button>
          <span style={{ color: 'var(--mut)', fontSize: 13 }}>P=Present · L=Late · H=Half · A=Absent · LV=Leave · WO=Week-off · HO=Holiday</span>
        </div>
        {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
      </div>

      <div className="card" style={{ overflowX: 'auto' }}>
        {empIds.length === 0 ? (
          <div style={{ color: 'var(--mut)' }}>Is month me koi attendance record nahi mila.</div>
        ) : (
          <table style={{ borderCollapse: 'collapse', width: 'max-content' }}>
            <thead>
              <tr>
                <th style={{ ...head, textAlign: 'left', minWidth: 160, left: 0, zIndex: 2 }}>Employee</th>
                {days.map((d) => <th key={d} style={head}>{d}</th>)}
                <th style={{ ...head, minWidth: 48 }}>Present</th>
              </tr>
            </thead>
            <tbody>
              {empIds.map((eid) => {
                const d = byEmp.get(eid)!;
                return (
                  <tr key={eid}>
                    <td style={{ ...cell, textAlign: 'left', fontWeight: 600, position: 'sticky', left: 0, background: 'var(--card,#fff)' }}>
                      {employeeLabel(empMap.get(eid))}
                    </td>
                    {days.map((day) => {
                      const c = d[day];
                      return <td key={day} style={{ ...cell, color: c ? COLOR[c] : 'var(--line,#ccc)', fontWeight: c ? 700 : 400 }}>{c ?? '·'}</td>;
                    })}
                    <td style={{ ...cell, fontWeight: 700 }}>{presentCount(d)}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>

      <div className="card">
        <strong>Payroll link</strong>
        <p style={{ color: 'var(--mut)', fontSize: 13, marginBottom: 0 }}>
          Payroll calculate karte waqt salary in hi present days ke hisaab se prorate hoti hai
          (present days ÷ month days). Agar kisi employee ki is month koi attendance mark nahi hui,
          to full salary di jaati hai (galti se zero na ho). Present days payroll salary sheet me bhi dikhte hain.
        </p>
      </div>
    </>
  );
}

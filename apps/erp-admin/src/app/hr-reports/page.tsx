'use client';

import { useEffect, useState } from 'react';
import { dashboardApi, Row } from '@/lib/api';

const LABELS: Record<string, string> = {
  totalEmployees: 'Total staff',
  activeEmployees: 'Active staff',
  onLeaveEmployees: 'Staff on leave status',
  presentToday: 'Present today',
  absentToday: 'Absent today',
  lateToday: 'Late today',
  onLeaveToday: 'On leave today',
  openRequisitions: 'Open vacancies',
  pendingLeaves: 'Pending leave approvals',
  pendingAdvances: 'Pending advance approvals',
  complianceRed: 'Compliance overdue',
  complianceAmber: 'Compliance due soon',
};

export default function HrReportsPage() {
  const [s, setS] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  useEffect(() => {
    dashboardApi.summary().then(setS).catch((e) => setErr((e as Error).message));
  }, []);

  return (
    <>
      <h2>HR MIS Reports</h2>
      <div className="card">
        <p style={{ color: 'var(--mut)', marginTop: 0, fontSize: 13 }}>
          Live HR snapshot across all branches. Detailed CSV/PDF exports (salary register, muster, PF/ESI summaries) build on this in later updates.
        </p>
        {err && <div className="err">{err}</div>}
        <table>
          <thead><tr><th>Metric</th><th>Value</th></tr></thead>
          <tbody>
            {Object.entries(LABELS).map(([k, label]) => (
              <tr key={k}><td>{label}</td><td><b>{s ? String(s[k] ?? 0) : '—'}</b></td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

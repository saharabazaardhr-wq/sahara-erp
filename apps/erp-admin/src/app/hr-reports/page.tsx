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

  function exportCsv() {
    if (!s) return;
    const rows = [['Metric', 'Value'], ...Object.entries(LABELS).map(([k, label]) => [label, String(s[k] ?? 0)])];
    const csv = rows.map((r) => r.map((c) => `"${c}"`).join(',')).join('\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv' }));
    const a = document.createElement('a');
    a.href = url; a.download = `hr-report-${new Date().toISOString().slice(0, 10)}.csv`; a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <>
      <h2>HR MIS Reports</h2>
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
          <p style={{ color: 'var(--mut)', margin: 0, fontSize: 13 }}>Live HR snapshot across all branches.</p>
          <button className="sec" onClick={exportCsv} disabled={!s}>⬇ Export CSV</button>
        </div>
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

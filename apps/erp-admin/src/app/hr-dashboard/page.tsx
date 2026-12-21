'use client';

import { useEffect, useState } from 'react';
import { dashboardApi, Row } from '@/lib/api';

const CARDS: { key: string; label: string }[] = [
  { key: 'totalEmployees', label: 'Total staff' },
  { key: 'activeEmployees', label: 'Active' },
  { key: 'presentToday', label: 'Present today' },
  { key: 'absentToday', label: 'Absent today' },
  { key: 'lateToday', label: 'Late today' },
  { key: 'onLeaveToday', label: 'On leave today' },
  { key: 'openRequisitions', label: 'Open vacancies' },
  { key: 'pendingLeaves', label: 'Leaves to approve' },
  { key: 'pendingAdvances', label: 'Advances to approve' },
  { key: 'complianceRed', label: 'Compliance overdue' },
  { key: 'complianceAmber', label: 'Compliance due soon' },
];

export default function HrDashboardPage() {
  const [s, setS] = useState<Row | null>(null);
  const [err, setErr] = useState('');

  useEffect(() => {
    dashboardApi.summary().then(setS).catch((e) => setErr((e as Error).message));
  }, []);

  return (
    <>
      <h2>HR Dashboard — live</h2>
      {err && <div className="card"><div className="err">{err}</div></div>}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(170px, 1fr))', gap: 12 }}>
        {CARDS.map((c) => (
          <div key={c.key} className="card" style={{ margin: 0 }}>
            <div style={{ color: 'var(--mut)', fontSize: 13 }}>{c.label}</div>
            <div style={{ fontSize: 30, fontWeight: 700, marginTop: 4 }}>{s ? String(s[c.key] ?? 0) : '—'}</div>
          </div>
        ))}
      </div>
      {s && (() => {
        const bars: { label: string; val: number; color: string }[] = [
          { label: 'Present', val: Number(s.presentToday ?? 0), color: '#1a7f37' },
          { label: 'Late', val: Number(s.lateToday ?? 0), color: '#9a6700' },
          { label: 'On leave', val: Number(s.onLeaveToday ?? 0), color: '#0969da' },
          { label: 'Absent', val: Number(s.absentToday ?? 0), color: '#cf222e' },
        ];
        const max = Math.max(1, ...bars.map((b) => b.val));
        return (
          <div className="card" style={{ marginTop: 14 }}>
            <strong>Today&apos;s attendance</strong>
            <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
              {bars.map((b) => (
                <div key={b.label} style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <span style={{ width: 80, fontSize: 13, color: 'var(--mut)' }}>{b.label}</span>
                  <div style={{ flex: 1, background: '#eef2ee', borderRadius: 6, height: 22, overflow: 'hidden' }}>
                    <div style={{ width: `${(b.val / max) * 100}%`, background: b.color, height: '100%', borderRadius: 6, minWidth: b.val ? 24 : 0, transition: 'width .3s' }} />
                  </div>
                  <span style={{ width: 36, textAlign: 'right', fontWeight: 700 }}>{b.val}</span>
                </div>
              ))}
            </div>
          </div>
        );
      })()}

      <div className="card" style={{ marginTop: 14 }}>
        <p style={{ color: 'var(--mut)', margin: 0, fontSize: 13 }}>
          Counts are live across all branches. Attendance figures are for today; mark attendance to see them move.
        </p>
      </div>
    </>
  );
}

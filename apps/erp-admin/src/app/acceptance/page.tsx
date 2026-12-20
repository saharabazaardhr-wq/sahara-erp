'use client';

import { useEffect, useState } from 'react';

const TESTS = [
  'A complete digital employee file is created',
  'Recruitment → joining workflow runs end to end',
  'Attendance marking (web/manual) works; biometric/GPS integration pending',
  'Night shift & cross-date punch handled',
  'Late, half-day & missing-punch calculate correctly',
  'Shift & weekly-off roster can be built',
  'Leave balance updates automatically on approval',
  'Payroll & payslip generate correctly',
  'PF, ESI & statutory config work (CA-verified)',
  'Overtime needs separate approval (not auto from attendance)',
  'Maker-checker / approval steps enforced on key actions',
  'Contractor compliance recorded',
  'POSH data is confidential (committee-only role)',
  'Staff exit & Full-&-Final settlement built',
  'Statutory registers / returns tracked (export pending)',
  'Legal compliance calendar (Green/Amber/Red) works',
  'Sensitive admin actions appear in the audit trail',
  'Role-based access is enforced',
  'Company & branch data isolation works',
  'Backup & restore tested (VPS weekly backups on)',
  'Employee mobile login (customer/delivery apps build-ready)',
  'CEO/HR dashboard shows live data',
  'PDF reports (letters) generate; Excel/CSV exports pending',
  'Data retention & secure deletion policy set',
  'Security & penetration testing done before public launch',
];

const KEY = 'sahara_acceptance_v1';

export default function AcceptancePage() {
  const [done, setDone] = useState<Record<number, boolean>>({});

  useEffect(() => {
    try { setDone(JSON.parse(window.localStorage.getItem(KEY) || '{}')); } catch { /* ignore */ }
  }, []);

  function toggle(i: number) {
    setDone((prev) => {
      const next = { ...prev, [i]: !prev[i] };
      try { window.localStorage.setItem(KEY, JSON.stringify(next)); } catch { /* ignore */ }
      return next;
    });
  }

  const count = Object.values(done).filter(Boolean).length;

  return (
    <>
      <h2>Go-Live Acceptance Checklist</h2>
      <div className="card">
        <strong>{count} / {TESTS.length} passed</strong>
        <p style={{ color: 'var(--mut)', fontSize: 13, marginTop: 6 }}>
          Tick each test after verifying on the live system. Saved on this device.
        </p>
        <div style={{ display: 'grid', gap: 8, marginTop: 10 }}>
          {TESTS.map((t, i) => (
            <label key={i} style={{ display: 'flex', alignItems: 'flex-start', gap: 8 }}>
              <input type="checkbox" checked={!!done[i]} onChange={() => toggle(i)} style={{ width: 'auto', margin: '3px 0 0' }} />
              <span style={{ textDecoration: done[i] ? 'line-through' : 'none', color: done[i] ? 'var(--mut)' : 'inherit' }}>{i + 1}. {t}</span>
            </label>
          ))}
        </div>
      </div>
    </>
  );
}

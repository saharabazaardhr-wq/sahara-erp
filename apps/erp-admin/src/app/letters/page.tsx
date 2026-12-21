'use client';

import { useEffect, useState } from 'react';
import { EmployeePicker, getEmployeeMap } from '@/components/Pickers';
import type { Row } from '@/lib/api';

const COMPANY = 'Sahara Bazaar India Pvt. Ltd.';
const ADDRESS = 'Sonha Road, Near Sahara Fitness, Dharuhera, Rewari, Haryana';

type LetterType = 'OFFER' | 'APPOINTMENT' | 'CONFIRMATION' | 'RELIEVING' | 'EXPERIENCE';

function body(t: LetterType, f: Record<string, string>): string {
  const name = f.name || '______';
  const desig = f.designation || '______';
  const date = f.date || '______';
  switch (t) {
    case 'OFFER':
      return `Dear ${name},\n\nWe are pleased to offer you the position of ${desig} at ${COMPANY}. Your annual CTC will be ₹${f.ctc || '______'}. Your expected date of joining is ${f.joinDate || '______'}.\n\nWe look forward to welcoming you to the team.`;
    case 'APPOINTMENT':
      return `Dear ${name},\n\nFurther to your offer, we are pleased to confirm your appointment as ${desig} at ${COMPANY} with effect from ${f.joinDate || '______'}. Your employment is governed by the company's policies and applicable law.\n\nWelcome aboard.`;
    case 'CONFIRMATION':
      return `Dear ${name},\n\nWe are pleased to confirm your employment as ${desig} at ${COMPANY} with effect from ${f.effectiveDate || '______'}, on successful completion of your probation.`;
    case 'RELIEVING':
      return `Dear ${name},\n\nThis is to certify that you were employed with ${COMPANY} as ${desig}. You are relieved from your duties with effect from the close of business on ${f.lastDay || '______'}. We wish you success in your future endeavours.`;
    case 'EXPERIENCE':
      return `To Whom It May Concern,\n\nThis is to certify that ${name} was employed with ${COMPANY} as ${desig} from ${f.fromDate || '______'} to ${f.toDate || '______'}. During this period, their conduct and performance were found satisfactory.`;
  }
}

export default function LettersPage() {
  const [type, setType] = useState<LetterType>('OFFER');
  const [f, setF] = useState<Record<string, string>>({ date: new Date().toISOString().slice(0, 10) });
  const [empId, setEmpId] = useState('');
  const [empMap, setEmpMap] = useState<Map<string, Row>>(new Map());
  const set = (k: string, v: string) => setF((p) => ({ ...p, [k]: v }));

  useEffect(() => { getEmployeeMap().then(setEmpMap).catch(() => {}); }, []);

  function pickEmployee(id: string) {
    setEmpId(id);
    const e = empMap.get(id);
    if (e) setF((p) => ({
      ...p,
      name: String(e.fullName ?? p.name ?? ''),
      designation: String(e.designation ?? p.designation ?? ''),
    }));
  }

  return (
    <>
      <h2 className="no-print">Letter Generator</h2>
      <div className="card no-print">
        <div className="row">
          <select value={type} onChange={(e) => setType(e.target.value as LetterType)}>
            <option value="OFFER">Offer letter</option>
            <option value="APPOINTMENT">Appointment letter</option>
            <option value="CONFIRMATION">Confirmation letter</option>
            <option value="RELIEVING">Relieving letter</option>
            <option value="EXPERIENCE">Experience certificate</option>
          </select>
          <input placeholder="Date" type="date" value={f.date || ''} onChange={(e) => set('date', e.target.value)} />
        </div>
        <div style={{ marginBottom: 10 }}>
          <EmployeePicker value={empId} onChange={pickEmployee} placeholder="Pick employee (auto-fills name & designation)" />
        </div>
        <div className="row">
          <input placeholder="Employee name" value={f.name || ''} onChange={(e) => set('name', e.target.value)} />
          <input placeholder="Designation" value={f.designation || ''} onChange={(e) => set('designation', e.target.value)} />
        </div>
        <div className="row">
          {type === 'OFFER' && <input placeholder="Annual CTC (₹)" value={f.ctc || ''} onChange={(e) => set('ctc', e.target.value)} />}
          {(type === 'OFFER' || type === 'APPOINTMENT') && <input placeholder="Joining date" type="date" value={f.joinDate || ''} onChange={(e) => set('joinDate', e.target.value)} />}
          {type === 'CONFIRMATION' && <input placeholder="Effective date" type="date" value={f.effectiveDate || ''} onChange={(e) => set('effectiveDate', e.target.value)} />}
          {type === 'RELIEVING' && <input placeholder="Last working day" type="date" value={f.lastDay || ''} onChange={(e) => set('lastDay', e.target.value)} />}
          {type === 'EXPERIENCE' && <input placeholder="From date" type="date" value={f.fromDate || ''} onChange={(e) => set('fromDate', e.target.value)} />}
          {type === 'EXPERIENCE' && <input placeholder="To date" type="date" value={f.toDate || ''} onChange={(e) => set('toDate', e.target.value)} />}
        </div>
        <button onClick={() => window.print()}>🖨 Print / Save as PDF</button>
      </div>

      <div className="card" style={{ maxWidth: 720 }}>
        <div style={{ borderBottom: '2px solid var(--brand, #0B5E3B)', paddingBottom: 10, marginBottom: 18 }}>
          <div style={{ fontSize: 20, fontWeight: 700 }}>{COMPANY}</div>
          <div style={{ color: 'var(--mut)', fontSize: 13 }}>{ADDRESS}</div>
        </div>
        <div style={{ textAlign: 'right', marginBottom: 16 }}>Date: {f.date || '______'}</div>
        <div style={{ whiteSpace: 'pre-wrap', lineHeight: 1.7 }}>{body(type, f)}</div>
        <div style={{ marginTop: 40 }}>
          <div>For {COMPANY}</div>
          <div style={{ marginTop: 40 }}>Authorised Signatory</div>
        </div>
      </div>
    </>
  );
}

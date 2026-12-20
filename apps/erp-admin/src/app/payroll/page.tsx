'use client';

import { useCallback, useEffect, useState } from 'react';
import { EmployeePicker, getEmployeeMap, employeeLabel } from '@/components/Pickers';
import { payrollApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function PayrollPage() {
  const [tab, setTab] = useState<'structures' | 'runs'>('structures');
  const [structures, setStructures] = useState<Row[]>([]);
  const [runs, setRuns] = useState<Row[]>([]);
  const [stat, setStat] = useState<Row | null>(null);
  const [lines, setLines] = useState<Row[]>([]);
  const [empMap, setEmpMap] = useState<Map<string, Row>>(new Map());
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [sf, setSf] = useState({ employeeId: '', basic: '', hra: '', da: '', conveyance: '', specialAllowance: '', otherAllowance: '' });
  const [period, setPeriod] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try {
      if (tab === 'structures') {
        const [s, c] = await Promise.all([payrollApi.structures(), payrollApi.statutory().catch(() => null)]);
        setStructures(s); setStat(c);
      } else {
        setRuns((await payrollApi.runs()).content);
      }
    } catch (e) { setErr((e as Error).message); }
  }, [tab]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { getEmployeeMap().then(setEmpMap).catch(() => {}); }, []);

  async function saveStructure(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      const b: Record<string, unknown> = { employeeId: sf.employeeId };
      for (const k of ['basic', 'hra', 'da', 'conveyance', 'specialAllowance', 'otherAllowance'] as const) {
        b[k] = sf[k] ? Number(sf[k]) : 0;
      }
      await payrollApi.upsertStructure(b);
      setOk('Salary structure saved');
      setSf({ employeeId: '', basic: '', hra: '', da: '', conveyance: '', specialAllowance: '', otherAllowance: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function createRun(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try { await payrollApi.createRun({ periodCode: period }); setOk(`Run ${period} created`); setPeriod(''); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); } catch (e) { setErr((e as Error).message); }
  }

  async function showLines(id: string) {
    setErr('');
    try { setLines(await payrollApi.lines(id)); } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Payroll &amp; Salary</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10 }}>
          <button className={tab === 'structures' ? '' : 'sec'} onClick={() => setTab('structures')}>Salary structures</button>
          <button className={tab === 'runs' ? '' : 'sec'} onClick={() => setTab('runs')}>Payroll runs</button>
        </div>
      </div>

      {tab === 'structures' && (
        <>
          <div className="card">
            <form onSubmit={saveStructure}>
              <strong>Set salary structure</strong>
              <div className="row" style={{ marginTop: 10 }}>
                <EmployeePicker value={sf.employeeId} onChange={(id) => setSf({ ...sf, employeeId: id })} required />
                <input placeholder="Basic" type="number" value={sf.basic} onChange={(e) => setSf({ ...sf, basic: e.target.value })} />
              </div>
              <div className="row">
                <input placeholder="HRA" type="number" value={sf.hra} onChange={(e) => setSf({ ...sf, hra: e.target.value })} />
                <input placeholder="DA" type="number" value={sf.da} onChange={(e) => setSf({ ...sf, da: e.target.value })} />
              </div>
              <div className="row">
                <input placeholder="Conveyance" type="number" value={sf.conveyance} onChange={(e) => setSf({ ...sf, conveyance: e.target.value })} />
                <input placeholder="Special allowance" type="number" value={sf.specialAllowance} onChange={(e) => setSf({ ...sf, specialAllowance: e.target.value })} />
              </div>
              <input placeholder="Other allowance" type="number" value={sf.otherAllowance} onChange={(e) => setSf({ ...sf, otherAllowance: e.target.value })} />
              {err && <div className="err">{err}</div>}
              {ok && <div className="ok">{ok}</div>}
              <button type="submit">Save structure</button>
            </form>
          </div>

          {stat && (
            <div className="card">
              <strong>Statutory config</strong>
              <p style={{ color: 'var(--mut)', fontSize: 13, margin: '6px 0' }}>Verify these with a CA before relying on them.</p>
              <DataTable rows={[stat]} />
            </div>
          )}

          <div className="card">
            <strong>Employees' salary structures</strong>
            <div style={{ marginTop: 10 }}><DataTable rows={structures} empty="No structures set." /></div>
          </div>
        </>
      )}

      {tab === 'runs' && (
        <>
          <div className="card">
            <form onSubmit={createRun} style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
              <strong style={{ width: '100%' }}>New payroll run</strong>
              <input placeholder="Period (e.g. 2026-12)" value={period} onChange={(e) => setPeriod(e.target.value)} style={{ margin: 0, maxWidth: 220 }} required />
              <button type="submit">Create run</button>
            </form>
          </div>

          <div className="card">
            {err && <div className="err">{err}</div>}
            {ok && <div className="ok">{ok}</div>}
            <DataTable
              rows={runs}
              empty="No payroll runs."
              actions={(r) => {
                const id = r.id as string;
                return (
                  <>
                    <button className="sec" onClick={() => run(() => payrollApi.calculate(id), 'Calculated')}>Calculate</button>{' '}
                    <button className="sec" onClick={() => showLines(id)}>View lines</button>{' '}
                    <button className="sec" onClick={() => run(() => payrollApi.runStatus(id, 'APPROVED'), 'Approved')}>Approve</button>{' '}
                    <button className="sec" onClick={() => run(() => payrollApi.runStatus(id, 'PAID'), 'Marked paid')}>Paid</button>
                  </>
                );
              }}
            />
          </div>

          {lines.length > 0 && (
            <div className="card" style={{ overflowX: 'auto' }}>
              <strong>Salary sheet</strong>
              <table style={{ marginTop: 10 }}>
                <thead><tr>
                  <th>Employee</th><th>Present</th><th>Paid/Month</th><th>Basic</th><th>Allow.</th>
                  <th>Gross</th><th>PF</th><th>ESI</th><th>PT</th><th>Adv.</th><th>Deduct.</th><th>Net Pay</th>
                </tr></thead>
                <tbody>
                  {lines.map((l) => (
                    <tr key={String(l.id)}>
                      <td style={{ fontWeight: 600 }}>{employeeLabel(empMap.get(String(l.employeeId)))}</td>
                      <td>{String(l.presentDays ?? '—')}</td>
                      <td>{String(l.paidDays ?? '—')}/{String(l.monthDays ?? '—')}</td>
                      <td>{String(l.basic ?? '')}</td>
                      <td>{String(l.allowances ?? '')}</td>
                      <td>{String(l.grossEarnings ?? '')}</td>
                      <td>{String(l.pf ?? '')}</td>
                      <td>{String(l.esi ?? '')}</td>
                      <td>{String(l.professionalTax ?? '')}</td>
                      <td>{String(l.advanceRecovery ?? '')}</td>
                      <td>{String(l.deductions ?? '')}</td>
                      <td style={{ fontWeight: 700 }}>{String(l.netPay ?? '')}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  );
}

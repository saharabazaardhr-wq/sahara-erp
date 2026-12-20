'use client';

import { useCallback, useEffect, useState } from 'react';
import { hrApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

type Form = Record<string, string>;
const EMPTY: Form = {
  empCode: '', fullName: '', fatherHusbandName: '', dateOfBirth: '', gender: '', phone: '', email: '',
  currentAddress: '', permanentAddress: '',
  designation: '', employmentType: '', dateOfJoining: '', probationMonths: '', gradeBand: '', noticePeriodDays: '', weeklyOff: '',
  bankAccountNo: '', bankIfsc: '', bankName: '', pan: '', uan: '', esicIpNo: '', nomineeName: '', nomineeRelation: '',
};

export default function HrPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [q, setQ] = useState('');
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState<Form>(EMPTY);
  const [pf, setPf] = useState(false);
  const [esi, setEsi] = useState(false);

  // detail panel
  const [detail, setDetail] = useState<Row | null>(null);
  const [docs, setDocs] = useState<Row[]>([]);
  const [docForm, setDocForm] = useState({ docType: '', docNumber: '', expiryDate: '', fileUrl: '' });

  const set = (k: string, v: string) => setForm((f) => ({ ...f, [k]: v }));

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await hrApi.employees(q)).content); }
    catch (e) { setErr((e as Error).message); }
  }, [q]);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      const body: Record<string, unknown> = { pfApplicable: pf, esiApplicable: esi };
      for (const [k, v] of Object.entries(form)) {
        if (v === '') continue;
        if (k === 'probationMonths' || k === 'noticePeriodDays') body[k] = Number(v);
        else body[k] = v;
      }
      await hrApi.createEmployee(body);
      setOk(`Added ${form.fullName} (${form.empCode})`);
      setForm(EMPTY); setPf(false); setEsi(false);
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function view(id: string) {
    setErr('');
    try {
      const [d, dl] = await Promise.all([hrApi.getEmployee(id), hrApi.documents(id)]);
      setDetail(d); setDocs(dl);
    } catch (e) { setErr((e as Error).message); }
  }

  async function attendance(id: string, kind: 'in' | 'out') {
    setErr(''); setOk('');
    try {
      const body = { employeeId: id, source: 'ADMIN' };
      if (kind === 'in') await hrApi.checkIn(body); else await hrApi.checkOut(body);
      setOk(`Checked ${kind} ${id.slice(0, 8)}…`);
    } catch (e) { setErr((e as Error).message); }
  }

  async function addDoc(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    if (!detail) return;
    try {
      await hrApi.addDocument(detail.id as string, {
        docType: docForm.docType,
        docNumber: docForm.docNumber || null,
        fileUrl: docForm.fileUrl || null,
        expiryDate: docForm.expiryDate || null,
      });
      setDocForm({ docType: '', docNumber: '', expiryDate: '', fileUrl: '' });
      setDocs(await hrApi.documents(detail.id as string));
      setOk('Document added');
    } catch (e) { setErr((e as Error).message); }
  }

  async function verify(docId: string) {
    if (!detail) return;
    try { await hrApi.verifyDocument(docId); setDocs(await hrApi.documents(detail.id as string)); }
    catch (e) { setErr((e as Error).message); }
  }

  async function verifyKyc(status: string) {
    if (!detail) return;
    setErr(''); setOk('');
    try {
      const updated = await hrApi.verifyKyc(detail.id as string, status);
      setDetail(updated);
      setOk(`KYC ${status}`);
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>HR & Attendance — Employee Master</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New employee — digital file</strong>

          <div className="grp" style={{ marginTop: 12 }}>Personal</div>
          <div className="row">
            <input placeholder="Employee code *" value={form.empCode} onChange={(e) => set('empCode', e.target.value)} required />
            <input placeholder="Full name *" value={form.fullName} onChange={(e) => set('fullName', e.target.value)} required />
          </div>
          <div className="row">
            <input placeholder="Father / Husband name" value={form.fatherHusbandName} onChange={(e) => set('fatherHusbandName', e.target.value)} />
            <input placeholder="Date of birth" type="date" value={form.dateOfBirth} onChange={(e) => set('dateOfBirth', e.target.value)} />
          </div>
          <div className="row">
            <input placeholder="Gender" value={form.gender} onChange={(e) => set('gender', e.target.value)} />
            <input placeholder="Phone" value={form.phone} onChange={(e) => set('phone', e.target.value)} />
          </div>
          <div className="row">
            <input placeholder="Email" value={form.email} onChange={(e) => set('email', e.target.value)} />
            <input placeholder="Current address" value={form.currentAddress} onChange={(e) => set('currentAddress', e.target.value)} />
          </div>

          <div className="grp" style={{ marginTop: 12 }}>Employment</div>
          <div className="row">
            <input placeholder="Designation" value={form.designation} onChange={(e) => set('designation', e.target.value)} />
            <input placeholder="Employment type (FULL_TIME/CONTRACT)" value={form.employmentType} onChange={(e) => set('employmentType', e.target.value)} />
          </div>
          <div className="row">
            <input placeholder="Date of joining" type="date" value={form.dateOfJoining} onChange={(e) => set('dateOfJoining', e.target.value)} />
            <input placeholder="Grade / band" value={form.gradeBand} onChange={(e) => set('gradeBand', e.target.value)} />
          </div>
          <div className="row">
            <input placeholder="Probation months" type="number" value={form.probationMonths} onChange={(e) => set('probationMonths', e.target.value)} />
            <input placeholder="Weekly off (e.g. SUN)" value={form.weeklyOff} onChange={(e) => set('weeklyOff', e.target.value)} />
          </div>

          <div className="grp" style={{ marginTop: 12 }}>Bank &amp; Statutory</div>
          <div className="row">
            <input placeholder="Bank account no" value={form.bankAccountNo} onChange={(e) => set('bankAccountNo', e.target.value)} />
            <input placeholder="IFSC" value={form.bankIfsc} onChange={(e) => set('bankIfsc', e.target.value)} />
          </div>
          <div className="row">
            <input placeholder="PAN" value={form.pan} onChange={(e) => set('pan', e.target.value)} />
            <input placeholder="UAN (PF)" value={form.uan} onChange={(e) => set('uan', e.target.value)} />
          </div>
          <div className="row">
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <input type="checkbox" checked={pf} onChange={(e) => setPf(e.target.checked)} style={{ width: 'auto', margin: 0 }} /> PF applicable
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <input type="checkbox" checked={esi} onChange={(e) => setEsi(e.target.checked)} style={{ width: 'auto', margin: 0 }} /> ESI applicable
            </label>
          </div>

          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Add employee</button>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <input placeholder="Search name or code" value={q} onChange={(e) => setQ(e.target.value)} style={{ margin: 0 }} />
          <button onClick={load}>Search</button>
        </div>
        <DataTable
          rows={rows}
          empty="No employees yet."
          actions={(r) => (
            <>
              <button className="sec" onClick={() => view(r.id as string)}>View file</button>{' '}
              <button className="sec" onClick={() => attendance(r.id as string, 'in')}>In</button>{' '}
              <button className="sec" onClick={() => attendance(r.id as string, 'out')}>Out</button>
            </>
          )}
        />
      </div>

      {detail && (
        <>
          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center' }}>
              <strong>Digital file — {String(detail.fullName ?? '')}</strong>
              <button className="sec" style={{ marginLeft: 'auto' }} onClick={() => { setDetail(null); setDocs([]); }}>Close</button>
            </div>
            <div style={{ marginTop: 12, display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: '10px 18px' }}>
              {Object.entries(detail)
                .filter(([k, v]) => k !== 'id' && v !== null && v !== undefined && v !== '')
                .map(([k, v]) => (
                  <div key={k} style={{ display: 'flex', flexDirection: 'column', minWidth: 0 }}>
                    <span style={{ color: 'var(--mut)', fontSize: 11, textTransform: 'uppercase', letterSpacing: '.03em' }}>
                      {k.replace(/([A-Z])/g, ' $1').replace(/^./, (c) => c.toUpperCase()).trim()}
                    </span>
                    <span style={{ fontSize: 14, wordBreak: 'break-word' }}>{String(v)}</span>
                  </div>
                ))}
            </div>
            <div style={{ marginTop: 12, display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
              <span style={{ color: 'var(--mut)' }}>Employee KYC:</span>
              <span className="chip">{String(detail.idVerificationStatus ?? 'PENDING')}</span>
              <button className="sec" onClick={() => verifyKyc('VERIFIED')}>Approve KYC</button>
              <button className="sec" onClick={() => verifyKyc('REJECTED')}>Reject</button>
            </div>
          </div>

          <div className="card">
            <form onSubmit={addDoc}>
              <strong>Add document</strong>
              <div className="row" style={{ marginTop: 10 }}>
                <input placeholder="Doc type * (AADHAAR/PAN/…)" value={docForm.docType} onChange={(e) => setDocForm({ ...docForm, docType: e.target.value })} required />
                <input placeholder="Doc number" value={docForm.docNumber} onChange={(e) => setDocForm({ ...docForm, docNumber: e.target.value })} />
              </div>
              <div className="row">
                <input placeholder="Expiry date" type="date" value={docForm.expiryDate} onChange={(e) => setDocForm({ ...docForm, expiryDate: e.target.value })} />
                <input placeholder="File URL" value={docForm.fileUrl} onChange={(e) => setDocForm({ ...docForm, fileUrl: e.target.value })} />
              </div>
              <button type="submit">Add document</button>
            </form>
            <div style={{ marginTop: 14 }}>
              <DataTable
                rows={docs}
                empty="No documents uploaded."
                actions={(r) => <button className="sec" onClick={() => verify(r.id as string)}>Verify</button>}
              />
            </div>
          </div>
        </>
      )}
    </>
  );
}

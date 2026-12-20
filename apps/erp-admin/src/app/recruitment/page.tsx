'use client';

import { useCallback, useEffect, useState } from 'react';
import { CandidatePicker } from '@/components/Pickers';
import { recruitmentApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

type Tab = 'requisitions' | 'candidates' | 'offers';

export default function RecruitmentPage() {
  const [tab, setTab] = useState<Tab>('requisitions');
  const [rows, setRows] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');

  const [reqForm, setReqForm] = useState({ designation: '', department: '', headcount: '', justification: '' });
  const [candForm, setCandForm] = useState({ fullName: '', phone: '', appliedDesignation: '', source: '' });
  const [offerForm, setOfferForm] = useState({ candidateId: '', designation: '', offeredCtc: '', joinDate: '' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const data = tab === 'requisitions' ? await recruitmentApi.requisitions()
        : tab === 'candidates' ? await recruitmentApi.candidates()
          : await recruitmentApi.offers();
      setRows(data.content);
    } catch (e) { setErr((e as Error).message); }
  }, [tab]);

  useEffect(() => { load(); }, [load]);

  async function run(fn: () => Promise<unknown>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Recruitment</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10 }}>
          <button className={tab === 'requisitions' ? '' : 'sec'} onClick={() => setTab('requisitions')}>Requisitions</button>
          <button className={tab === 'candidates' ? '' : 'sec'} onClick={() => setTab('candidates')}>Candidates</button>
          <button className={tab === 'offers' ? '' : 'sec'} onClick={() => setTab('offers')}>Offers</button>
        </div>
      </div>

      {tab === 'requisitions' && (
        <div className="card">
          <form onSubmit={(e) => { e.preventDefault(); run(() => recruitmentApi.createRequisition({
            designation: reqForm.designation, department: reqForm.department || null,
            headcount: reqForm.headcount ? Number(reqForm.headcount) : 1, justification: reqForm.justification || null,
          }), 'Requisition raised').then(() => setReqForm({ designation: '', department: '', headcount: '', justification: '' })); }}>
            <strong>New manpower requisition</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Designation *" value={reqForm.designation} onChange={(e) => setReqForm({ ...reqForm, designation: e.target.value })} required />
              <input placeholder="Department" value={reqForm.department} onChange={(e) => setReqForm({ ...reqForm, department: e.target.value })} />
            </div>
            <div className="row">
              <input placeholder="Headcount" type="number" value={reqForm.headcount} onChange={(e) => setReqForm({ ...reqForm, headcount: e.target.value })} />
              <input placeholder="Justification" value={reqForm.justification} onChange={(e) => setReqForm({ ...reqForm, justification: e.target.value })} />
            </div>
            <button type="submit">Raise requisition</button>
          </form>
        </div>
      )}

      {tab === 'candidates' && (
        <div className="card">
          <form onSubmit={(e) => { e.preventDefault(); run(() => recruitmentApi.createCandidate({
            fullName: candForm.fullName, phone: candForm.phone || null,
            appliedDesignation: candForm.appliedDesignation || null, source: candForm.source || null,
          }), 'Candidate added').then(() => setCandForm({ fullName: '', phone: '', appliedDesignation: '', source: '' })); }}>
            <strong>New candidate</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <input placeholder="Full name *" value={candForm.fullName} onChange={(e) => setCandForm({ ...candForm, fullName: e.target.value })} required />
              <input placeholder="Phone" value={candForm.phone} onChange={(e) => setCandForm({ ...candForm, phone: e.target.value })} />
            </div>
            <div className="row">
              <input placeholder="Applied for (designation)" value={candForm.appliedDesignation} onChange={(e) => setCandForm({ ...candForm, appliedDesignation: e.target.value })} />
              <input placeholder="Source (WHATSAPP/REFERRAL/WALK_IN)" value={candForm.source} onChange={(e) => setCandForm({ ...candForm, source: e.target.value })} />
            </div>
            <button type="submit">Add candidate</button>
          </form>
        </div>
      )}

      {tab === 'offers' && (
        <div className="card">
          <form onSubmit={(e) => { e.preventDefault(); run(() => recruitmentApi.createOffer({
            candidateId: offerForm.candidateId, designation: offerForm.designation || null,
            offeredCtc: offerForm.offeredCtc ? Number(offerForm.offeredCtc) : null, joinDate: offerForm.joinDate || null,
          }), 'Offer created').then(() => setOfferForm({ candidateId: '', designation: '', offeredCtc: '', joinDate: '' })); }}>
            <strong>New offer</strong>
            <div className="row" style={{ marginTop: 10 }}>
              <CandidatePicker value={offerForm.candidateId} onChange={(id) => setOfferForm({ ...offerForm, candidateId: id })} required />
              <input placeholder="Designation" value={offerForm.designation} onChange={(e) => setOfferForm({ ...offerForm, designation: e.target.value })} />
            </div>
            <div className="row">
              <input placeholder="Offered CTC (₹/yr)" type="number" value={offerForm.offeredCtc} onChange={(e) => setOfferForm({ ...offerForm, offeredCtc: e.target.value })} />
              <input placeholder="Join date" type="date" value={offerForm.joinDate} onChange={(e) => setOfferForm({ ...offerForm, joinDate: e.target.value })} />
            </div>
            <button type="submit">Create offer</button>
          </form>
        </div>
      )}

      <div className="card">
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}
        <DataTable
          rows={rows}
          empty="No records yet."
          actions={(r) => {
            const id = r.id as string;
            if (tab === 'requisitions') return <button className="sec" onClick={() => run(() => recruitmentApi.approveRequisition(id), 'Approved')}>Approve</button>;
            if (tab === 'candidates') return (
              <>
                <button className="sec" onClick={() => run(() => recruitmentApi.candidateStatus(id, { status: 'SHORTLISTED' }), 'Shortlisted')}>Shortlist</button>{' '}
                <button className="sec" onClick={() => run(() => recruitmentApi.candidateStatus(id, { status: 'SELECTED' }), 'Selected')}>Select</button>{' '}
                <button className="sec" onClick={() => run(() => recruitmentApi.candidateStatus(id, { status: 'REJECTED' }), 'Rejected')}>Reject</button>
              </>
            );
            return (
              <>
                <button className="sec" onClick={() => run(() => recruitmentApi.offerStatus(id, 'SENT'), 'Sent')}>Send</button>{' '}
                <button className="sec" onClick={() => run(() => recruitmentApi.offerStatus(id, 'ACCEPTED'), 'Accepted')}>Accepted</button>
              </>
            );
          }}
        />
      </div>
    </>
  );
}

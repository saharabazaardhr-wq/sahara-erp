'use client';

import { useCallback, useEffect, useState } from 'react';
import { goodsReceiptsApi, GoodsReceipt } from '@/lib/api';

export default function ReceivingPage() {
  const [rows, setRows] = useState<GoodsReceipt[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [f, setF] = useState({ poId: '', supplierId: '', receiveStoreId: '', productId: '', uomId: '', acceptedQty: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await goodsReceiptsApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      const grn = await goodsReceiptsApi.create({
        poId: f.poId || null,
        supplierId: f.supplierId,
        receiveStoreId: f.receiveStoreId || null,
        lines: [{ productId: f.productId, uomId: f.uomId, receivedQty: Number(f.acceptedQty), acceptedQty: Number(f.acceptedQty) }],
      });
      setOk(`Created ${grn.documentNo}`);
      setF({ poId: '', supplierId: '', receiveStoreId: '', productId: '', uomId: '', acceptedQty: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function postGrn(id: string) {
    setErr('');
    try { await goodsReceiptsApi.post(id); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Receiving — Goods Receipts</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Quick GRN (single line)</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="PO id (optional)" value={f.poId} onChange={(e) => setF({ ...f, poId: e.target.value })} />
            <input placeholder="Supplier id" value={f.supplierId} onChange={(e) => setF({ ...f, supplierId: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Receive store id" value={f.receiveStoreId} onChange={(e) => setF({ ...f, receiveStoreId: e.target.value })} />
            <input placeholder="Product id" value={f.productId} onChange={(e) => setF({ ...f, productId: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="UOM id" value={f.uomId} onChange={(e) => setF({ ...f, uomId: e.target.value })} required />
            <input placeholder="Accepted qty" type="number" value={f.acceptedQty} onChange={(e) => setF({ ...f, acceptedQty: e.target.value })} required />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create GRN</button>
        </form>
      </div>
      <div className="card">
        <table>
          <thead><tr><th>GRN No</th><th>Supplier</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {rows.map((g) => (
              <tr key={g.id}>
                <td>{g.documentNo}</td>
                <td style={{ fontSize: 12 }}>{g.supplierId}</td>
                <td><span className="chip">{g.status}</span></td>
                <td>{g.status !== 'POSTED' && <button onClick={() => postGrn(g.id)}>Post to stock</button>}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={4} style={{ color: 'var(--mut)' }}>No goods receipts.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

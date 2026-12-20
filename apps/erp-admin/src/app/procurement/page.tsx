'use client';

import { useCallback, useEffect, useState } from 'react';
import { purchaseOrdersApi, PurchaseOrder } from '@/lib/api';

export default function ProcurementPage() {
  const [rows, setRows] = useState<PurchaseOrder[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [f, setF] = useState({ supplierId: '', deliveryStoreId: '', productId: '', uomId: '', quantity: '', unitRate: '' });

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await purchaseOrdersApi.list()).content); }
    catch (e) { setErr((e as Error).message); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setOk('');
    try {
      const po = await purchaseOrdersApi.create({
        supplierId: f.supplierId,
        deliveryStoreId: f.deliveryStoreId || null,
        lines: [{ productId: f.productId, uomId: f.uomId, quantity: Number(f.quantity), unitRate: Number(f.unitRate) }],
      });
      setOk(`Created ${po.documentNo}`);
      setF({ supplierId: '', deliveryStoreId: '', productId: '', uomId: '', quantity: '', unitRate: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  async function approve(id: string) {
    setErr('');
    try { await purchaseOrdersApi.approve(id); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Procurement — Purchase Orders</h2>
      <div className="card">
        <form onSubmit={create}>
          <strong>Quick PO (single line)</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="Supplier id" value={f.supplierId} onChange={(e) => setF({ ...f, supplierId: e.target.value })} required />
            <input placeholder="Delivery store id" value={f.deliveryStoreId} onChange={(e) => setF({ ...f, deliveryStoreId: e.target.value })} />
          </div>
          <div className="row">
            <input placeholder="Product id" value={f.productId} onChange={(e) => setF({ ...f, productId: e.target.value })} required />
            <input placeholder="UOM id" value={f.uomId} onChange={(e) => setF({ ...f, uomId: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Quantity" type="number" value={f.quantity} onChange={(e) => setF({ ...f, quantity: e.target.value })} required />
            <input placeholder="Unit rate" type="number" value={f.unitRate} onChange={(e) => setF({ ...f, unitRate: e.target.value })} required />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create PO</button>
        </form>
      </div>
      <div className="card">
        <table>
          <thead><tr><th>PO No</th><th>Supplier</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {rows.map((p) => (
              <tr key={p.id}>
                <td>{p.documentNo}</td>
                <td style={{ fontSize: 12 }}>{p.supplierId}</td>
                <td><span className="chip">{p.status}</span></td>
                <td>{['DRAFT', 'SUBMITTED'].includes(p.status) && <button onClick={() => approve(p.id)}>Approve</button>}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={4} style={{ color: 'var(--mut)' }}>No purchase orders.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

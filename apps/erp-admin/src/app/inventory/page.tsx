'use client';

import { useState } from 'react';
import { inventoryApi, Availability } from '@/lib/api';

export default function InventoryPage() {
  const [productId, setProductId] = useState('');
  const [storeId, setStoreId] = useState('');
  const [data, setData] = useState<Availability | null>(null);
  const [err, setErr] = useState('');

  async function lookup(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setData(null);
    try {
      setData(await inventoryApi.availability(productId, storeId || undefined));
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Inventory — Availability</h2>
      <div className="card">
        <form onSubmit={lookup}>
          <div className="row">
            <input placeholder="Product id (uuid)" value={productId} onChange={(e) => setProductId(e.target.value)} required />
            <input placeholder="Store id (uuid, optional)" value={storeId} onChange={(e) => setStoreId(e.target.value)} />
          </div>
          {err && <div className="err">{err}</div>}
          <button type="submit">Check availability</button>
        </form>
      </div>

      {data && (
        <div className="card">
          <table>
            <thead><tr><th>On hand</th><th>Reserved</th><th>Available to sell</th></tr></thead>
            <tbody>
              <tr>
                <td>{data.onHand}</td>
                <td>{data.reserved}</td>
                <td><strong>{data.availableToSell}</strong></td>
              </tr>
            </tbody>
          </table>
          <p style={{ color: 'var(--mut)', fontSize: 13 }}>
            Computed from the immutable stock-movement ledger (available-to-sell view).
          </p>
        </div>
      )}
    </>
  );
}

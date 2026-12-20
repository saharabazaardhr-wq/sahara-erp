'use client';

import { useCallback, useEffect, useState } from 'react';
import { catalogueApi, Product } from '@/lib/api';
import { addToCart } from '@/lib/cart';

export default function CataloguePage() {
  const [rows, setRows] = useState<Product[]>([]);
  const [q, setQ] = useState('');
  const [err, setErr] = useState('');
  const [added, setAdded] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try { setRows((await catalogueApi.list(q)).content); }
    catch (e) { setErr((e as Error).message); }
  }, [q]);
  useEffect(() => { load(); }, [load]);

  function add(p: Product) {
    addToCart({ productId: p.id, uomId: p.baseUomId, sku: p.sku, name: p.name, price: p.sellingPrice ?? 0, qty: 1 });
    setAdded(p.sku);
    setTimeout(() => setAdded(''), 1500);
  }

  return (
    <>
      <div style={{ display: 'flex', gap: 10, margin: '8px 0 20px' }}>
        <input placeholder="Search products" value={q} onChange={(e) => setQ(e.target.value)} style={{ flex: 1 }} />
        <button onClick={load}>Search</button>
      </div>
      {err && <div className="err">{err}</div>}
      {added && <div className="muted">Added {added} to cart.</div>}
      <div className="grid">
        {rows.map((p) => (
          <div key={p.id} className="card">
            <strong>{p.name}</strong>
            <div className="muted">{p.sku}</div>
            <div className="price" style={{ margin: '8px 0' }}>
              {p.sellingPrice != null ? `₹${p.sellingPrice}` : 'Price on request'}
            </div>
            <button onClick={() => add(p)} disabled={p.status !== 'ACTIVE'}>Add to cart</button>
          </div>
        ))}
        {rows.length === 0 && <p className="muted">No products.</p>}
      </div>
    </>
  );
}

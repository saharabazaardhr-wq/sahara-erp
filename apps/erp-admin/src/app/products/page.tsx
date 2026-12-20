'use client';

import { useCallback, useEffect, useState } from 'react';
import { productsApi, Product } from '@/lib/api';

export default function ProductsPage() {
  const [rows, setRows] = useState<Product[]>([]);
  const [q, setQ] = useState('');
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');
  const [form, setForm] = useState({ sku: '', name: '', sellingPrice: '', baseUomId: '' });

  const load = useCallback(async () => {
    setErr('');
    try {
      const page = await productsApi.list(q);
      setRows(page.content);
    } catch (e) { setErr((e as Error).message); }
  }, [q]);

  useEffect(() => { load(); }, [load]);

  async function create(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setOk('');
    try {
      await productsApi.create({
        sku: form.sku,
        name: form.name,
        baseUomId: form.baseUomId,
        sellingPrice: form.sellingPrice ? Number(form.sellingPrice) : null,
      });
      setOk(`Created ${form.sku}`);
      setForm({ sku: '', name: '', sellingPrice: '', baseUomId: '' });
      load();
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Catalogue — Products</h2>

      <div className="card">
        <form onSubmit={create}>
          <strong>New product</strong>
          <div className="row" style={{ marginTop: 10 }}>
            <input placeholder="SKU" value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} required />
            <input placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          </div>
          <div className="row">
            <input placeholder="Base UOM id (uuid)" value={form.baseUomId} onChange={(e) => setForm({ ...form, baseUomId: e.target.value })} required />
            <input placeholder="Selling price" type="number" value={form.sellingPrice} onChange={(e) => setForm({ ...form, sellingPrice: e.target.value })} />
          </div>
          {err && <div className="err">{err}</div>}
          {ok && <div className="ok">{ok}</div>}
          <button type="submit">Create product</button>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <input placeholder="Search SKU or name" value={q} onChange={(e) => setQ(e.target.value)} style={{ margin: 0 }} />
          <button onClick={load}>Search</button>
        </div>
        <table>
          <thead><tr><th>SKU</th><th>Name</th><th>Selling</th><th>Status</th></tr></thead>
          <tbody>
            {rows.map((p) => (
              <tr key={p.id}>
                <td>{p.sku}</td>
                <td>{p.name}</td>
                <td>{p.sellingPrice ?? '—'}</td>
                <td><span className="chip">{p.status}</span></td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={4} style={{ color: 'var(--mut)' }}>No products.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}

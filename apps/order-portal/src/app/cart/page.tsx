'use client';

import { useEffect, useState } from 'react';
import { CartItem, cartTotal, getCart, saveCart } from '@/lib/cart';
import { ordersApi } from '@/lib/api';
import { getToken, setToken } from '@/lib/token';

export default function CartPage() {
  const [items, setItems] = useState<CartItem[]>([]);
  const [storeId, setStoreId] = useState('');
  const [tok, setTok] = useState('');
  const [placed, setPlaced] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => { setItems(getCart()); setTok(getToken() ?? ''); }, []);

  function setQty(productId: string, qty: number) {
    const next = items.map((i) => (i.productId === productId ? { ...i, qty: Math.max(0, qty) } : i)).filter((i) => i.qty > 0);
    setItems(next); saveCart(next);
  }

  async function checkout() {
    setErr(''); setPlaced('');
    if (tok) setToken(tok);
    try {
      const order = await ordersApi.create({
        channel: 'ONLINE',
        storeId,
        deliveryType: 'DELIVERY',
        lines: items.map((i) => ({ productId: i.productId, uomId: i.uomId, qty: i.qty, unitPrice: i.price })),
      });
      setPlaced(`Order ${order.documentNo} placed — status ${order.status}`);
      setItems([]); saveCart([]);
    } catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Your Cart</h2>
      {items.length === 0 ? (
        <p className="muted">{placed || 'Cart is empty.'}</p>
      ) : (
        <div className="card">
          <table>
            <thead><tr><th>Item</th><th>Price</th><th>Qty</th><th>Subtotal</th></tr></thead>
            <tbody>
              {items.map((i) => (
                <tr key={i.productId}>
                  <td>{i.name}<div className="muted">{i.sku}</div></td>
                  <td>₹{i.price}</td>
                  <td style={{ width: 90 }}>
                    <input type="number" value={i.qty} min={0} onChange={(e) => setQty(i.productId, Number(e.target.value))} style={{ width: 70 }} />
                  </td>
                  <td>₹{(i.price * i.qty).toFixed(2)}</td>
                </tr>
              ))}
            </tbody>
          </table>

          <div style={{ display: 'grid', gap: 8, marginTop: 16, maxWidth: 420 }}>
            <input placeholder="Fulfilling store id (uuid)" value={storeId} onChange={(e) => setStoreId(e.target.value)} />
            <input placeholder="Bearer token (dev)" value={tok} onChange={(e) => setTok(e.target.value)} />
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16 }}>
            <strong>Total: ₹{cartTotal(items).toFixed(2)}</strong>
            <button onClick={checkout} disabled={!storeId}>Place order</button>
          </div>
          {err && <div className="err" style={{ marginTop: 10 }}>{err}</div>}
        </div>
      )}
      {placed && items.length === 0 && <div className="card">{placed}. Stock is reserved against this order.</div>}
    </>
  );
}

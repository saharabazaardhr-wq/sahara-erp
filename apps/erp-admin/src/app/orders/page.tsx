'use client';

import { useCallback, useEffect, useState } from 'react';
import { ordersApi, deliveriesApi, Row } from '@/lib/api';
import DataTable from '@/components/DataTable';

export default function OrdersPage() {
  const [tab, setTab] = useState<'orders' | 'deliveries'>('orders');
  const [orders, setOrders] = useState<Row[]>([]);
  const [deliveries, setDeliveries] = useState<Row[]>([]);
  const [err, setErr] = useState('');
  const [ok, setOk] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try {
      if (tab === 'orders') setOrders((await ordersApi.list()).content);
      else setDeliveries((await deliveriesApi.list()).content);
    } catch (e) { setErr((e as Error).message); }
  }, [tab]);

  useEffect(() => { load(); }, [load]);

  async function act(id: string, fn: () => Promise<Row>, msg: string) {
    setErr(''); setOk('');
    try { await fn(); setOk(msg); load(); }
    catch (e) { setErr((e as Error).message); }
  }

  return (
    <>
      <h2>Orders & Delivery</h2>

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <button className={tab === 'orders' ? '' : 'sec'} onClick={() => setTab('orders')}>Orders</button>
          <button className={tab === 'deliveries' ? '' : 'sec'} onClick={() => setTab('deliveries')}>Deliveries</button>
          <button className="sec" onClick={load} style={{ marginLeft: 'auto' }}>Refresh</button>
        </div>
        {err && <div className="err">{err}</div>}
        {ok && <div className="ok">{ok}</div>}

        {tab === 'orders' ? (
          <DataTable
            rows={orders}
            empty="No orders yet."
            actions={(r) => {
              const id = r.id as string;
              return (
                <>
                  <button className="sec" onClick={() => act(id, () => ordersApi.pick(id), 'Picked')}>Pick</button>{' '}
                  <button className="sec" onClick={() => act(id, () => ordersApi.pack(id), 'Packed')}>Pack</button>{' '}
                  <button className="sec" onClick={() => act(id, () => ordersApi.dispatch(id), 'Dispatched')}>Dispatch</button>{' '}
                  <button className="sec" onClick={() => act(id, () => ordersApi.cancel(id), 'Cancelled')}>Cancel</button>
                </>
              );
            }}
          />
        ) : (
          <DataTable
            rows={deliveries}
            empty="No deliveries yet."
            actions={(r) => {
              const id = r.id as string;
              return (
                <>
                  <button className="sec" onClick={() => act(id, () => deliveriesApi.updateStatus(id, { status: 'OUT_FOR_DELIVERY' }), 'Out for delivery')}>Out</button>{' '}
                  <button className="sec" onClick={() => act(id, () => deliveriesApi.updateStatus(id, { status: 'DELIVERED' }), 'Delivered')}>Delivered</button>
                </>
              );
            }}
          />
        )}
      </div>
    </>
  );
}

'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { productsApi, suppliersApi, purchaseOrdersApi, promotionsApi, journalsApi, Journal } from '@/lib/api';

type KPI = { label: string; value: string; icon: string; tint: string };

export default function Home() {
  const [kpis, setKpis] = useState<KPI[]>([
    { label: 'Products', value: '—', icon: '🏷', tint: '#e7f4ec' },
    { label: 'Suppliers', value: '—', icon: '🤝', tint: '#eaf1fb' },
    { label: 'Open POs', value: '—', icon: '🚚', tint: '#fdf1dc' },
    { label: 'Live promotions', value: '—', icon: '🎟', tint: '#f3ecfb' },
  ]);
  const [journals, setJournals] = useState<Journal[]>([]);
  const [offline, setOffline] = useState(false);

  useEffect(() => {
    (async () => {
      const r = await Promise.allSettled([
        productsApi.list('', 0, 1),
        suppliersApi.list('', 0, 1),
        purchaseOrdersApi.list(0, 1),
        promotionsApi.list(0, 1),
        journalsApi.list(0, 6),
      ]);
      const total = (i: number) =>
        r[i].status === 'fulfilled' ? String((r[i] as PromiseFulfilledResult<{ totalElements: number }>).value.totalElements) : '—';
      setKpis([
        { label: 'Products', value: total(0), icon: '🏷', tint: '#e7f4ec' },
        { label: 'Suppliers', value: total(1), icon: '🤝', tint: '#eaf1fb' },
        { label: 'Open POs', value: total(2), icon: '🚚', tint: '#fdf1dc' },
        { label: 'Live promotions', value: total(3), icon: '🎟', tint: '#f3ecfb' },
      ]);
      if (r[4].status === 'fulfilled') setJournals((r[4] as PromiseFulfilledResult<{ content: Journal[] }>).value.content);
      if (r.every((x) => x.status === 'rejected')) setOffline(true);
    })();
  }, []);

  const today = new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

  return (
    <>
      <div className="pagehead">
        <div><h2>Dashboard</h2><p>{today} · Live across 2 branches</p></div>
        <Link href="/products"><button>+ Add Product</button></Link>
      </div>

      <div className="kpis">
        {kpis.map((k) => (
          <div className="kpi" key={k.label}>
            <div className="t"><span className="dot" style={{ background: k.tint }}>{k.icon}</span> {k.label}</div>
            <div className="v">{k.value}</div>
            <div className="d mut">from live data</div>
          </div>
        ))}
      </div>

      <div className="grid2">
        <div className="panel">
          <div className="ph"><div><h3>Recent journals</h3><div className="sub">Double-entry postings</div></div><Link href="/finance">Finance →</Link></div>
          <table>
            <thead><tr><th>Voucher</th><th>Type</th><th className="right">Debit</th><th className="right">Credit</th><th>Status</th></tr></thead>
            <tbody>
              {journals.map((j) => (
                <tr key={j.id}>
                  <td>{j.documentNo}</td><td>{j.voucherType}</td>
                  <td className="right">{j.totalDebit?.toLocaleString('en-IN') ?? '—'}</td>
                  <td className="right">{j.totalCredit?.toLocaleString('en-IN') ?? '—'}</td>
                  <td><span className={'pill ' + (j.status === 'POSTED' ? 'pg' : 'pp')}>{j.status}</span></td>
                </tr>
              ))}
              {journals.length === 0 && (
                <tr><td colSpan={5} className="mut">{offline ? 'Connect the backend to see live data.' : 'No postings yet.'}</td></tr>
              )}
            </tbody>
          </table>
        </div>

        <div>
          <div className="panel">
            <h3>Quick actions</h3>
            <div className="sub">Jump to a module</div>
            {[['/products', '🏷 New product'], ['/procurement', '🚚 Create PO'], ['/receiving', '📥 Receive goods'], ['/promotions', '🎟 New promotion'], ['/reports', '📊 Open reports']].map(([h, l]) => (
              <Link key={h} href={h} className="prod" style={{ textDecoration: 'none' }}>
                <span className="sw">{l.split(' ')[0]}</span><span style={{ fontWeight: 600, fontSize: 13 }}>{l.slice(l.indexOf(' ') + 1)}</span>
              </Link>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}

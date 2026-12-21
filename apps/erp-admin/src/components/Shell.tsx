'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useEffect, useRef, useState } from 'react';
import { getToken, setToken, clearToken } from '@/lib/token';
import { authApi } from '@/lib/api';

type Item = [string, string, string]; // [href, label, icon]
type Group = { title: string; items: Item[] };

// --- Retail / store side ---
const RETAIL: Group[] = [
  { title: 'Overview', items: [['/', 'Dashboard', '◧']] },
  {
    title: 'Catalogue & Stock',
    items: [
      ['/products', 'Products', '🏷'],
      ['/inventory', 'Inventory', '📦'],
      ['/procurement', 'Procurement', '🚚'],
      ['/receiving', 'Receiving', '📥'],
      ['/suppliers', 'Suppliers', '🤝'],
    ],
  },
  {
    title: 'Sales & Customers',
    items: [
      ['/pos', 'POS — Sales', '🧾'],
      ['/orders', 'Orders & Delivery', '🛒'],
      ['/returns', 'Returns', '↩️'],
      ['/customers', 'Customers', '👥'],
      ['/promotions', 'Promotions', '🎟'],
    ],
  },
  {
    title: 'Operations',
    items: [
      ['/floor', 'Floor & Wastage', '🧹'],
      ['/maintenance', 'Maintenance', '🔧'],
    ],
  },
  {
    title: 'Back office',
    items: [
      ['/reports', 'Reports', '📊'],
    ],
  },
];

// --- Finance ERP (Phases F1–F8), all under one "FINANCE" dropdown ---
const FINANCE: Group[] = [
  { title: 'Overview', items: [['/finance', 'Finance Dashboard', '💰']] },
  {
    title: 'F1 · Ledger Core & Masters',
    items: [
      ['/coa', 'Chart of Accounts', '📒'],
      ['/journals', 'Journal Vouchers', '🧾'],
      ['/day-book', 'Day Book', '📓'],
      ['/general-ledger', 'General Ledger', '📖'],
      ['/trial-balance', 'Trial Balance', '⚖️'],
      ['/periods', 'Periods / Year-end', '🗓️'],
      ['/companies', 'Companies', '🏢'],
      ['/branches', 'Branches', '🏬'],
    ],
  },
  {
    title: 'F2–F3 · Cash & Parties',
    items: [
      ['/cash', 'Cash Management', '💵'],
      ['/receivables', 'Accounts Receivable', '📥'],
      ['/payables', 'Accounts Payable', '📤'],
      ['/expenses', 'Daily Expenses', '💸'],
    ],
  },
  {
    title: 'F4–F7 · Tax & Analysis',
    items: [
      ['/gst', 'GST Summary', '🧮'],
      ['/branch-pnl', 'Branch Profitability', '🏷️'],
    ],
  },
  {
    title: 'F8 · Financial Statements',
    items: [
      ['/pnl', 'Profit & Loss', '📈'],
      ['/balance-sheet', 'Balance Sheet', '🏦'],
    ],
  },
];
const FINANCE_PATHS = new Set(FINANCE.flatMap((g) => g.items.map(([href]) => href)));

// --- HRMS side (Phases 1–8), all under one "HRMS" dropdown ---
const HRMS: Group[] = [
  {
    title: 'Dashboards & Letters',
    items: [
      ['/hr-dashboard', 'HR Dashboard', '📊'],
      ['/hr-reports', 'HR MIS Reports', '📑'],
      ['/letters', 'Letter Generator', '✉️'],
    ],
  },
  {
    title: 'Phase 1 · Employee & Hiring',
    items: [
      ['/hr', 'Employee Master', '👔'],
      ['/recruitment', 'Recruitment', '📝'],
      ['/joining', 'Joining & Onboarding', '🪪'],
    ],
  },
  {
    title: 'Phase 2 · Time & Attendance',
    items: [
      ['/attendance', 'Attendance', '🕒'],
      ['/attendance-sheet', 'Attendance Sheet', '📋'],
      ['/roster', 'Shift Roster', '📅'],
      ['/leave', 'Leave', '🌴'],
      ['/overtime', 'Overtime', '⏱'],
    ],
  },
  {
    title: 'Phase 3 · Payroll',
    items: [
      ['/payroll', 'Payroll & Salary', '🧮'],
      ['/advances', 'Advances & Loans', '💵'],
      ['/reimbursements', 'Reimbursements', '🧾'],
    ],
  },
  {
    title: 'Phase 4 · People Ops',
    items: [
      ['/performance', 'Performance & KPI', '📈'],
      ['/staff-tasks', 'Tasks', '✅'],
      ['/training', 'Training', '🎓'],
      ['/notices', 'Notices', '📢'],
    ],
  },
  {
    title: 'Phase 5 · Compliance',
    items: [
      ['/disciplinary', 'Disciplinary', '⚖️'],
      ['/grievance', 'Grievance', '🗣'],
      ['/posh', 'POSH & Safety', '🛡'],
      ['/compliance', 'Legal & Registers', '📋'],
    ],
  },
  {
    title: 'Phase 6 · Lifecycle',
    items: [
      ['/contractors', 'Contractors', '👷'],
      ['/promotions-hr', 'Promotion & Transfer', '🔀'],
      ['/exit', 'Exit & F&F', '🚪'],
      ['/assets', 'Assets & Uniform', '🎽'],
      ['/welfare', 'Welfare', '🎁'],
    ],
  },
  {
    title: 'Phase 8 · Admin & Security',
    items: [
      ['/users', 'Users & Roles', '🔑'],
      ['/companies', 'Companies', '🏢'],
      ['/audit', 'Audit Log', '🧾'],
      ['/acceptance', 'Go-Live Checklist', '☑️'],
    ],
  },
];

const HRMS_PATHS = new Set(HRMS.flatMap((g) => g.items.map(([href]) => href)));
const USER_KEY = 'sahara_erp_user';

function Login({ onDone }: { onDone: (name: string) => void }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setErr(''); setBusy(true);
    try {
      const r = await authApi.login(username.trim(), password);
      setToken(r.token);
      if (typeof window !== 'undefined') window.localStorage.setItem(USER_KEY, r.fullName || r.username);
      onDone(r.fullName || r.username);
    } catch (e) {
      setErr((e as Error).message || 'Login failed');
    } finally { setBusy(false); }
  }

  return (
    <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 20 }}>
      <div className="card" style={{ width: 360, maxWidth: '100%' }}>
        <div style={{ textAlign: 'center', marginBottom: 16 }}>
          <div className="logo" style={{ margin: '0 auto 10px' }}>SB</div>
          <b style={{ fontSize: 18 }}>Sahara Bazaar</b>
          <div style={{ color: 'var(--mut)', fontSize: 13 }}>Retail ERP — Staff sign in</div>
        </div>
        <form onSubmit={submit}>
          <input placeholder="Username" value={username} onChange={(e) => setUsername(e.target.value)} autoFocus required />
          <input placeholder="Password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          {err && <div className="err">{err}</div>}
          <button type="submit" disabled={busy} style={{ width: '100%', marginTop: 8 }}>
            {busy ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      </div>
    </div>
  );
}

function NavGroup({ g, path }: { g: Group; path: string }) {
  return (
    <div>
      <div className="grp">{g.title}</div>
      {g.items.map(([href, label, icon]) => (
        <Link key={href} href={href} className={path === href ? 'active' : ''}>
          <span className="i">{icon}</span> {label}
        </Link>
      ))}
    </div>
  );
}

export default function Shell({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const [ready, setReady] = useState(false);
  const [authed, setAuthed] = useState(false);
  const [name, setName] = useState('');
  const [hrmsOpen, setHrmsOpen] = useState(true);
  const [financeOpen, setFinanceOpen] = useState(true);
  const navRef = useRef<HTMLElement>(null);

  useEffect(() => {
    setAuthed(!!getToken());
    if (typeof window !== 'undefined') {
      setName(window.localStorage.getItem(USER_KEY) ?? 'Staff');
      const saved = window.sessionStorage.getItem('hrms_open');
      setHrmsOpen(saved === null ? true : saved === '1');
      const savedF = window.sessionStorage.getItem('finance_open');
      setFinanceOpen(savedF === null ? true : savedF === '1');
    }
    setReady(true);
  }, []);

  // keep a dropdown expanded while browsing its screens
  useEffect(() => { if (HRMS_PATHS.has(path)) setHrmsOpen(true); }, [path]);
  useEffect(() => { if (FINANCE_PATHS.has(path)) setFinanceOpen(true); }, [path]);

  // remember the sidebar scroll position so navigation keeps you where you were
  useEffect(() => {
    if (!ready || !authed) return;
    const el = navRef.current;
    if (!el) return;
    const saved = window.sessionStorage.getItem('nav_scroll');
    if (saved) el.scrollTop = Number(saved);
    const onScroll = () => window.sessionStorage.setItem('nav_scroll', String(el.scrollTop));
    el.addEventListener('scroll', onScroll, { passive: true });
    return () => el.removeEventListener('scroll', onScroll);
  }, [ready, authed, hrmsOpen]);

  function toggleHrms() {
    setHrmsOpen((o) => {
      const n = !o;
      if (typeof window !== 'undefined') window.sessionStorage.setItem('hrms_open', n ? '1' : '0');
      return n;
    });
  }

  function toggleFinance() {
    setFinanceOpen((o) => {
      const n = !o;
      if (typeof window !== 'undefined') window.sessionStorage.setItem('finance_open', n ? '1' : '0');
      return n;
    });
  }

  function signOut() {
    clearToken();
    if (typeof window !== 'undefined') window.localStorage.removeItem(USER_KEY);
    setAuthed(false);
  }

  if (!ready) return null;
  if (!authed) return <Login onDone={(n) => { setName(n); setAuthed(true); }} />;

  const initials = (name || 'ST').split(' ').map((w) => w[0]).join('').slice(0, 2).toUpperCase();

  return (
    <div className="app">
      <aside className="side">
        <div className="brand">
          <div className="logo">SB</div>
          <div><b>Sahara Bazaar</b><span>Retail ERP</span></div>
        </div>
        <nav ref={navRef}>
          {RETAIL.map((g) => <NavGroup key={g.title} g={g} path={path} />)}

          {/* HRMS dropdown — all phases 1–8 inside */}
          <div>
            <button
              type="button"
              onClick={toggleHrms}
              className={HRMS_PATHS.has(path) ? 'hrms-toggle active' : 'hrms-toggle'}
              style={{
                width: '100%', textAlign: 'left', background: 'none', border: 'none',
                cursor: 'pointer', font: 'inherit', color: 'inherit', padding: '10px 12px',
                display: 'flex', alignItems: 'center', gap: 8, borderRadius: 8, marginTop: 6,
              }}
            >
              <span className="i">👥</span>
              <b style={{ flex: 1 }}>HRMS</b>
              <span style={{ fontSize: 11 }}>{hrmsOpen ? '▲' : '▼'}</span>
            </button>
            {hrmsOpen && (
              <div style={{ paddingLeft: 8, borderLeft: '2px solid rgba(255,255,255,0.12)', marginLeft: 10 }}>
                {HRMS.map((g) => <NavGroup key={g.title} g={g} path={path} />)}
              </div>
            )}
          </div>

          {/* FINANCE dropdown — Finance ERP phases F1–F8 inside */}
          <div>
            <button
              type="button"
              onClick={toggleFinance}
              className={FINANCE_PATHS.has(path) ? 'hrms-toggle active' : 'hrms-toggle'}
              style={{
                width: '100%', textAlign: 'left', background: 'none', border: 'none',
                cursor: 'pointer', font: 'inherit', color: 'inherit', padding: '10px 12px',
                display: 'flex', alignItems: 'center', gap: 8, borderRadius: 8, marginTop: 6,
              }}
            >
              <span className="i">💰</span>
              <b style={{ flex: 1 }}>FINANCE</b>
              <span style={{ fontSize: 11 }}>{financeOpen ? '▲' : '▼'}</span>
            </button>
            {financeOpen && (
              <div style={{ paddingLeft: 8, borderLeft: '2px solid rgba(255,255,255,0.12)', marginLeft: 10 }}>
                {FINANCE.map((g) => <NavGroup key={g.title} g={g} path={path} />)}
              </div>
            )}
          </div>
        </nav>
      </aside>
      <main className="main">
        <div className="topbar">
          <div className="search">🔎 <input placeholder="Search products, orders, suppliers…" /></div>
          <div className="branch">🏬 <b>All branches</b> ▾</div>
          <div className="bell">🔔</div>
          <div className="me"><div className="ava">{initials}</div><div><b>{name}</b><small>Signed in</small></div></div>
          <button className="sec" onClick={signOut}>Sign out</button>
        </div>
        <div className="wrap">{children}</div>
      </main>
    </div>
  );
}

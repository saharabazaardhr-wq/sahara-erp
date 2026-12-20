'use client';

import React from 'react';
import type { Row } from '@/lib/api';

/** Columns that are noise in almost every list — hidden by default across the whole app. */
const DEFAULT_HIDE = [
  'id', 'version', 'companyId', 'createdAt', 'updatedAt', 'createdBy', 'updatedBy',
  'correctedBy', 'makerId', 'checkerId', 'verifiedBy', 'approvedBy', 'periodId',
  'idempotencyKey', 'sourceId', 'sourceType',
];

function label(key: string): string {
  return key
    .replace(/Id$/, '')
    .replace(/([a-z])([A-Z])/g, '$1 $2')
    .replace(/_/g, ' ')
    .replace(/^./, (c) => c.toUpperCase());
}

const isUuid = (s: string) => /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-/.test(s);
const isIsoDate = (s: string) => /^\d{4}-\d{2}-\d{2}(T|$)/.test(s);

function isNumericKey(key: string): boolean {
  return /(amount|total|debit|credit|basic|gross|net|pay|balance|qty|quantity|price|rate|days|pf|esi|tax|deduction|allowance|hours|minutes|cost|value|opening|closing)/i.test(key);
}

function fmt(v: unknown, key: string): React.ReactNode {
  if (v === null || v === undefined || v === '') return '—';
  if (typeof v === 'boolean') return v ? 'Yes' : 'No';
  const s = String(v);
  if (/^[A-Z][A-Z_]{2,}$/.test(s)) return <span className="chip">{s}</span>;
  if (isIsoDate(s)) {
    const d = new Date(s.length <= 10 ? s + 'T00:00:00' : s);
    if (!isNaN(d.getTime())) return s.length <= 10
      ? d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })
      : d.toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
  }
  if (isUuid(s)) return <code title={s} style={{ fontSize: 11, color: 'var(--mut)' }}>{s.slice(0, 8)}…</code>;
  if (typeof v === 'number' || (isNumericKey(key) && /^-?\d+(\.\d+)?$/.test(s))) {
    return Number(s).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }
  return s;
}

export default function DataTable({
  rows,
  hide = [],
  actions,
  empty = 'No rows.',
}: {
  rows: Row[];
  hide?: string[];
  actions?: (row: Row) => React.ReactNode;
  empty?: string;
}) {
  if (!rows || rows.length === 0) return <p style={{ color: 'var(--mut)' }}>{empty}</p>;
  const hideSet = new Set([...DEFAULT_HIDE, ...hide]);
  // keep any column that is visible in at least one row, minus the hidden set
  const allKeys = Array.from(new Set(rows.flatMap((r) => Object.keys(r))));
  const cols = allKeys.filter((c) => !hideSet.has(c));
  const numeric = (c: string) => isNumericKey(c);
  return (
    <table>
      <thead>
        <tr>
          {cols.map((c) => <th key={c} style={numeric(c) ? { textAlign: 'right' } : undefined}>{label(c)}</th>)}
          {actions && <th>Actions</th>}
        </tr>
      </thead>
      <tbody>
        {rows.map((r, i) => (
          <tr key={(r.id as string) ?? i}>
            {cols.map((c) => <td key={c} style={numeric(c) ? { textAlign: 'right' } : undefined}>{fmt(r[c], c)}</td>)}
            {actions && <td>{actions(r)}</td>}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

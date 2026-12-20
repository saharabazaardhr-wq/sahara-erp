'use client';

import { useEffect, useRef, useState } from 'react';
import { hrApi, recruitmentApi, Row } from '@/lib/api';

/* ---- tiny module-level cache so every picker on a page shares one fetch ---- */
let empCache: Row[] | null = null;
let empInflight: Promise<Row[]> | null = null;
export function clearEmployeeCache() { empCache = null; empInflight = null; }
async function loadEmployees(): Promise<Row[]> {
  if (empCache) return empCache;
  if (!empInflight) empInflight = hrApi.employees('', 0, 500).then((r) => { empCache = r.content; return empCache!; });
  return empInflight;
}

/** Shared helper: id → employee row map, for showing names wherever only an id is stored. */
export async function getEmployeeMap(): Promise<Map<string, Row>> {
  const list = await loadEmployees();
  return new Map(list.map((e) => [String(e.id), e]));
}
export function employeeLabel(e?: Row): string {
  if (!e) return '—';
  return `${e.empCode ?? ''} ${e.fullName ? '· ' + e.fullName : ''}`.trim() || '—';
}

let candCache: Row[] | null = null;
let candInflight: Promise<Row[]> | null = null;
export function clearCandidateCache() { candCache = null; candInflight = null; }
async function loadCandidates(): Promise<Row[]> {
  if (candCache) return candCache;
  if (!candInflight) candInflight = recruitmentApi.candidates(0, 500).then((r) => { candCache = r.content; return candCache!; });
  return candInflight;
}

/* ---------------------------- generic combobox ---------------------------- */
function Combo({
  value, onChange, load, labelOf, searchOf, placeholder, required,
}: {
  value: string;
  onChange: (id: string) => void;
  load: () => Promise<Row[]>;
  labelOf: (r: Row) => string;
  searchOf: (r: Row) => string;
  placeholder: string;
  required?: boolean;
}) {
  const [rows, setRows] = useState<Row[]>([]);
  const [q, setQ] = useState('');
  const [open, setOpen] = useState(false);
  const boxRef = useRef<HTMLDivElement>(null);

  useEffect(() => { load().then(setRows).catch(() => {}); }, [load]);

  // keep the box text in sync with the selected value
  useEffect(() => {
    if (!value) { setQ(''); return; }
    const sel = rows.find((r) => String(r.id) === value);
    if (sel) setQ(labelOf(sel));
  }, [value, rows]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    function onDoc(e: MouseEvent) { if (boxRef.current && !boxRef.current.contains(e.target as Node)) setOpen(false); }
    document.addEventListener('mousedown', onDoc);
    return () => document.removeEventListener('mousedown', onDoc);
  }, []);

  const ql = q.trim().toLowerCase();
  const filtered = (ql ? rows.filter((r) => searchOf(r).toLowerCase().includes(ql)) : rows).slice(0, 25);

  return (
    <div ref={boxRef} style={{ position: 'relative' }}>
      <input
        placeholder={placeholder}
        value={q}
        required={required}
        onFocus={() => setOpen(true)}
        onChange={(e) => { setQ(e.target.value); setOpen(true); if (value) onChange(''); }}
      />
      {open && (
        <div style={{
          position: 'absolute', zIndex: 40, top: '100%', left: 0, right: 0, marginTop: 2,
          maxHeight: 240, overflowY: 'auto', background: 'var(--card, #fff)',
          border: '1px solid var(--line, #e2e2e2)', borderRadius: 8, boxShadow: '0 8px 24px rgba(0,0,0,.12)',
        }}>
          {rows.length === 0 && <div style={{ padding: '8px 12px', color: 'var(--mut)' }}>Loading…</div>}
          {rows.length > 0 && filtered.length === 0 && <div style={{ padding: '8px 12px', color: 'var(--mut)' }}>No match</div>}
          {filtered.map((r) => (
            <div
              key={String(r.id)}
              onMouseDown={(ev) => ev.preventDefault()}
              onClick={() => { onChange(String(r.id)); setOpen(false); }}
              style={{ padding: '8px 12px', cursor: 'pointer', fontSize: 14, borderTop: '1px solid var(--line, #f0f0f0)' }}
            >
              {labelOf(r)}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

/* ------------------------------ public pickers ---------------------------- */
export function EmployeePicker({ value, onChange, required, placeholder }: {
  value: string; onChange: (id: string) => void; required?: boolean; placeholder?: string;
}) {
  return (
    <Combo
      value={value} onChange={onChange} required={required}
      placeholder={placeholder ?? 'Search employee by name or code'}
      load={loadEmployees}
      labelOf={(r) => `${r.empCode ?? ''} — ${r.fullName ?? ''}${r.designation ? ' · ' + r.designation : ''}`.trim()}
      searchOf={(r) => `${r.empCode ?? ''} ${r.fullName ?? ''} ${r.designation ?? ''}`}
    />
  );
}

export function CandidatePicker({ value, onChange, required, placeholder }: {
  value: string; onChange: (id: string) => void; required?: boolean; placeholder?: string;
}) {
  return (
    <Combo
      value={value} onChange={onChange} required={required}
      placeholder={placeholder ?? 'Search candidate by name'}
      load={loadCandidates}
      labelOf={(r) => `${r.fullName ?? r.name ?? ''}${r.phone ? ' · ' + r.phone : ''}`.trim()}
      searchOf={(r) => `${r.fullName ?? r.name ?? ''} ${r.phone ?? ''} ${r.email ?? ''}`}
    />
  );
}

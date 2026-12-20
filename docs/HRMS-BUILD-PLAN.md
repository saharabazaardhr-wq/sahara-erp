# Sahara Bazaar — Complete HRMS Build Plan

Source: "SAHARA BAZAAR – Complete HR & Attendance Management System" blueprint (30 modules).
Stack: same as the live ERP — Spring Boot (PostgreSQL, schema `hr`) + Next.js admin + Flutter staff app.
Rule: each module as its own files, versioned, changelog per release. **Build ready, go live only on confirmation.**

Status legend: ✅ done · 🔨 in progress · ⬜ planned

---

## Phase 1 — Employee foundation
| # | Module | Status |
|---|--------|--------|
| 02 | Employee Master (full digital file: personal, employment, bank & statutory) | ✅ v0.18.0 |
| 19 | Staff Documents (digital file, expiry + verification) | ✅ v0.18.0 |
| 03 | Recruitment (requisition → candidate → interview → offer) | ✅ v0.20.0 |
| 04 | Joining & Onboarding (formalities, ID generation, checklist) | ✅ v0.20.0 |

## Phase 2 — Time & attendance
| # | Module | Status |
|---|--------|--------|
| 05 | Attendance (web/manual mark, late, half-day, regularize; biometric/GPS later) | ✅ v0.21.0 |
| 06 | Shift & Duty Roster (assign shifts, times, status) | ✅ v0.21.0 |
| 07 | Leave Management (apply, approve/reject, balances) | ✅ v0.21.0 |
| 10 | Overtime & Working Hours (log, separate approval) | ✅ v0.21.0 |

## Phase 3 — Payroll & statutory
| # | Module | Status |
|---|--------|--------|
| 08 | Payroll & Salary (structures, calculate earnings/deductions, runs, lines) | ✅ v0.22.0 |
| 09 | PF, ESI & Social Security (configurable rates, computed per payroll line; ECR/challans later) | ✅ v0.22.0 |
| 11 | Advance, Loans & Financial Benefits (request, approve, recovery) | ✅ v0.22.0 |
| 12 | Expense & Reimbursement (submit, approve, pay) | ✅ v0.22.0 |

## Phase 4 — People operations
| # | Module | Status |
|---|--------|--------|
| 13 | Performance & KPI (reviews, score, rating, finalize) | ✅ v0.23.0 |
| 14 | Task & Responsibility (assign, due date, done/cancel) | ✅ v0.23.0 |
| 15 | Training & Development (assign, complete, expiry) | ✅ v0.23.0 |
| 21 | Staff Communication (notices & circulars) | ✅ v0.23.0 |

## Phase 5 — Compliance & governance
| # | Module | Status |
|---|--------|--------|
| 16 | Disciplinary (show-cause, inquiry, close) | ✅ v0.24.0 |
| 17 | Grievance (anonymous/confidential, resolve) | ✅ v0.24.0 |
| 18 | POSH & Safety (confidential case file, inquiry, close) | ✅ v0.24.0 |
| 25 | Legal Compliance (obligations + calendar, Green/Amber/Red, proof) | ✅ v0.24.0 |
| 26 | Registers & Returns (tracked via compliance; PDF/Excel export in Phase 7) | ✅ v0.24.0 |

## Phase 6 — Lifecycle & contractors
| # | Module | Status |
|---|--------|--------|
| 20 | Contractor / Outsourced Staff (agency, compliance flags) | ✅ v0.25.0 |
| 22 | Promotion & Transfer (create, approve) | ✅ v0.25.0 |
| 23 | Exit Management & Full & Final Settlement | ✅ v0.25.0 |
| 24 | Gratuity & Benefits (within F&F settlement) | ✅ v0.25.0 |
| 27 | Assets & Uniform (issue, return) | ✅ v0.25.0 |
| 28 | Staff Welfare (recognition, benefits) | ✅ v0.25.0 |

## Phase 7 — Control, letters & reporting
| # | Module | Status |
|---|--------|--------|
| 01 | HR Dashboard (CEO panel — live counts, alerts) | ✅ v0.26.0 |
| 23* | Letter Generator (offer, appointment, confirmation, relieving, experience) | ✅ v0.26.0 |
| 24* | HR Compliance Calendar (Green/Amber/Red, due) — via /compliance | ✅ v0.26.0 |
| 30 | Reports & MIS (live HR snapshot; CSV/PDF exports later) | ✅ v0.26.0 |

## Phase 8 — Platform hardening
| # | Module | Status |
|---|--------|--------|
| 26 | Role & Access control (role bundles, user management, POSH isolation) | ✅ v1.0.0 |
| 29 | Audit & Security (audit-log viewer + writes on sensitive actions) | ✅ v1.0.0 |
| 31 | Multi-entity (company create/list, per-company isolation) | ✅ v1.0.0 |
| 32 | Acceptance checklist (25 tests) | ✅ v1.0.0 |

**All 8 phases complete.** Later integrations: biometric/GPS, TDS, Excel/CSV exports, generic maker-checker, backup drill, pen-test.

---

### Build principles (from the blueprint)
- One centralized `hr` schema; every record carries company_id, branch, created/updated audit.
- All statutory rates/thresholds **effective-date based & configurable** — never hardcoded.
- Maker-Checker on every important financial/legal action; full audit trail on edits.
- POSH / bank / medical / biometric data access-restricted and masked.
- Legal validation (Haryana notifications, Central Rules, wage rates) to be confirmed with a CA / labour-law professional before relying on compliance output.

> Nothing in this plan goes live until Mohit confirms. Each phase ships as a versioned batch.

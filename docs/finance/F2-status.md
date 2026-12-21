# Finance F2 (Banking & Cash) — Build Status (honest)

_Branch: `feature/finance-f2` · **not deployed** (F2 rule #8) · build order 8 → 9 → 11 → 10 → 12 → 13_

**Honesty note (per your standing rule):** nothing here is called "done" unless its code is committed AND its tests run green in CI. Where a test layer isn't built yet, it says so — no overstating.

## Environment / how tests run
- Pushes to `feature/finance-f2` trigger **`.github/workflows/test.yml`** → backend `mvn test` (JUnit + Testcontainers) + frontend `next build`. Green here = real.
- This build workspace **cannot compile Java or run JUnit/Playwright locally** — so every "tests pass" below is a **CI** result, not a local claim.

## Module status

| # | Module | Backend | Migration | Frontend | Tests | Status |
|---|--------|---------|-----------|----------|-------|--------|
| 8 | **Cash Management** | ✅ cash books, movements, daily book (lock/reopen), till sessions (close + short/excess + approval), idempotent `postFromSource` GL helper, `branch_id` on journal | ✅ V027 | ✅ `/cash` screen + FINANCE menu | 🟡 unit (logic) green in CI; **integration (DB idempotency/period-lock) + Playwright not built yet** | **Core built & CI-green; test layer partial** |
| 9 | Bank & FD/CC master | ❌ | ❌ | ❌ | ❌ | Not started |
| 11 | Payment/Receipt/Contra | ❌ | ❌ | ❌ | ❌ | Not started |
| 10 | Bank Reconciliation | ❌ | ❌ | ❌ | ❌ | Not started |
| 12 | UPI Settlement Recon | ❌ | ❌ | ❌ | ❌ | Not started |
| 13 | Card Settlement Recon | ❌ | ❌ | ❌ | ❌ | Not started |
| — | Shared reconciliation engine | ❌ | — | — | ❌ | Not started (built once, before 10) |

## Module 8 — what's actually built
**GL**: `JournalService.postFromSource(company, actor, sourceType, sourceId, voucherType, date, branchId, narration, lines)` — idempotency key `CASH_TXN:<id>`; returns the existing journal on retry; posts via `fin.post_journal` (Dr=Cr + open-period). `branch_id` added to `fin.journal` (nullable; F1 journals untouched).

**Tables (V027)**: `fin.cash_book`, `fin.cash_day`, `fin.till_session`, `fin.till_denomination`, `fin.cash_txn`.

**API** (`/api/v1/finance/cash`): `GET/POST /books`; `POST /movements`; `GET /day`, `POST /day/lock|reopen`; `POST /till/open`, `/till/{id}/close`, `/till/{id}/approve`, `GET /till/{id}`, `/tills`.

**GL mapping per movement** (2-line entry): cash book GL on one side; other side = bank GL (deposit), counter cash book GL (transfer), or contra ledger (payout/petty/adjustment). IN → Dr cash / Cr other; OUT → Dr other / Cr cash. Transfers mirror an IN row on the counter book but post GL once.

**Till close**: expected = opening float + net session cash; short/excess = counted − expected; booked to the `CASH-SHORT-EXCESS` ledger **on supervisor approval**.

**Tests now green in CI**: `CashServiceLogicTest` — direction mapping, denomination counting, expected/short-excess math, GL line orientation.

## Honest gaps in Module 8 (to finish before calling it done)
1. **Integration test (Testcontainers)**: prove a movement posts exactly one balanced journal, a retry is a no-op (idempotency), and a locked day/period blocks posting. _Needs a `@SpringBootTest` base — none exists yet in the repo._
2. **Playwright e2e**: open till → sale → close → count → approve; create book → movement → day lock.
3. **Seed**: auto-seed the `CASH-SHORT-EXCESS` ledger + a MAIN cash book per branch (currently manual).
4. **Spec extras not yet built**: denomination entry UI (currently a counted-cash prompt), imprest top-up ceiling enforcement, bill-photo upload, cash position report.
5. **RBAC**: uses existing `finance.read/write/post` scopes — not yet the 5 named roles (Cashier/Accountant/Finance Manager/Finance Admin/Owner).

## Prerequisite before Module 8 is usable on data
Seed a postable `CASH-SHORT-EXCESS` ledger in the Chart of Accounts per company, and create cash books per branch.

# Finance F2 (Banking & Cash) — Pre-build Audit
_Branch: `feature/finance-f2` · date: 2026-12-21 · per F2 ground rule #1 (audit before code)_

This is the honest "what exists / partial / missing" survey of the code F2 must build on. **Rule: extend, don't rebuild.**

---

## ✅ Already exists (reuse / extend — do NOT rebuild)

| Area | Where | Notes |
|---|---|---|
| **GL journal engine** | `finance/JournalService` (`create` + `post` via `fin.post_journal`) | Enforces Dr=Cr + open-period. **Use this for every F2 posting.** |
| **Idempotent posting** | `fin.journal.idempotency_key` + `uq_journal_idem (company_id, idempotency_key)` | Set `idempotency_key = <source_type>:<source_id>` to make postings idempotent (rule #4). Also `source_type`/`source_id` columns + index. |
| **Period lock** | `fin.period` + `JournalService.periodFor` auto-link (F1) | Postings into LOCKED periods are blocked. |
| **Reversal** | `JournalService.reverse` (F1) | Cancellations should reuse this (rule: no hard delete). |
| **Chart of Accounts** | `fin.account` (hierarchical: `parent_id`, `is_postable`) | Create the F2 ledgers (Cash books, Till, Cash Short/Excess, UPI/Card Clearing, Bank charges, etc.) here. |
| **Bank account master** | `fin.bank_account` (bank_name, account_no, ifsc, account_type CURRENT/SAVINGS/CC/OD, gl_account_id) | **Module 9 EXTENDS this** — see "partial". |
| **Bank statement + lines** | `fin.bank_statement`, `fin.bank_statement_line` (txn_date, debit, credit, reference, match_status UNMATCHED/MATCHED/IGNORED, matched_journal_id) | **Module 10 EXTENDS this.** |
| **POS tenders** | `pos.sale_tender` (`tender_type`, `amount`, `reference_no`, `idempotency_key`) | Source of truth for Module 12 (UPI) & 13 (Card) matching. |
| **Branches (stores)** | `core.store` + `store/StoreController` (F1) | branch master; use `store.id` as `branch_id`. |
| **Cost centres** | `fin.cost_center` | branch/cost dimension on journal lines. |
| **Loan/CC register** | `fin.loan` (V026) | relates to Module 9 CC/OD (has principal, rate, outstanding). |
| **Reports pattern** | `FinanceReportsService` (TB, GL, P&L, BS, Day Book) | extend for cash position / BRS. |
| **Audit log** | `audit.audit_log` + `AuditService` | use on create/edit/approve/cancel/match. |

## 🟡 Partial (exists but far short of F2 spec)

| Area | Have | Missing for F2 |
|---|---|---|
| **Bank master (Mod 9)** | basic fields | `branch_id`, masked account no in UI, FD type, sanctioned limit, DP, interest rate + calc method, renewal date, stock-statement due + monthly log, utilisation alert, cheque/PDC register, charges/interest/TDS quick entries, dashboard |
| **Bank statement (Mod 10)** | import table + simple match_status | per-bank column-mapping profiles, duplicate hash, balance check, auto-match engine + confidence, 1-to-many/many-to-one, manual match UI, "create entry", BRS report, monthly recon lock |
| **Journal posting idempotency** | key column exists | `JournalService` doesn't yet SET `idempotency_key` from source — add a `postFromSource(sourceType, sourceId, lines…)` helper |

## ❌ Missing (build new, one package + migration each)

- **Module 8 — Cash Management**: cash books per branch (main/petty/till→GL), daily cash book w/ carry-forward, POS till (float, auto cash sales, payout, shift close + denomination count, short/excess ledger, supervisor approval), movements (deposit-to-bank contra, till→main, branch→branch, petty top-up), imprest petty cash + bill photo, day lock/reopen, reports.
- **Module 11 — Payment Management**: Receipt/Payment/Contra vouchers, per-branch-per-FY numbering, modes (Cash/Cheque/NEFT/RTGS/IMPS/UPI/Card/DD) + reference capture, bill-wise settlement (supplier/customer, partial/on-account/advance), TDS on payment, approval workflow w/ amount limits, print/PDF letterhead, bulk vendor payment + bank upload CSV.
- **Module 10 — Bank Reconciliation**: import→match→BRS (extends statement tables).
- **Module 12 — UPI Settlement Recon**: provider profiles, 3-way match (POS tender ↔ settlement ↔ bank), clearing ledger, MDR/GST, exceptions+ageing, refunds.
- **Module 13 — Card Settlement Recon**: same pattern, terminal (TID/MID) master, MDR by card type, chargeback register.
- **Shared reconciliation engine**: match rules + confidence + match groups — built ONCE, reused by 10/12/13.
- **branch_id across new F2 tables** + RBAC by branch; roles Cashier/Accountant/Finance Manager/Finance Admin/Owner.
- **Async import jobs** (progress + error-row report); **seed + sample files** (Canara CSV, PhonePe, Pine Labs); **JUnit + Playwright** tests.

---

## Build order (rule #6) & plan
`8 → 9 → 11 → 10 → 12 → 13`, each with its own migration + changelog + tests, no deploy, commit on `feature/finance-f2`.

**Honest scope note:** F2 is 6 large modules + a shared reconciliation engine + import pipeline + test suites. This is a multi-build effort; modules are delivered and tested one at a time in the order above. Nothing is marked "done" until its JUnit + Playwright tests pass (rule #7). No production deploy in F2 (rule #8).

# Sahara Bazaar — Finance, Accounts & Journals ERP
### Software Requirement Specification (SRS) & Build Blueprint

**Company:** Sahara Bazaar India Pvt. Ltd.
**CIN:** U51100HR2020PTC091841
**Location:** Dharuhera, Rewari, Haryana, India
**Document version:** v1.0 (blueprint)
**Status:** For review → build phase-wise on confirmation

---

## 1. Objective

Build a centralized, enterprise-grade **Finance Control System** (not a basic billing/accounting app) integrated with the existing Sahara Bazaar ERP (Retail + HRMS). Every rupee that moves anywhere in the business must land in the accounting system through a double-entry journal, with full audit trail, branch/company segregation, and statutory compliance.

**Guiding rule:** *No financial transaction stays outside the accounting system without a documented, approved exception.*

---

## 2. What already exists (build ON this, don't rebuild)

The ERP already has a finance foundation in migration **V011 (`fin` schema)**:

| Already built | Table |
|---|---|
| Chart of Accounts | `fin.account` |
| Cost centers | `fin.cost_center` |
| Financial periods (lock) | `fin.period` |
| Journal header + lines (double entry) | `fin.journal`, `fin.journal_line` |
| Auto-posting rules | `fin.posting_rule` |
| Bank accounts & statements | `fin.bank_account`, `fin.bank_statement`, `fin.bank_statement_line` |
| GST register | `fin.gst_register` |
| Fixed assets + depreciation | `fin.fixed_asset`, `fin.depreciation_entry` |

Backend: `finance/` package (Account, Journal, JournalLine services + controllers). Scopes: `finance.read`, `finance.write`, `finance.post`.

**So the base ledger engine is live.** This blueprint extends it to the full 38-module control system.

---

## 3. Core accounting rules (apply to EVERY module)

1. **Complete double entry** — every transaction posts balanced Dr = Cr journal lines.
2. **Automatic Dr/Cr posting** — source events (sale, purchase, payroll, bank) auto-generate journals via `fin.posting_rule`.
3. **Voucher number generation** — sequential, per company + branch + voucher type + financial year, gap-free.
4. **Ledger ↔ Trial Balance reconciliation** — GL always ties to TB; TB always balances.
5. **No unauthorized journal modification** — posted journals are immutable.
6. **Reversal-based corrections** — fix only by posting a reversal + fresh entry, never by edit/delete.
7. **Financial period lock** — once a period is closed, no posting into it without re-open approval.
8. **Maker–Checker approval** — high-value / sensitive journals need a second approver.
9. **Source document linking** — every journal links to its origin (invoice, GRN, payroll run, bank line).
10. **Complete audit trail** — who, what, when, old→new, for every action.
11. **Branch & company segregation** — every row carries `company_id` + `branch/store_id`; reports filter and consolidate.

---

## 4. Module plan — 38 modules in 8 phases

Each module = its own file(s), developed and ready, shipped only on your confirmation; versioned with a per-app changelog (your standing preference).

### Phase F1 — Ledger Core & Masters *(mostly exists — hardening)*
1. Chart of Accounts (hierarchical COA, groups → ledgers) ✅ extend
2. Journal Management (manual + auto, voucher numbering, reversal) ✅ extend
3. General Ledger (account-wise ledger view, drill to source) 🔨
4. Trial Balance (date-range, branch/company, balanced) 🔨
5. Multi-Company Accounting 🔨
6. Multi-Branch Accounting 🔨
7. Financial Period lock / year-end 🔨

### Phase F2 — Banking & Cash
8. Cash Management (cash books per branch)
9. Bank Management (accounts, CC/OD) ✅ extend
10. Bank Reconciliation (import statement → match → BRS) 🔨
11. Payment Management (receipts/payments vouchers)
12. UPI Settlement reconciliation
13. Card Settlement reconciliation

### Phase F3 — Sales, Purchase, Receivables, Payables
14. Sales Accounting (BNG Billing + RMS → auto journal)
15. Purchase Accounting (GRN/invoice → auto journal)
16. Accounts Receivable (customer ledgers, ageing)
17. Accounts Payable (vendor ledgers, ageing, MSME due-date tracking)
18. Vendor Management
19. Customer Credit Management (limits, holds)

### Phase F4 — Tax & Statutory
20. GST Management (output/input, GSTR-1/3B/2B workflow, RCM) ✅ extend register
21. TDS / TCS Management (sections, rates, challans, returns)
22. Taxation (consolidated tax control)
23. Statutory Compliance (Companies Act 2013, GST, Income Tax Act 2025 + Rules 2026, MSMED 2006, Ind AS, RBI, Haryana) — **effective-date configurable**

### Phase F5 — Inventory, COGS, Assets, Expense
24. Inventory Valuation (from RMS — FIFO/Weighted Avg)
25. Cost of Goods Sold
26. Fixed Asset Management ✅ extend
27. Depreciation (Companies Act + Income Tax methods) ✅ extend
28. Expense Management (claims → approval → journal)

### Phase F6 — Payroll, Loans, Interest
29. Payroll Accounting (from HRMS payroll → journal, PF/ESI/PT/TDS)
30. Loan & CC Management (facilities, drawing power, stock statement — ties to Canara Bank)
31. Interest Management (accruals on loans/CC/deposits)

### Phase F7 — Planning & Profitability
32. Budget Management (budget vs actual)
33. Cash Flow Forecasting
34. Financial Planning
35. Branch Profitability (branch-wise P&L)
36. Inter-Branch Accounting (branch transfer, elimination on consolidation)

### Phase F8 — Statements, Control & Analytics
37. Financial Statements (P&L, Balance Sheet, Cash Flow — Schedule III / Ind AS)
38. Finance Dashboard + Financial MIS & Analytics
39. Audit & Fraud Control (exception monitoring, red flags)
40. Reconciliation Centre (all recons in one place)
41. Document Management (source doc store, linked to journals)

---

## 5. Chart of Accounts design (5-tier)

`Account Group → Sub-group → Control Account → Ledger → Sub-ledger (party/branch)`

Top groups: **Assets, Liabilities, Equity, Income, Expenses.** Each ledger carries: code, name, type, parent, normal balance (Dr/Cr), branch-restriction flag, is-control (AR/AP/Bank), tax-linkage. Party sub-ledgers (customers/vendors) roll up to AR/AP control accounts.

---

## 6. Journal engine architecture

**Source event → Posting Rule → Draft Journal → (Maker-Checker if flagged) → Posted → GL → TB → Statements**

- Every auto-source (sale, purchase, payroll, bank, depreciation) maps to a `posting_rule` (debit account, credit account, tax splits).
- Journal states: `DRAFT → PENDING_APPROVAL → POSTED → (REVERSED)`.
- Posted = immutable. Correction = linked reversal journal.
- Voucher types: Sales, Purchase, Receipt, Payment, Contra, Journal, Debit Note, Credit Note.

---

## 7. Mandatory integrations

| Integration | Flow |
|---|---|
| BNG Billing | Sales invoices → Sales Accounting journal |
| RMS Inventory | Stock → Inventory Valuation + COGS |
| HRMS Payroll | Payroll run → Payroll Accounting journal |
| Bank Statements | Import → Bank Reconciliation |
| UPI / Card Settlements | Settlement files → recon + journal |
| GST / Income Tax / MCA | Compliance workflow + filings calendar |
| Vendor / Document Mgmt | Party master + source-doc store |

---

## 8. Approval matrix (maker–checker)

| Action | Maker | Checker |
|---|---|---|
| Manual journal above ₹ threshold | Accountant | Finance Manager |
| Period re-open | Finance Manager | CEO/CFO |
| Vendor bank-detail change | Accountant | Finance Manager |
| Payment above ₹ threshold | Accountant | Authorized signatory |
| COA structural change | Accountant | Finance Manager |

(Thresholds effective-date configurable.)

---

## 9. Compliance matrix (effective-date configurable)

Companies Act 2013 · GST Laws & Rules · Income Tax Act 2025 + Rules 2026 · MSMED Act 2006 · Ind AS / Accounting Standards · RBI banking norms · Haryana state laws. All **rates, thresholds, forms, due dates** stored in a config table keyed by effective date, updated only from verified official notifications. *(Rates to be CA-verified before go-live.)*

---

## 10. Security & audit architecture

- Role-scoped access (extend existing scopes: `finance.read/write/post` + new `finance.approve`, `finance.admin`).
- Immutable `audit.audit_log` on every finance action.
- Period lock + no hard-delete anywhere in finance.
- Exception monitoring (duplicate payments, out-of-balance, unlinked journals, after-hours entries).

---

## 11. Deliverables (maps to your list)

SRS (this doc) · DB ER diagram · COA design · Journal engine architecture · Screen designs · API docs · Integration docs · Approval matrix · Compliance matrix · Security/audit architecture · Test cases · Data migration plan · Backup/DR plan · Source code · Deployment docs · User training docs.

---

## 12. Final acceptance

Every module integrated, tested, operational. No transaction outside accounting without documented exception. CEO + authorized Finance get reliable, auditable, branch-wise **and** consolidated financial control.

---

## 13. How we build (your workflow)

- Phase-by-phase on your "start phase F_" command.
- Each module = separate file(s), ready; shipped only on confirm.
- Versioned; per-app changelog maintained.
- Built on the live ERP (same VPS, Drive-zip deploy flow).

**Next step:** review this blueprint → tell me **"start phase F1"** (or any phase) and I'll build it.

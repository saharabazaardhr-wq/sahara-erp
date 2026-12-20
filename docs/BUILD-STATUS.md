# Sahara Bazaar ERP — Build Status vs Blueprint
_Status as of 21 Dec 2026. ✅ = built (screen + backend) · ⚠️ = backend ready, screen pending · ❌ = not built yet._
_"Built" = code exists. Deploy alag step hai (zip → VPS). Live app me milaa ke dekho._

---

## HRMS (8 phases) — essentially COMPLETE ✅

| Module | Screen | Status |
|---|---|---|
| Employee Master + digital file + KYC approve | `hr` | ✅ |
| Recruitment (candidates, offers) | `recruitment` | ✅ |
| Joining & Onboarding | `joining` | ✅ |
| Attendance (GPS + manual, in/out time) | `attendance` | ✅ |
| Monthly Attendance Sheet | `attendance-sheet` | ✅ |
| Shift Roster | `roster` | ✅ |
| Leave | `leave` | ✅ |
| Overtime | `overtime` | ✅ |
| Payroll & Salary (attendance-linked) | `payroll` | ✅ |
| Advances & Loans | `advances` | ✅ |
| Reimbursements | `reimbursements` | ✅ |
| Performance & KPI | `performance` | ✅ |
| Tasks | `staff-tasks` | ✅ |
| Training | `training` | ✅ |
| Letter Generator | `letters` | ✅ |
| HR Dashboard / MIS Reports | `hr-dashboard`, `hr-reports` | ✅ |
| Disciplinary / Grievance / POSH | `disciplinary`, `grievance`, `posh` | ✅ |
| Compliance / Notices | `compliance`, `notices` | ✅ |
| Contractors / Promotions / Exit / Assets / Welfare | `contractors`, `promotions-hr`, `exit`, `assets`, `welfare` | ✅ |
| Users & Roles / Audit / Companies / Go-Live | `users`, `audit`, `companies`, `acceptance` | ✅ |

**HRMS = done** (employee name/code search bhi har module me).

---

## FINANCE (F1–F8)

### F1 · Ledger Core
| # | Module | Screen | Status |
|---|---|---|---|
| 1 | Chart of Accounts | `coa` | ✅ |
| 2 | Journal Vouchers (manual) | `journals` | ✅ |
| 2b | — Reversal | — | ⚠️ backend aadha |
| 3 | General Ledger | `general-ledger` | ✅ |
| 4 | Trial Balance | `trial-balance` | ✅ |
| 5 | Multi-Company | `companies` | ✅ (list/add) |
| 6 | Multi-Branch | — | ❌ |
| 7 | Period lock / Year-end | — | ⚠️ backend ready, screen nahi |

### F2 · Cash & Bank
| Cash/Bank Book (via General Ledger) | `general-ledger` | ✅ |
| Payments / Receipts / Contra (voucher) | `journals` | ✅ |
| Bank Reconciliation (matching) | — | ❌ |
| UPI / Card settlement | — | ❌ |

### F3 · Sales / Purchase / Parties
| Sales (retail → orders) | `orders`, `pos` | ✅ |
| Purchase / PO / GRN | `procurement`, `receiving` | ✅ |
| Accounts Receivable | `receivables` | ✅ |
| Accounts Payable | `payables` | ✅ |
| Vendor (suppliers) | `suppliers` | ✅ |
| Customer credit | — | ❌ |

### F4 · Tax
| GST Summary | `gst` | ✅ (⚠️ deploy pending) |
| TDS / TCS | — | ⚠️ backend ready, screen nahi |
| Taxation / Statutory compliance | — | ❌ |

### F5 · Inventory / Assets / Expense
| Daily Expenses | `expenses` | ✅ (⚠️ deploy pending) |
| Fixed Assets | — | ⚠️ backend ready, screen nahi |
| Inventory valuation / COGS | — | ❌ |

### F6 · Payroll / Loan / Interest
| Payroll accounting | `payroll` | ✅ |
| Loan & CC | — | ⚠️ backend ready, screen nahi |
| Interest | — | ❌ |

### F7 · Planning / Profitability
| Branch Profitability | `branch-pnl` | ✅ (⚠️ deploy pending) |
| Budget | — | ⚠️ backend ready, screen nahi |
| Budget-vs-Actual | — | ⚠️ backend ready |
| Cash-flow forecast / Planning / Inter-branch | — | ❌ |

### F8 · Statements & Control
| Profit & Loss | `pnl` | ✅ |
| Balance Sheet | `balance-sheet` | ✅ |
| Finance Dashboard | `finance` | ✅ |
| Audit log | `audit` | ✅ |
| Reconciliation Centre / Document Mgmt | — | ❌ |

---

## Deploy state (important)
- **Live abhi:** HRMS + Retail + Finance core (F1 items 1-5, F3 AR/AP, F8 P&L/BS/Dashboard) — agar finance zip deploy hua.
- **Bana par deploy pending:** Day Book, Expenses, GST, Branch P&L screens + Budget/Loan/TDS/Fixed-Asset backend.
- **Baaki (❌):** niche "To finish" list.

## To finish (honest)
- **F1 gaps:** Reversal button, Periods/Year-end screen, Multi-Branch screen.
- **Screens for ready backends:** TDS, Fixed Assets, Loan, Budget (+budget-vs-actual).
- **Deeper:** Bank reconciliation, UPI/card, customer credit, inventory valuation/COGS, interest, forecast/planning/inter-branch, recon centre, doc mgmt.

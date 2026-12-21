# Sahara Bazaar ERP — Changelog

App: Sahara Bazaar ERP (Enterprise Retail Management System)
Based on: SRS/Technical Blueprint v1.0 (19 Dec 2026)
Versioning: MAJOR.MINOR.PATCH — batched, build only on go-ahead, **not live**.

---

## v1.5.3 — 2026-12-21  (Catalogue/Stock, Sales/Customers, Operations hidden from erp1)
On request, three more RETAIL groups are **removed from erp1 navigation**:
- **Catalogue & Stock** — Products, Inventory, Procurement, Receiving, Suppliers
- **Sales & Customers** — POS, Orders & Delivery, Returns, Customers, Promotions
- **Operations** — Floor & Wastage, Maintenance

- **Frontend only**: `Shell.tsx` RETAIL array trimmed. **Backend, data, routes, migrations untouched** — no data loss; pages still exist, just unlinked.
- **Reversible**: restore the groups in the RETAIL array.
- erp1 sidebar now shows **Dashboard + Reports (Back office)** only. (Finance hidden v1.5.1, HRMS v1.5.2.)

---

## v1.5.2 — 2026-12-21  (HRMS module hidden from erp1)
On request, the **HRMS dropdown is removed from erp1 navigation** — HR Dashboard, MIS Reports, Letters, Employee Master, Recruitment, Joining, Attendance, Roster, Leave, Overtime, Payroll, Advances, Reimbursements, Performance, Tasks, Training, Notices, Disciplinary, Grievance, POSH, Compliance, Contractors, Promotion/Transfer, Exit, Assets, Welfare, Users, Audit and Go-Live Checklist no longer appear in the menu.

- **Frontend only**: `Shell.tsx` HRMS group + dropdown removed.
- **Kept intact**: all HR/payroll backend APIs, tables, employee/attendance/payroll data and Flyway migrations — nothing dropped, no data loss. Page routes still exist (just unlinked).
- **Reversible**: restore the HRMS block in `Shell.tsx` to bring the menu back.
- erp1 now shows the **Retail/Operations** menu only (Finance hidden in v1.5.1, HRMS in v1.5.2).

---

## v1.5.1 — 2026-12-21  (Finance module hidden from erp1)
On request, the **FINANCE dropdown is removed from erp1 navigation** — users no longer see Finance Dashboard, Chart of Accounts, Journals, Day Book, Trial Balance, Periods, Companies, Branches, Receivables, Payables, Expenses, GST, Branch P&L, P&L or Balance Sheet in the menu.

- **Frontend only**: `Shell.tsx` FINANCE group + dropdown removed.
- **Kept intact**: all finance backend APIs, `fin.*` tables, data and Flyway migrations — nothing dropped, no data loss. Page routes still exist (just unlinked).
- **Reversible**: restore the FINANCE block in `Shell.tsx` to bring the menu back exactly as before.

---

## v1.5.0 — 2026-12-21  (Finance F1 complete — Ledger Core & Masters)
All 7 points of Phase F1 finished.

Backend
- **Journal reversal** (`POST /journals/{id}/reverse`): posts a balanced opposite entry linked to the original (reversal-based correction; original stays immutable).
- **Period auto-link**: journals now auto-attach to the financial period covering their posting date, so period lock actually blocks posting into a LOCKED period.
- **Stores/Branches** module (`GET/POST /stores`) for Multi-Branch.
- `AccountResponse` now returns `parentId` (hierarchy).

Frontend (all under FINANCE dropdown)
- **Journal Vouchers**: Reverse button on posted vouchers.
- **Periods / Year-end**: new screen — create periods, Lock / Reopen (period lock).
- **Branches**: new screen — list/add branches (Multi-Branch).
- **Companies**: surfaced under Finance (Multi-Company; books are company-segregated).
- Dropdown expanded: Day Book, Periods, Companies, Branches, Daily Expenses, GST, Branch P&L added.

F1 status: 1 Chart of Accounts ✅ · 2 Journal + reversal ✅ · 3 General Ledger ✅ · 4 Trial Balance ✅ · 5 Multi-Company ✅ · 6 Multi-Branch ✅ · 7 Period lock/Year-end ✅

---

## v1.4.0 — 2026-12-21  (HRMS polish + zero-touch deploy pipeline)
Deploy now runs through GHCR images + Hostinger Docker Manager — no VPS/SSH access needed. Plus HRMS gap-fills.

Infra
- Code in private GitHub repo `saharabazaardhr-wq/sahara-erp`; GitHub Actions builds backend/web-admin/web-portal/caddy images to GHCR on push; VPS runs image-based compose; deploys applied via Hostinger connector. Real JWT secret now injected (was the insecure default) — one-time re-login for everyone.

HRMS
- **Letter Generator**: added an Employee picker that auto-fills name & designation (no manual typing).
- **HR MIS Reports**: added CSV export of the live snapshot.
- **HR Dashboard**: added a today's-attendance bar chart (present/late/on-leave/absent).

Notes
- `next build` passes. Migration V026 (finance registers) is live on the server.

---

## v1.3.2 — 2026-12-21  (Theme polish — Emerald + Gold, refined)
Kept the brand palette (deep green + gold), refined the whole look.

Changed
- **`globals.css`**: richer sidebar gradient + gold active-bar on the selected menu; frosted sticky topbar; softer card shadows with hover lift; gradient primary buttons with disabled state; tonal error/success banners; sticky 2px table headers with subtle zebra hover; refined focus rings, logo/avatar shadows, scrollbar. All class names unchanged — nothing else affected.

Notes
- Frontend-only; `next build` passes. Bundled with the Batch-1 DataTable consistency pass.

---

## v1.3.1 — 2026-12-21  (Batch 1: consistent UI across all modules)
Shared `DataTable` upgraded once → every list screen in the app looks clean and consistent.

Changed
- **`components/DataTable.tsx`**: hides noise columns everywhere (id, companyId, created/updated at/by, version, maker/checker, periodId, idempotency, sourceId/type); formats ISO dates (e.g. "21 Dec 2026"), right-aligns and 2-decimal-formats money/number columns, keeps status chips and shortens stray UUIDs. Column headers drop the trailing "Id" and read as Title Case.

Notes
- Frontend-only; `next build` passes. Next batches: (2) POS Sale screen, (3) Finance → Tally level, (4) B2B e-commerce website.

---

## v1.3.0 — 2026-12-21  (Finance ERP core — ledger engine → statements, under one FINANCE dropdown)
Finance ERP built on the existing double-entry journal engine, all phases grouped under a collapsible **FINANCE** dropdown (like HRMS). Everything interconnects: post any voucher → GL, Trial Balance, P&L, Balance Sheet and Dashboard update automatically.

Added / Changed
- **Backend (read model + reports)**: `JournalLineRepository` (posted-line queries), `FinanceReportsService` + `FinanceReportsController` (`/api/v1/finance/*`): **Dashboard** (cash & bank, AR, AP, income/expense/net MTD), **Trial Balance**, **General Ledger** (opening→running→closing), **Profit & Loss**, **Balance Sheet**, **Receivables**, **Payables** — all computed live from POSTED journals. `V025` already in; no new tables needed for these (reports over journals).
- **Frontend (FINANCE dropdown)**: new screens `/finance` (dashboard), `/coa` (Chart of Accounts), `/journals` (multi-line voucher entry with live Dr=Cr balance check + one-click post, all voucher types), `/general-ledger`, `/trial-balance`, `/pnl`, `/balance-sheet`, `/receivables`, `/payables`. Grouped F1 (Ledger core), F2–F3 (cash/bank/parties), F8 (statements). Finance moved out of Back-office into its own dropdown.

Working now (F1, F2, F3, F8)
- Chart of Accounts, Journal/voucher posting (double-entry, balance-enforced via `fin.post_journal`, open-period check), General Ledger, Trial Balance, P&L, Balance Sheet, AR/AP party balances, Finance Dashboard.

Next batch (need their own tables/logic — not shipped in this drop to keep the live backend safe)
- F4 GST returns (GSTR-1/3B) & TDS/TCS; F5 inventory valuation/COGS auto-posting & expense claims; F6 loan/CC schedules & interest accrual; F7 budget-vs-actual, cash-flow forecasting, branch profitability & inter-branch; bank reconciliation matching.

Notes
- `next build` passes. Backend compiles on the VPS. Blueprint: `docs/FINANCE-ERP-BLUEPRINT.md`.

---

## v1.2.0 — 2026-12-21  (Attendance: GPS + manual · monthly sheet · payroll link)
Make Attendance fully working (date + in/out time, GPS geo-tag + manual), show employee names in history, add a monthly attendance sheet, and connect attendance to payroll salary.

Added / Changed
- **`V025__payroll_attendance_days.sql`**: `hr.payroll_line` += `present_days`, `paid_days`, `month_days`; `hr.attendance` += `latitude`, `longitude`, `geo_address`.
- **Attendance mark**: now accepts **check-in / check-out time + date**, and **GPS geo-tag** (`latitude`/`longitude`, source `GEO`). Manual mark still available. `MarkAttendanceRequest` + `TimeService.mark` extended; `Attendance` entity + `AttendanceRow` carry times & geo.
- **Attendance history**: shows **employee name** (not UUID) + In/Out time, status, source, and a **map** link for geo-marked rows.
- **Monthly Attendance Sheet** (`/attendance-sheet`): employee × day grid (P/L/H/A/LV/WO/HO) with per-employee present-day totals; new backend `GET /attendance/range?from=&to=` + repo range query. Nav added under Phase 2.
- **Attendance → Payroll**: `PayrollService.calculate` now **prorates salary by present days** (present ÷ month days). Safety: if an employee has 0 attendance that month, full salary is paid (never zero by accident). Salary sheet shows **employee name + present/paid/month days** + full breakdown.

Notes
- `next build` passes. Backend compiles on the VPS (new migration V025 runs on deploy).
- Proration is present-day based; paid-leave/week-off weighting can be added later if needed. Statutory rates still CA-verify before filing.

---

## v1.1.0 — 2026-12-21  (Interconnect: Employee/Candidate pickers · KYC approve · fixes)
Make Employee Master + Attendance fully working and interconnect every HRMS module by employee name/code instead of UUIDs.

Added / Changed
- **`components/Pickers.tsx`**: reusable `EmployeePicker` + `CandidatePicker` — type-to-search combobox (by **name, emp code, designation / phone**), stores the id, shared module-level cache. Drop-in replacement for manual ID fields.
- **17 inputs across 16 modules** wired to the pickers (attendance, leave, overtime, roster, advances, reimbursements, payroll, performance, promotions-hr, disciplinary, grievance, exit, assets→welfare, training, welfare, recruitment→candidate, joining→both). No more typing UUIDs.
- **Employee KYC approval**: backend `POST /employees/{id}/verify-kyc` (`HrService.verifyKyc`) + **Approve KYC / Reject** buttons on the digital file; shows ID Verification Status.
- **Digital file UI**: employee fields now render as a wrapped label/value grid inside the card (no more horizontal overflow / content going off-screen).
- **Supplier onboarding**: **Submit / Approve / Hold** buttons on /suppliers (DRAFT→APPROVED, blueprint §4.3) + `suppliersApi.setOnboarding`.

Fixed
- **Create user 500** (`core.app_login`): added `@CreationTimestamp` to `AppLogin.createdAt` — JPA was inserting NULL into a NOT NULL column. New users now save.
- **Company/User 500 → 403**: `GlobalExceptionHandler` now maps `AccessDeniedException` to a clear 403 (was surfacing as a misleading 500); re-login refreshes the token with `admin.manage`/`posh.access`.
- **Sidebar**: HRMS Phase 1–8 under one collapsible **HRMS** dropdown; sidebar scrolls independently so a menu click no longer jumps the view to home.

Notes
- `next build` passes. Backend compiles on the VPS.
- Finance ERP blueprint (38 modules / 8 phases) delivered separately — build starts on "start phase F1".

---

## v1.0.0 — 2026-12-21  (HRMS Phase 8 — RBAC · Audit · Multi-entity · Acceptance → HRMS COMPLETE)
Final phase: hardening and governance. All 8 HRMS phases are now built.

Added / Changed
- **`V024__phase8_rbac_audit.sql`**: grants the admin new `posh.access` + `admin.manage` scopes.
- **backend `admin` package**: `Company`, `AppUser`, `AuditLog` entities + repos; `Roles` (role→scope bundles incl. OWNER, HR_MANAGER, PAYROLL_MANAGER, STORE_MANAGER, CASHIER, POSH_COMMITTEE, AUDITOR…); `AdminService` + `AdminController` (owner-only `admin.manage`) — users (create with role, enable/disable; mirrored into core.app_user for audit FKs), companies (multi-entity create/list), audit-log viewer, and audit writes on sensitive actions.
- **POSH isolation**: POSH endpoints now require `posh.access` (committee-only), not general hr.write.
- **erp-admin**: screens **/users**, **/companies**, **/audit**, **/acceptance** (25-point go-live checklist); nav group **Admin & Security**. `next build` passes (48 routes).

Notes
- **All 8 HRMS phases complete** — 30+ modules across the single HRMS.
- Remaining as later integrations (not blockers): biometric/GPS device, TDS engine, Excel/CSV register exports, full generic maker-checker on every action, backup/restore drill, penetration test before public launch.
- Statutory rates/rules still require CA / labour-law verification before filings.

---

## v0.26.0 — 2026-12-21  (HRMS Phase 7 — HR Dashboard · Letters · Compliance Calendar · MIS)
Built the control & reporting phase.

Added / Changed
- **backend `dashboard` package**: `DashboardService` + `DashboardController` — `GET /hr/dashboard` live summary (headcount, today's present/absent/late/on-leave, open vacancies, pending approvals, compliance RED/AMBER). Added `count*` methods to the Employee / Attendance / Leave / Requisition / Advance / Compliance repos.
- **erp-admin**: **/hr-dashboard** (live KPI cards), **/hr-reports** (MIS snapshot table), **/letters** (client-side generator: offer / appointment / confirmation / relieving / experience, on company letterhead, print / save-as-PDF). Print CSS added. Overview nav now carries these.
- Compliance Calendar (#24) is served by the existing /compliance obligations screen (due dates + Green/Amber/Red).

Notes
- Phase 7 complete (7 of 8). MIS CSV/PDF exports (salary register, muster, PF/ESI) expand later.
- Next: Phase 8 — Roles + Maker-Checker, Audit & Security, Multi-entity, acceptance tests (final).

---

## v0.25.0 — 2026-12-21  (HRMS Phase 6 — Contractor · Promotion/Transfer · Exit & F&F · Assets · Welfare)
Built the employee-lifecycle phase.

Added / Changed
- **`V023__hrms_lifecycle.sql`**: `hr.contractor`, `hr.promotion_transfer`, `hr.exit_record` (incl. gratuity + F&F), `hr.asset`, `hr.welfare`.
- **backend `lifecycle` package**: entities + repos + `LifecycleService` + `LifecycleController` — contractors (add, compliance flags, suspend/end), promotion/transfer (create, approve), exit & F&F (initiate → clearance → settle with auto net = leave encash + gratuity + dues − deductions), assets (issue, return), welfare/recognition (log).
- **erp-admin**: screens **/contractors**, **/promotions-hr**, **/exit**, **/assets**, **/welfare**; nav group **Lifecycle**. `next build` passes (41 routes).

Notes
- Phase 6 complete (6 of 8 phases live-ready). Next: Phase 7 — HR/CEO Dashboard, Letter Generator, Compliance Calendar, MIS Reports.

---

## v0.24.0 — 2026-12-21  (HRMS Phase 5 — Disciplinary · Grievance · POSH · Legal Compliance)
Built the compliance & governance phase.

Added / Changed
- **`V022__hrms_compliance.sql`**: `hr.disciplinary_case`, `hr.grievance`, `hr.posh_case` (confidential), `hr.compliance_obligation` (legal calendar + registers tracking, Green/Amber/Red).
- **backend `compliance` package**: entities + repos + `ComplianceService` + `ComplianceController` — disciplinary (open → show-cause → inquiry → close), grievance (log incl. anonymous/confidential → in-progress → resolve), POSH (register → inquiry → complete → close), compliance obligations (add → status).
- **erp-admin**: screens **/disciplinary**, **/grievance**, **/posh**, **/compliance**; nav group **Compliance**. `next build` passes (36 routes).

Notes
- POSH is confidential: endpoints gated to hr.write for now; a dedicated POSH-committee role + strict isolation comes with Phase 8 RBAC.
- Legal applicability, thresholds and due dates must be confirmed with a CA / labour-law professional — this tracks obligations, it is not legal advice.
- Next: Phase 6 — Contractor, Promotion/Transfer, Exit & F&F, Gratuity, Assets, Welfare.

---

## v0.23.0 — 2026-12-21  (HRMS Phase 4 — Performance · Tasks · Training · Communication)
Built the people-operations phase.

Added / Changed
- **`V021__hrms_people_ops.sql`**: `hr.kpi_review`, `hr.hr_task`, `hr.training`, `hr.communication`.
- **backend `people` package**: entities + repos + `PeopleService` + `PeopleController` — KPI reviews (create, finalize), staff tasks (create, done/cancel), training (assign, complete), notices/circulars (publish, list).
- **erp-admin**: screens **/performance**, **/staff-tasks**, **/training**, **/notices**; nav group **People Ops**. `next build` passes (32 routes).

Notes
- Phase 4 complete. Next: Phase 5 — Disciplinary, Grievance, POSH & Safety, Legal Compliance, Registers.

---

## v0.22.0 — 2026-12-20  (HRMS Phase 3 — Payroll · PF/ESI · Advances · Reimbursement)
Built payroll processing with a configurable statutory engine, plus advances and reimbursements.

Added / Changed
- **`V020__hrms_payroll_benefits.sql`**: `hr.salary_structure`, `hr.statutory_config` (effective-date, seeded PF 12% / ESI 0.75% / ceilings — configurable, NOT hardcoded), `hr.staff_advance`, `hr.reimbursement`; payroll_line breakdown columns (basic, allowances, pf, esi, PT, advance recovery).
- **backend `payroll` package**: entities + repos; `PayrollService` (salary structures, run create → **calculate** gross/PF/ESI/PT/net per employee, view lines, approve, mark paid) + `BenefitsService` (advances: request/approve/recover; reimbursements: submit/approve/pay); `PayrollController` + `BenefitsController`.
- **erp-admin**: **/payroll** (salary structures + statutory view + runs + lines), **/advances**, **/reimbursements**; nav group **Payroll**. `next build` passes (28 routes).

Notes
- GL posting of payroll to finance journals is a later integration; runs go DRAFT → CALCULATED → APPROVED → PAID.
- Statutory rates are seeded defaults — **have a CA verify** before using payroll output for filings.
- Next: Phase 4 — Performance/KPI, Tasks, Training, Communication.

---

## v0.21.0 — 2026-12-20  (HRMS Phase 2 — Attendance · Roster · Leave · Overtime)
Built the time & attendance phase on the existing V012 tables, plus leave balances.

Added / Changed
- **`V019__hrms_leave_balance.sql`**: `hr.leave_balance` (per employee / type / year).
- **backend hr module**: new entities `ShiftRoster`, `LeaveApplication`, `Overtime`, `LeaveBalance` + repos; `TimeService` + `TimeController` + `TimeDtos`. Endpoints: attendance list + manual mark/regularize (late, half-day, statuses); roster list + assign; leave apply / approve-reject (auto-updates balance) / balance view; overtime log + approve-reject (separate approval).
- **erp-admin**: new screens **/attendance**, **/roster**, **/leave**, **/overtime**; nav group **Time & Attendance**; HR item renamed to Employee Master. `next build` passes (25 routes).

Notes
- Phase 2 complete. Biometric/GPS device integration is an external-integration item (§30) for later; manual + web marking is live now.
- Next: Phase 3 — Payroll, PF/ESI, Advances, Reimbursement.

---

## v0.20.0 — 2026-12-20  (HRMS Phase 1 complete — Recruitment + Joining)
Finished Phase 1 of the HRMS: the hiring pipeline and onboarding.

Added / Changed
- **`V018__hrms_recruitment_joining.sql`**: `hr.job_requisition`, `hr.candidate`, `hr.job_offer`, `hr.joining` (onboarding checklist).
- **backend `recruitment` package**: entities + repos + `RecruitmentService` + `RecruitmentController` — requisitions (raise/approve), candidate pipeline (add, shortlist/select/reject), offers (create, send/accept), joinings (start, checklist toggles, complete/cancel). Uses HR scopes.
- **erp-admin**: new **/recruitment** (Requisitions · Candidates · Offers tabs) and **/joining** (checklist) screens; nav group renamed **People (HRMS)** with HR, Recruitment, Joining. `next build` passes (21 routes).

Notes
- Phase 1 (Employee foundation) now complete: Employee Master, Documents, Recruitment, Joining.
- Next: Phase 2 — Attendance, Shift & Roster, Leave, Overtime.

---

## v0.19.0 — 2026-12-20  (Staff login + CORS — app usable end-to-end)
Made the live app actually usable: browser → API was blocked (no CORS) and the API needed a login that didn't exist. Added both.

Added / Changed
- **backend CORS** (`SecurityConfig`): allow the admin & customer origins (erp1 / order / www / root + localhost) so the browser can call `api.saharabazaar.co.in`. Fixes "Failed to fetch".
- **Self-contained staff login** (replaces the external-IdP dependency): `POST /api/v1/auth/login` (username+password → HS256 JWT with the right scopes & company). New `auth` package (`AppLogin`, repo, `AuthService`, `AuthController`, DTOs); `JwtDecoder` + `PasswordEncoder` beans; `JWT_SECRET` wired through compose + `application.yml`.
- **`V017__auth_login.sql`**: seeds the company + 2 branches, mirrors the admin into `core.app_user` (audit FKs), and creates `core.app_login` with an **admin** user holding all 40 scopes.
- **erp-admin**: real **sign-in screen** (gate in `Shell`) — no token → login; signed in → app with user + Sign out. `authApi.login` added. Dev-token box removed. `next build` passes.

Notes
- Initial login: **admin** / (password shared privately at go-live). Change-password UI is a later item.
- Backend compiles at deploy on the VPS; migrations are additive/idempotent.

---

## v0.18.0 — 2026-12-20  (HRMS Phase 1 — Employee Master, built NOT live)
Began expanding the basic HR module into the full 30-module enterprise HRMS from the HR & Attendance blueprint. **Built & ready in the workspace only — not deployed; go-live is gated on Mohit's confirmation.**

Added / Changed
- **backend `V016__hrms_employee_master.sql`**: employee master expanded to the full digital file (personal, employment, bank & statutory fields per blueprint §3.A–C); new `hr.employee_document` table (digital employee file with expiry + verification, §3.D/§19). Additive only — safe on the live DB.
- **backend hr module**: `Employee` entity expanded (26 new fields); new `EmployeeDocument` entity + repository; `HrDtos` adds `EmployeeDetailResponse`, `CreateDocumentRequest`, `DocumentResponse` and a fuller `CreateEmployeeRequest`; `HrService` + `HrController` add `GET /employees/{id}`, document list/add, and `POST /documents/{id}/verify`.
- **erp-admin `/hr`** rebuilt into **Employee Master**: new-employee digital file form (Personal · Employment · Bank & Statutory), employee list with View-file / check-in / check-out, and a document panel (add + verify). Shared `DataTable` reused. `next build` passes.
- **`docs/HRMS-BUILD-PLAN.md`**: full 30-module → 8-phase build roadmap mapped onto the live stack.

Notes
- Phase 1 scope delivered: **Employee Master + Staff Documents**. Recruitment & Joining are next in Phase 1.
- Backend compiles at deploy time on the VPS (local Maven is blocked here); nothing is live until confirmed.

---

## v0.17.0 — 2026-12-20  (MOBILE APPS — iPhone + Android build-ready)
Made both Flutter apps ready to build for iPhone and Android via a no-Mac cloud pipeline, with the brand theme applied.

Added / Changed
- **customer-app + delivery-app → 0.14.0+2**: brand theme in `main.dart` (deep-green seed, green app bar, rounded filled buttons, app background) for a consistent professional look.
- **`codemagic.yaml`** (repo root): four cloud-build workflows — Customer/Delivery × Android/iOS. iOS builds on Codemagic's Macs (no Mac needed); Android produces APK/AAB. `flutter create --org in.saharabazaar` sets bundle IDs; iOS builds `--no-codesign` until Apple signing is added.
- **`apps/MOBILE-BUILD.md`**: full build + publish guide (Google Play $25 once; Apple Developer $99/yr; Codemagic connect, signing, TestFlight/App Store steps).

Notes
- Both apps are **iPhone- and Android-build-ready**. The one remaining requirement to publish to iPhone is an **Apple Developer account** ($99/yr) — the pipeline + signing can be finished as soon as it exists.
- Full screen-by-screen mobile redesign + final app icons: next pass.
- Apps point at the backend (VPS) once it's live; API URL is set in each app's Settings.

---

## v0.16.0 — 2026-12-20  (PROFESSIONAL UI — applied to the real admin app)
Replaced the plain admin UI with a professional, on-brand design (deep green + gold), applied across the real Next.js app — not a mockup.

Added / Changed
- **erp-admin → 0.13.0**: new design system in `globals.css` (brand palette, polished sidebar with grouped nav + icons, sticky topbar with search / branch switcher / user, refined cards, tables, pills, forms, KPI + panel components; responsive).
- **Shell.tsx** rebuilt: branded sidebar (Overview · Catalogue & Stock · Sales & Customers · Back office) and a real topbar; dev-token control kept but tucked into the bar (temporary until Cognito login UI).
- **Dashboard (`page.tsx`)** rebuilt: live KPI cards (Products, Suppliers, Open POs, Live promotions — real counts via the API), Recent journals table, and Quick actions. Graceful empty/offline state.
- All existing module screens (products, inventory, procurement, receiving, promotions, suppliers, finance, reports) inherit the new look automatically through shared classes.
- Verified: `next build` (static export) passes; real app rendered with sample data shows the professional design.

Pending (designed, not yet built as real screens)
- POS back-office, CRM & Loyalty, HR & Payroll pages (high-fidelity designs delivered; to be coded next).
- order-portal + the two Flutter apps to be restyled to match.
- Logo swap (awaiting the user's logo) and any colour change.

---

## v0.15.0 — 2026-12-20  (ONE-SERVER VPS STACK — deploy-ready)
Single-VPS stack so the whole suite runs in one place on a Hostinger KVM (Ubuntu + Docker), one command to go live. Chosen after the AWS account proved org-restricted (CodeBuild blocked) + Free Plan.

Added
- **`deploy/vps/docker-compose.yml`** — the whole stack on one server: PostgreSQL 16 (one DB server, a database per business), Redis 7 (password), Spring Boot backend, both websites, and Caddy (automatic Let's Encrypt SSL). Named volumes for Postgres/Redis/Caddy so data survives restarts.
- **`deploy/vps/Caddyfile`** — subdomain routing with auto-HTTPS: `api.` → backend, `erp.` → admin site, `order.` → portal; commented templates for future businesses (pg/hotel/…).
- **`deploy/vps/postgres/init/01-databases.sql`** — one-DB-per-business pattern (serp live; others documented, added as each app comes online).
- **`deploy/vps/deploy.sh`** — one-command deploy: generates strong secrets into `.env`, builds images, starts the stack; backend runs Flyway V001–V015 on first boot.
- **`deploy/vps/.env.example`**, **`deploy/vps/README.md`** — config template + go-live/runbook notes.
- **erp-admin** + **order-portal**: `Dockerfile` (static export → nginx), `nginx.conf` (SPA fallback + asset caching), `.dockerignore`.

Notes
- Staff login reuses the **AWS Cognito** pool created in v0.14.x — it's a standalone identity service and works regardless of where the backend runs, so no new identity provider needed.
- The VPS builds the backend image itself (it can reach Maven Central), sidestepping the earlier build-transfer blockers.
- Waiting on VPS purchase (KVM 4, Mumbai, 1-year) to run the deploy.

---

## v0.14.0 — 2026-12-20  (GO-LIVE KIT, AWS — still not deployed by us)
AWS deployment package so the ERP can go live on a **fresh, isolated** stack. Nothing existing is touched; the ERP gets its own new database.

Added
- **`GO-LIVE-RUNBOOK.md`** (root): end-to-end runbook — architecture, prerequisites, provisioning, backup-first rule, build/migrate, web deploy, DNS/TLS/OIDC, parallel run, cutover, rollback, and a cost estimate.
- **`infra/aws/terraform/`** — apply-ready IaC: dedicated VPC (2 public + 2 private subnets, NAT), **RDS PostgreSQL 16** (private, encrypted, 7-day snapshots, deletion protection), ElastiCache Redis 7 (encrypted, auth token), ECR, ECS Fargate + ALB (HTTPS, health `/actuator/health`), S3 + CloudFront for both Next apps (OAC-locked buckets, SPA fallback), ACM certs (regional + us-east-1), Secrets Manager (DB + Redis passwords generated, never in code/state). All sizing via variables; `terraform.tfvars.example` provided.
- **`infra/aws/scripts/`** — `01_backup` (RDS snapshot), `02_build_push_backend` (docker→ECR→ECS roll), `03_migrate` (Flyway V001–V015 on the new DB via first boot), `04_deploy_web` (static-export + S3 sync + CloudFront invalidation), `05_smoke` (health/endpoint checks), `99_rollback` (scale-to-0 / snapshot restore), `_common` (reads Terraform outputs — no hard-coded IDs).
- **`infra/aws/env/`** — `web.prod.env.example` (`NEXT_PUBLIC_ERP_API_URL`) and `backend.prod.env.example` (reference; ECS injects the real values).

Changed
- **erp-admin** `next.config.mjs` → `0.11.0`: added `STATIC_EXPORT=1` toggle (output: 'export', unoptimized images, trailingSlash) for S3/CloudFront; dev rewrite proxy unchanged when the toggle is off.
- **order-portal** `next.config.mjs` → `0.13.0`: same static-export toggle.

Verified
- Both Next apps build cleanly in static-export mode (`erp-admin` 10 routes, `order-portal` /, /cart) with an absolute API base — `out/` generated.

Notes
- Terraform is **not** applied from this workspace (no AWS access here, by design). You run `terraform init && apply` on a machine signed in to your AWS account. `plan` should show **only creates**.
- Staff login needs an OIDC issuer (AWS Cognito / Keycloak / Auth0) — set `oidc_issuer_uri`. This is the one external decision left.

---

## v0.13.0 — 2026-12-20  (CODING-READY, not deployed)
Flutter apps — customer app and delivery/rider app — wired to the Orders/Delivery API.

Added
- **Customer app** (`apps/customer-app`, Flutter): session/config, REST client, models; screens — Catalogue (browse + add to cart), Cart (adjust + **place order** → `POST /api/v1/orders`, reserves stock), Track (order status timeline PLACED→…→DELIVERED). Settings dialog for API URL / token / store id.
- **Delivery app** (`apps/delivery-app`, Flutter): session/config, REST client, model; Deliveries screen listing the rider's assignments (`GET /deliveries?mine=true`) with one-tap advance PICKED_UP → EN_ROUTE → DELIVERED (`POST /deliveries/{id}/status`). Settings dialog.
- Per-app README with Flutter build steps; pubspecs trimmed to `http` for a clean, dependency-light build.

Notes
- Flutter apps are **not compiled in the build workspace** (no Flutter SDK here). Code is standard Flutter 3 / Dart 3; run `flutter create .` then `flutter pub get` / `flutter run` on a dev machine or CI. Run `flutter create .` first to generate the android/ios/web platform folders.
- Push notifications, maps/geolocation, and secure token storage are follow-ups.

Milestone: **all five apps of the confirmed stack now exist** — Spring Boot backend (15 migrations, 15 domain packages, 20 controllers), Next.js ERP-admin (9 screens), Next.js order portal, and the two Flutter apps.

---

## v0.12.0 — 2026-12-20  (CODING-READY, not deployed)
Orders module (DB V015 + backend) and portal checkout wired to it — the Phase-2 order lifecycle.

Added
- **V015 migration** (`ord` schema): customer_order, order_line (DB-generated line_net), delivery. Verified: all 15 migrations apply clean; reservation model checked (receipt 100 − reserve 30 → available-to-sell 70).
- **Orders backend** (`in.saharabazaar.erp.orders`): CustomerOrder + OrderLine + Delivery entities, repos, DTOs.
  - OrderService: **create → reserves stock** (RESERVE movements into RESERVED status, so available-to-sell drops without touching SELLABLE); pick/pack; **dispatch → SALE (−SELLABLE) + UNRESERVE (−RESERVED)** and creates the delivery; cancel → releases the reservation. All via the immutable ledger (§8.4).
  - DeliveryService: rider assignments + status (PICKED_UP → EN_ROUTE → DELIVERED; DELIVERED also closes the order). Powers the delivery app.
  - Controllers: `/api/v1/orders` (+ pick/pack/dispatch/cancel/assign-rider), `/api/v1/deliveries` (rider list + status).
- **Order portal checkout wired**: cart "Place order" → `POST /api/v1/orders` (reserves stock); shows order number + status. Build verified (`/`, `/cart`).

Status: **15 migrations, 15 backend domain packages, 20 controllers.** The portal now creates real, stock-reserving orders.

Notes: delivery address capture (jsonb), substitutions and marketplace settlement remain follow-ups. Backend build caveat unchanged (Maven Central not allowlisted here); migrations fully verified on PostgreSQL 16.

---

## v0.11.0 — 2026-12-20  (CODING-READY, not deployed)
Order Portal (Next.js) — customer-facing catalogue browse + cart.

Added
- Portal app: header nav, global styles, `next.config` API proxy, token + API + cart libs.
- **Catalogue** (`/`): product browse + search, add-to-cart (reads `/api/v1/products`).
- **Cart** (`/cart`): review, adjust quantities, total; "Place order" captures the cart client-side.

Verified
- `npm install` + `npm run build` pass: routes `/` and `/cart` compile clean.

Known gap (by design)
- Server-side order creation, stock reservation and dispatch are **not wired** — they need the Phase-2 **Orders service** (Blueprint §4.17), which is not in the V001–V014 schema. Next natural step: add an Orders module (new migration V015 + orders API) so the portal and the Flutter customer/delivery apps have a real order lifecycle to call.

---

## v0.10.0 — 2026-12-20  (CODING-READY, not deployed)
ERP-admin frontend phase 2 (Next.js) — procurement, receiving, promotions, finance, reports screens.

Added
- Extended the typed API client: purchase orders, goods receipts, promotions, accounts, journals, reports.
- **Procurement** (`/procurement`): PO list + quick single-line create → `POST /api/v1/purchase-orders`, approve action.
- **Receiving / GRN** (`/receiving`): GRN list + quick create, **post-to-stock** action → `POST /goods-receipts/{id}/post`.
- **Promotions** (`/promotions`): list + create (type picker, start time) + activate.
- **Finance** (`/finance`): chart-of-accounts list + create; quick **balanced Dr/Cr journal** create + post (DB enforces debit=credit on post).
- **Reports** (`/reports`): one-click daily sales / supplier ageing / near-expiry tables over the rpt.* views.
- Sidebar nav expanded to all nine sections.

Verified
- `npm run build` passes: **all 10 routes compile and type-check clean**.

Next: order portal screens, then the Flutter customer + delivery apps; plus the remaining admin screens (POS back-office, CRM/loyalty, HR, maintenance dashboards).

---

## v0.9.0 — 2026-12-20  (CODING-READY, not deployed)
ERP-admin frontend phase 1 (Next.js) — first modules wired end-to-end DB → API → UI.

Added
- App shell with sidebar nav + a dev bearer-token bar (production auth is the OIDC flow, §9); global styles; dashboard.
- Typed API client extended (products, suppliers, inventory) with bearer token + idempotency-key on writes.
- **Catalogue screen** (`/products`): searchable product list + create form → `POST /api/v1/products`.
- **Suppliers screen** (`/suppliers`): searchable list + create form → `POST /api/v1/suppliers`.
- **Inventory screen** (`/inventory`): availability lookup → `GET /api/v1/inventory/availability` (ledger-backed).
- `next.config` already proxies `/api/v1/*` to the Spring Boot backend for local dev.

Verified
- **`npm install` + `npm run build` succeed** in the build workspace (Node 22): all 5 routes compile and TypeScript type-checks clean. (The frontend builds here because npm is on the sandbox allowlist, unlike Maven Central.)

Changed
- Bumped Next.js 14.2.15 → **14.2.35** (patched) in erp-admin and order-portal per the 2025-12-11 security advisory.

Next: more admin screens (procurement, GRN, POS back-office, promotions, finance, dashboards), then order portal and the Flutter apps.

---

## v0.8.0 — 2026-12-20  (CODING-READY, not deployed)
Backend domain modules 11–14: Ops (floor + wastage), HR, Maintenance, Analytics — **all 18 blueprint functional areas now have a REST API.**

Added
- **Ops module** (`in.saharabazaar.erp.ops`): FloorTask (lifecycle OPEN→ACCEPTED→IN_PROGRESS→COMPLETED→VERIFIED/CANCELLED) with assign + action endpoints; Wastage + lines (reason-coded) whose **post** removes wasted qty from stock as a negative WASTAGE movement (resolves product base-UOM). Controllers `/api/v1/tasks`, `/api/v1/wastage`. (§4.11, §4.13)
- **HR module** (`in.saharabazaar.erp.hr`): Employee master + Attendance (check-in/check-out, one row per employee per business date). Controllers `/api/v1/employees`, `/api/v1/attendance`. Restricted to HR scopes. (§4.15)
- **Maintenance module** (`in.saharabazaar.erp.maintenance`): Equipment asset register, BreakdownTicket (raise → flips equipment to BREAKDOWN; resolve → back to OPERATIONAL), Incident register. Controllers `/api/v1/equipment`, `/api/v1/breakdown-tickets`, `/api/v1/incidents`. (§4.16)
- **Analytics module** (`in.saharabazaar.erp.analytics`): read-only reports over the rpt.* views (daily sales, category margin, supplier ageing, near-expiry) via JdbcTemplate; AnomalyEvent list + review workflow. Controllers `/api/v1/reports/*`, `/api/v1/anomalies`. (§4.18, §13)

Status: **backend REST API now spans all 14 domain packages / 18 functional modules** — catalogue, suppliers, procurement, receiving, inventory, pricing, pos, crm/loyalty, returns, finance, ops, hr, maintenance, analytics.

Notes
- Follow-up hooks remain within some modules (checklists, PM schedules, gate entry, payroll run, bank rec, GST registers, promotion-apply-at-checkout, 3-way match roll-up). Frontend (ERP-admin screens, order portal, Flutter apps) is the next major phase.
- Build caveat unchanged (Maven Central not allowlisted here); DB migrations unchanged and verified.

---

## v0.7.0 — 2026-12-20  (CODING-READY, not deployed)
Backend domain modules 8–10: CRM/Loyalty, Returns, and Finance/GL.

Added
- **CRM / Loyalty module** (`in.saharabazaar.erp.crm`): Customer (consent, anonymisable), LoyaltyAccount (trigger-maintained balance, read-only to ORM) + LoyaltyLedger (append-only earn/redeem). CustomerService (create with mobile-dedupe, consent capture), LoyaltyService (getOrCreateAccount, **earn/redeem** writing the ledger with balance re-read via EntityManager.refresh, redeem guards against insufficient points). Controllers: `/api/v1/customers`, `/api/v1/customers/{id}/loyalty` (balance/earn/redeem). (§4.10)
- **Returns module** (`in.saharabazaar.erp.returns`): SaleReturn + lines, repo (RET doc-number), service (create vs original invoice or authorized exception; **process** routes returned stock by disposition — SELLABLE/QUARANTINE become positive SALE_RETURN movements in the ledger, SUPPLIER_RETURN/WRITE_OFF add none), controller `/api/v1/sale-returns` + `/{id}/process`. (§4.9)
- **Finance / GL module** (`in.saharabazaar.erp.finance`): Account (chart of accounts) + Journal + JournalLine. AccountService (create/list, code uniqueness), JournalService (create draft with lines + JV doc-number; **post via the DB function `fin.post_journal`** which enforces debit=credit balance and the open-period rule — unbalanced/locked journals roll back). Controllers: `/api/v1/accounts`, `/api/v1/journals` + `/{id}/post`. (§4.14)

Status: backend now covers 10 domain modules — catalogue, suppliers, procurement, receiving, inventory, pricing, pos, crm/loyalty, returns, finance.

Notes
- Complaints/service tickets, bank reconciliation, GST registers, fixed-asset depreciation remain for later finance/CRM increments.
- Build caveat unchanged (Maven Central not allowlisted here); DB migrations unchanged and verified.

---

## v0.6.0 — 2026-12-20  (CODING-READY, not deployed)
Backend domain modules 6 & 7: Pricing/Promotions (engine core) and POS checkout (posts sales into stock).

Added
- **Pricing module** (`in.saharabazaar.erp.pricing`, maps price.promotion[_condition|_reward]): Promotion header + Condition + Reward entities (create-with-children), repository (code uniqueness, `findActive` in-window by stacking priority), DTOs, PromotionService (create, activate/approve, pause, list, list-active-at-instant), PromotionController (`/api/v1/promotions`, `/active`, `/{id}/activate`, `/{id}/pause`). (§4.8)
- **POS module** (`in.saharabazaar.erp.pos`, maps pos.sale[_line|_tender]): Sale + SaleLine + SaleTender entities, repository (`findByTransactionUuid` idempotent guard, store-scoped `nextInvoiceNo`), create-sale + response DTOs, SaleService.checkout — computes gross/discount/tax/net/payable, **validates split tenders sum to payable**, allocates invoice number, is **idempotent on transaction_uuid** (resynced offline bill returns prior sale, §11.1), and posts each sold line as a negative SELLABLE movement into the inventory ledger; SaleController (`POST /api/v1/sales`, `GET /{id}`). (§4.7, §11.1)

Notes
- Promotion engine evaluation (applying offers at checkout, stacking/exclusions) and cashier shift open/close are follow-up hooks; coupons/margin-rule/simulation/price-label tables remain for a later pricing increment.
- Build caveat unchanged (Maven Central not allowlisted here); DB migrations unchanged and verified.

---

## v0.5.0 — 2026-12-20  (CODING-READY, not deployed)
Backend domain modules 4 & 5: Inventory (stock ledger + availability) and Receiving (GRN posting into stock).

Added
- **Inventory module** (`in.saharabazaar.erp.inventory`, maps inv.*): StockStatus enum (→ PG `inv.stock_status`), StockMovement entity (append-only ledger; INSERT-only, DB blocks UPDATE/DELETE and maintains the balance projection), StockMovementRepository with availability query over `inv.v_available_to_sell`, AvailabilityResponse DTO, InventoryService (`availability`, `postReceipt`, generic signed `post`), InventoryController (`GET /api/v1/inventory/availability`). (§4.6, §8.4)
- **Receiving / GRN module** (`in.saharabazaar.erp.receiving`, maps proc.goods_receipt[_line]): GoodsReceipt + GoodsReceiptLine entities (received/accepted/rejected/short/excess, batch/mfg/expiry, temp, PPV rates), repository (GRN doc-number via `core.next_document_no`), create-with-lines + response DTOs, GoodsReceiptService (create; **post** → accepted qty becomes a SELLABLE stock movement, rejected qty a QUARANTINE movement, via InventoryService; idempotent on status), GoodsReceiptController (`/api/v1/goods-receipts` + `/{id}/post`). (§4.5)
- GRN → inventory wiring demonstrates the cross-module posting pattern (service calls service; all stock change flows through the immutable ledger).

Notes
- received_qty roll-up on PO lines and full 3-way match are flagged as a follow-up hook in GoodsReceiptService.
- Build caveat unchanged (Maven Central not allowlisted here); DB migrations unchanged and verified.

---

## v0.4.0 — 2026-12-20  (CODING-READY, not deployed)
Backend domain modules 2 & 3 on the catalogue pattern: Suppliers and Procurement (PO).

Added
- **Suppliers module** (`in.saharabazaar.erp.suppliers`, maps proc.supplier): Supplier entity → SupplierRepository (company-scoped search, code + GSTIN duplicate guards) → DTOs (SupplierResponse, CreateSupplierRequest) → SupplierService (create, list, get, onboarding-status workflow DRAFT→APPROVED/HOLD/BLOCKED, soft-deactivate) → SupplierController (`/api/v1/suppliers`, scoped @PreAuthorize incl. suppliers.approve). (§4.3)
- **Procurement module** (`in.saharabazaar.erp.procurement`, maps proc.purchase_order[_line]): PurchaseOrder + PurchaseOrderLine entities (DB-generated line_total read-only), PurchaseOrderRepository (search + `nextDocumentNo` via DB function `core.next_document_no`), DTOs (CreatePurchaseOrderRequest with lines, PurchaseOrderResponse), PurchaseOrderService (create-with-lines + atomic PO number allocation + status lifecycle DRAFT→…→CLOSED/CANCELLED, approve guard), PurchaseOrderController (`/api/v1/purchase-orders`, Idempotency-Key on create, approve + status endpoints). (§4.4, §5.1, §9)
- Shared `common/JwtClaims` helper (tenant company_id + actor from JWT), reused across controllers.

Notes
- Same build caveat as v0.3.0: backend not compiled in the build workspace (Maven Central not allowlisted). Code follows the compiled-clean catalogue pattern; compiles where Maven Central is reachable. DB migrations unchanged and still verified.

---

## v0.3.0 — 2026-12-20  (CODING-READY, not deployed)
Adopted the confirmed technology stack and stood up the full-stack monorepo + backend skeleton.

Stack adopted
- ERP Web Admin: Next.js + React · Order Portal: Next.js · Customer App: Flutter · Delivery App: Flutter · Backend: Java 21 + Spring Boot 3 · DB: PostgreSQL · Cache: Redis · API: REST · Cloud: AWS · Code: GitHub · Testing: Playwright + JUnit.

Added
- Monorepo layout: `backend/`, `apps/{erp-admin,order-portal,customer-app,delivery-app}`, `infra/`, `docs/`, `.github/workflows/`.
- **Migrations relocated** to `backend/src/main/resources/db/migration/` (the V001–V014 files; naming already Flyway-compatible — no SQL change except the note below). Flyway runs them on backend startup.
- **Backend Spring Boot skeleton**: `pom.xml` (web, data-jpa, validation, security + oauth2-resource-server, data-redis, flyway, postgresql, actuator, springdoc, lombok, testcontainers), `application.yml` (env-driven Postgres/Redis/OIDC; `ddl-auto=none` — Flyway owns schema; UTC), `ErpApplication`.
- **Shared layers**: `common/` (BaseEntity with UUID + audit + @Version, MasterStatus enum mapped to PG `core.master_status`, ApiErrorResponse envelope, GlobalExceptionHandler, PageResponse, NotFoundException); `config/` (SecurityConfig — stateless JWT resource server + method security; OpenApiConfig).
- **Catalogue module (reference vertical slice)**: Product entity → ProductRepository (company-scoped search) → DTOs (ProductResponse, CreateProductRequest) → ProductService (create/list/get/soft-deactivate, SKU-uniqueness) → ProductController (`/api/v1/products`, scoped @PreAuthorize, idempotent writes). Sample JUnit test.
- **Frontends scaffolded**: erp-admin (Next.js app router, typed API client with bearer + idempotency-key, module shell), order-portal (Next.js), customer-app & delivery-app (Flutter pubspec + main.dart).
- **Infra**: `docker-compose.yml` (local Postgres 16 + Redis 7), backend multi-stage `Dockerfile`, `.env.example`, AWS target architecture (`infra/README.md`).
- **CI**: GitHub Actions — backend `mvn verify` against Postgres service, Next.js build + Playwright. `docs/architecture.md`, root README, `.gitignore`.

Changed
- V001 `core.set_updated_at` trigger no longer bumps `version` — the ORM (JPA `@Version`) owns the optimistic-lock token (avoids double-increment). Re-applied & re-verified all 14 migrations clean.

Not done / notes
- Backend NOT compiled in the build workspace: Maven Central (`repo.maven.apache.org`) is not on this sandbox's network allowlist (npm/pip/GitHub are). Code is standard Spring Boot and compiles where Maven Central is reachable (local/CI). DB migrations remain fully verified on PostgreSQL 16.
- Flutter apps need the Flutter SDK (absent here) to build.

---

## v0.2.0 — 2026-12-19  (CODING-READY, not deployed)
Completed the full functional database layer — all 18 blueprint modules now have schema (V007–V014 added to the v0.1.0 spine).

Added
- **V007 Pricing & Promotions** — `price` schema: promotion engine (percent/fixed/multibuy/bundle/qty-break/coupon/loyalty-redeem) with conditions + rewards + qty-break tiers, store applicability, stacking priority & exclusivity, coupons, margin floor / discount cap rules, promotion simulation, shelf price labels with auto-expire. (§4.8)
- **V008 POS & Checkout** — `pos` schema: terminal register, cashier shift (float / paid-in-out / close / expected-vs-counted / variance), sale + lines + split tenders (idempotent payment capture), applied-promotion explainability, manager override log (discount/void/refund/price-override/no-sale/cancel/below-floor), offline encrypted queue with idempotent replay resolver + exception state, per-terminal sequence + globally unique transaction UUID + catalog snapshot. (§4.7, §11.1)
- **V009 Returns, CRM & Loyalty** — `crm` + `svc`: customer (consent, anonymisable, masked PII), segments, consent events, loyalty account + signed points ledger (earn/redeem/expiry/reversal/adjustment, balance auto-maintained), POS sale return + lines with disposition routing, customer-service complaint tickets + events. FK pos.sale.customer_id wired here. (§4.9, §4.10)
- **V010 Floor, Perishable & Wastage** — `ops` schema: floor tasks (+evidence, supervisor verify), shelf OOS alerts, checklists + runs + items, cold-chain temperature log, near-expiry markdown with approval, reason-coded wastage (known vs unexplained shrinkage), disposal evidence, shrinkage investigation cases. (§4.11–4.13)
- **V011 Finance & Accounting** — `fin` schema: chart of accounts, cost centres, periods, double-entry journal + lines (balance enforced by `fin.post_journal`, exactly-one-side check), voucher types, subledger tags, posting rules, bank accounts + statement import + reconciliation, GST input/output registers, fixed assets + depreciation, period lock. **CA sign-off pending** for GST/revenue treatment (§8.5). (§4.14)
- **V012 HR, Attendance & Workforce** — `hr` schema: employee master (restricted), shift roster, attendance (device/manual/import), leave, overtime, payroll run + lines (restricted; posts approved journals to fin). (§4.15)
- **V013 Maintenance, Housekeeping & Security** — `mnt` schema: equipment asset register, preventive-maintenance schedule, breakdown tickets (vendor/cost/downtime/closure), gate entry (vehicle→PO/GRN), incident register (role-restricted evidence). (§4.16)
- **V014 MIS, Analytics & Anomaly** — `rpt` schema: views for daily sales, category margin, stock-on-hand, near-expiry horizons, supplier ageing; demand_forecast table (confidence + human override + data-as-of); anomaly_event table (refunds/voids/below-floor/adjustment/cash-variance) + feeder views. AI/forecast outputs are advisory — no autonomous posting/approval/price change (§4.18). (§4.18, §13)

Verified (local PostgreSQL 16)
- All 14 migrations apply clean in order (ON_ERROR_STOP).
- POS: split tender 500=500; offline idempotent resolver (SYNCED/NEW); per-terminal sequence uniqueness; duplicate payment-capture blocked.
- Finance: balanced journal posts; unbalanced journal rejected; debit-and-credit-on-same-line rejected.
- Loyalty: earn 100 − redeem 30 → balance 70 (ledger-driven projection).

---

## v0.1.0 — 2026-12-19  (CODING-READY, not deployed)
Foundation + Procure-to-Pay & Inventory spine (database layer).

Added
- Project scaffold: `db/migrations`, `db/seed`, `api`, `web`, `docs`; README module index; versioning scheme.
- **V001 Foundation** — `core` + `audit` schemas: company, store, warehouse, app_user, role, permission, role_permission, user_role (role + scope + transaction limits), uom, tax_code, number_sequence (document numbering), audit.audit_log; shared `set_updated_at` trigger and `touch_audit` helper. (Blueprint §3, §8.2, §12)
- **V002 Catalogue & Layout** — `cat` schema: department>category>subcategory>brand hierarchy, product (SKU) master, product_barcode (multi-barcode, weighed goods), pack/uom conversion, effective-dated price_history with approval + audit, store layout (aisle/bay/rack/shelf), product_location, store assortment/ranging. (Blueprint §4.1, §4.2)
- **V003 Suppliers** — `proc` schema: supplier master (GSTIN/PAN/bank/terms/credit), supplier_contact, supplier_document (compliance), supplier_product (catalogue map), supplier_quotation + lines (landed cost), supplier_rate_history, supplier_score, vendor_ledger (statement/outstanding/ageing), bank-detail change approval + duplicate-GSTIN guard. (Blueprint §4.3)
- **V004 Procurement & PO** — `proc` schema: purchase_requisition + lines, suggested-order inputs, quotation comparison link, purchase_order + lines, status lifecycle (Draft→…→Closed/Cancelled), amendment versioning, approval limits + exception workflow. (Blueprint §4.4, §5.1)
- **V005 Receiving / GRN** — `proc` schema: goods_receipt + lines (received/accepted/rejected/short/excess), batch/lot/mfg/expiry, quarantine, put-away tasks, three-way match (PO·GRN·invoice) with tolerance routing, return_to_vendor + debit_note. (Blueprint §4.5)
- **V006 Inventory & Warehouse** — `inv` schema: immutable `stock_movement` ledger (signed, source-documented), stock statuses (Sellable/Reserved/Quarantine/Damaged/Expired/In-Transit/Non-sellable), `stock_balance` projection reconciled to movements, inter-store/warehouse transfer with in-transit, cycle_count + adjustment (reason-coded, approved), min/max/ROP/safety per SKU-store, valuation layer (WAC/FIFO) hooks. (Blueprint §4.6, §8.4)

Notes / sign-off pending (per blueprint)
- GST posting, revenue/discount tax treatment: to be validated by Sahara Bazaar's CA before finance module go-live.
- All limits/tolerances are parameters in config tables; real values to be set during discovery.
- No data migrated, no DB provisioned, no deployment performed.

Next (planned, on go-ahead): V007 pricing/promotions → V008 POS+shifts+offline → V009 returns/CRM/loyalty → V010 floor/perishable/wastage → V011 finance/GL → V012 HR → V013 maintenance → V014 analytics; then API layer, then web (back-office + POS).

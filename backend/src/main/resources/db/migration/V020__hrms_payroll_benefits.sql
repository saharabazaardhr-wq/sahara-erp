-- =====================================================================
-- Sahara Bazaar ERP  |  V020  HRMS Phase 3 — Payroll, PF/ESI, Advances, Reimbursement
-- payroll_run + payroll_line already exist (V012). This adds salary structures,
-- a configurable (NOT hardcoded) statutory config, advances/loans and reimbursements,
-- plus a component breakdown on payroll_line.
-- Depends on: V012 (hr), V001 (core)
-- =====================================================================

-- #08 Salary structure (per employee, effective-date based)
CREATE TABLE IF NOT EXISTS hr.salary_structure (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  basic         numeric(18,2) NOT NULL DEFAULT 0,
  hra           numeric(18,2) NOT NULL DEFAULT 0,
  da            numeric(18,2) NOT NULL DEFAULT 0,
  conveyance    numeric(18,2) NOT NULL DEFAULT 0,
  special_allowance numeric(18,2) NOT NULL DEFAULT 0,
  other_allowance   numeric(18,2) NOT NULL DEFAULT 0,
  effective_from date,
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, employee_id)
);

-- #09 Statutory config — effective-date based, configurable (Blueprint §9: never hardcode)
CREATE TABLE IF NOT EXISTS hr.statutory_config (
  id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id     uuid NOT NULL REFERENCES core.company(id),
  effective_from date NOT NULL DEFAULT CURRENT_DATE,
  pf_employee_pct  numeric(6,3) NOT NULL DEFAULT 12.0,
  pf_wage_ceiling  numeric(18,2) NOT NULL DEFAULT 15000,
  esi_employee_pct numeric(6,3) NOT NULL DEFAULT 0.75,
  esi_wage_ceiling numeric(18,2) NOT NULL DEFAULT 21000,
  professional_tax numeric(18,2) NOT NULL DEFAULT 0,
  UNIQUE (company_id, effective_from)
);

-- seed current defaults for the company (verify with a CA before relying on them)
INSERT INTO hr.statutory_config (company_id, effective_from)
VALUES ('11111111-1111-1111-1111-111111111111', CURRENT_DATE)
ON CONFLICT (company_id, effective_from) DO NOTHING;

-- #11 Advances & loans
CREATE TABLE IF NOT EXISTS hr.staff_advance (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  advance_type  text NOT NULL DEFAULT 'ADVANCE',   -- ADVANCE, LOAN, FESTIVAL
  amount        numeric(18,2) NOT NULL,
  installments  integer NOT NULL DEFAULT 1,
  recovered_amount numeric(18,2) NOT NULL DEFAULT 0,
  reason        text,
  status        text NOT NULL DEFAULT 'REQUESTED'
                 CHECK (status IN ('REQUESTED','APPROVED','REJECTED','CLOSED')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #12 Expense & reimbursement
CREATE TABLE IF NOT EXISTS hr.reimbursement (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  expense_type  text NOT NULL,                     -- TRAVEL, MEDICAL, FOOD, UNIFORM, OTHER
  amount        numeric(18,2) NOT NULL,
  description   text,
  status        text NOT NULL DEFAULT 'REQUESTED'
                 CHECK (status IN ('REQUESTED','APPROVED','REJECTED','PAID')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #08 payroll_line component breakdown (additive)
ALTER TABLE hr.payroll_line
  ADD COLUMN IF NOT EXISTS basic            numeric(18,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS allowances       numeric(18,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS pf               numeric(18,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS esi              numeric(18,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS professional_tax numeric(18,2) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS advance_recovery numeric(18,2) NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_salary_structure_emp ON hr.salary_structure(company_id, employee_id);
CREATE INDEX IF NOT EXISTS idx_advance_emp ON hr.staff_advance(company_id, employee_id);

-- End V020

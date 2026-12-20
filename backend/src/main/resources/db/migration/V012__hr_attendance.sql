-- =====================================================================
-- Sahara Bazaar ERP  |  V012  HR, Attendance & Workforce
-- Schema: hr
-- Blueprint refs: §4.15
-- Depends on: V001, V011 (payroll posts journals)
-- Access note: employee & salary data are restricted to HR/payroll roles
-- (enforced via RBAC in core + row masking at the app layer).
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS hr;

CREATE TABLE hr.employee (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  emp_code      text NOT NULL,
  full_name     text NOT NULL,
  app_user_id   uuid REFERENCES core.app_user(id),   -- link to login if staff uses the system
  store_id      uuid REFERENCES core.store(id),
  department_id uuid REFERENCES cat.category(id),
  designation   text,
  employment_status text NOT NULL DEFAULT 'ACTIVE'
                 CHECK (employment_status IN ('ACTIVE','ON_LEAVE','SUSPENDED','EXITED')),
  date_of_joining date,
  date_of_exit    date,
  phone         text,
  emergency_contact jsonb,            -- restricted access
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, emp_code)
);

CREATE TABLE hr.shift_roster (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  store_id      uuid REFERENCES core.store(id),
  roster_date   date NOT NULL,
  shift_start   time,
  shift_end     time,
  status        text NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED','PUBLISHED','SWAPPED','CANCELLED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, employee_id, roster_date)
);

CREATE TABLE hr.attendance (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  business_date date NOT NULL,
  check_in      timestamptz,
  check_out     timestamptz,
  source        text NOT NULL DEFAULT 'DEVICE' CHECK (source IN ('DEVICE','MANUAL','IMPORT')),
  status        text NOT NULL DEFAULT 'PRESENT'
                 CHECK (status IN ('PRESENT','ABSENT','LATE','HALF_DAY','LEAVE','HOLIDAY','WEEKOFF')),
  late_minutes  integer,
  corrected_by  uuid REFERENCES core.app_user(id),
  correction_reason text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, employee_id, business_date)
);

CREATE TABLE hr.leave (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  leave_type    text NOT NULL,              -- CL, SL, EL, LWP...
  from_date     date NOT NULL,
  to_date       date NOT NULL,
  days          numeric(5,1) NOT NULL,
  reason        text,
  status        text NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED','APPROVED','REJECTED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE hr.overtime (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  business_date date NOT NULL,
  hours         numeric(5,2) NOT NULL,
  approved_by   uuid REFERENCES core.app_user(id),
  status        text NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED','APPROVED','REJECTED')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- Payroll (§4.15): calculation/interface scope; statutory deductions only after
-- professional validation. Posting creates APPROVED journals in fin (V011).
CREATE TABLE hr.payroll_run (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  period_code   text NOT NULL,              -- e.g. 2026-12
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','CALCULATED','APPROVED','POSTED','PAID')),
  approved_by   uuid REFERENCES core.app_user(id),
  journal_id    uuid REFERENCES fin.journal(id),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, period_code)
);

-- Salary data restricted to HR/payroll roles (§4.15).
CREATE TABLE hr.payroll_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  payroll_run_id uuid NOT NULL REFERENCES hr.payroll_run(id) ON DELETE CASCADE,
  employee_id   uuid NOT NULL REFERENCES hr.employee(id),
  gross_earnings numeric(18,2) NOT NULL DEFAULT 0,
  deductions    numeric(18,2) NOT NULL DEFAULT 0,
  net_pay       numeric(18,2) NOT NULL DEFAULT 0,
  components    jsonb,                       -- earning/deduction breakdown (validated by professional)
  UNIQUE (payroll_run_id, employee_id)
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['hr.employee','hr.payroll_run'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V012

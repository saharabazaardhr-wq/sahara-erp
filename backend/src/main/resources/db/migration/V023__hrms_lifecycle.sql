-- =====================================================================
-- Sahara Bazaar ERP  |  V023  HRMS Phase 6 — Contractor, Promotion/Transfer, Exit & F&F, Assets, Welfare
-- Schema: hr
-- Blueprint: #20 Contractor, #22 Promotion/Transfer, #23 Exit & F&F, #24 Gratuity, #27 Assets, #28 Welfare
-- Depends on: V012 (hr), V001 (core)
-- =====================================================================

-- #20 Contractor / outsourced staff agencies
CREATE TABLE IF NOT EXISTS hr.contractor (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  agency_name   text NOT NULL,
  service_type  text,                       -- HOUSEKEEPING, SECURITY, ...
  contact       text,
  license_no    text,
  pf_compliant  boolean NOT NULL DEFAULT false,
  esi_compliant boolean NOT NULL DEFAULT false,
  contract_end  date,
  status        text NOT NULL DEFAULT 'ACTIVE'
                 CHECK (status IN ('ACTIVE','SUSPENDED','ENDED')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #22 Promotion / transfer / designation change
CREATE TABLE IF NOT EXISTS hr.promotion_transfer (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  change_type   text NOT NULL,              -- PROMOTION, TRANSFER, DESIGNATION, GRADE
  from_value    text,
  to_value      text,
  effective_date date,
  status        text NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING','APPROVED','REJECTED')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #23/#24 Exit management + Full & Final settlement (incl. gratuity)
CREATE TABLE IF NOT EXISTS hr.exit_record (
  id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id       uuid NOT NULL REFERENCES core.company(id),
  employee_id      uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  resignation_date date,
  last_working_day date,
  reason           text,
  notice_days      integer,
  leave_encashment numeric(18,2) NOT NULL DEFAULT 0,
  gratuity         numeric(18,2) NOT NULL DEFAULT 0,
  other_dues       numeric(18,2) NOT NULL DEFAULT 0,
  deductions       numeric(18,2) NOT NULL DEFAULT 0,
  net_settlement   numeric(18,2) NOT NULL DEFAULT 0,
  status           text NOT NULL DEFAULT 'INITIATED'
                    CHECK (status IN ('INITIATED','CLEARED','SETTLED')),
  created_at       timestamptz NOT NULL DEFAULT now()
);

-- #27 Assets & uniform
CREATE TABLE IF NOT EXISTS hr.asset (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  asset_type    text NOT NULL,              -- ID_CARD, UNIFORM, DEVICE, SHOES, ...
  code          text,
  assigned_to   uuid REFERENCES hr.employee(id),
  issue_date    date,
  return_date   date,
  status        text NOT NULL DEFAULT 'ISSUED'
                 CHECK (status IN ('ISSUED','RETURNED','LOST')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #28 Staff welfare & recognition
CREATE TABLE IF NOT EXISTS hr.welfare (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid REFERENCES hr.employee(id),
  benefit_type  text NOT NULL,              -- EMP_OF_MONTH, FESTIVAL_BONUS, MEDICAL, ...
  description   text,
  benefit_date  date,
  created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_exit_emp ON hr.exit_record(company_id, employee_id);
CREATE INDEX IF NOT EXISTS idx_asset_emp ON hr.asset(company_id, assigned_to);

-- End V023

-- =====================================================================
-- Sahara Bazaar ERP  |  V022  HRMS Phase 5 — Disciplinary, Grievance, POSH, Legal Compliance
-- Schema: hr
-- Blueprint: #16 Disciplinary, #17 Grievance, #18 POSH & Safety, #25 Legal Compliance, #26 Registers
-- POSH data is confidential — must be access-restricted by role (Phase 8 RBAC).
-- Depends on: V012 (hr), V001 (core)
-- =====================================================================

-- #16 Disciplinary
CREATE TABLE IF NOT EXISTS hr.disciplinary_case (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  incident_type text NOT NULL,
  description   text,
  action_taken  text,
  status        text NOT NULL DEFAULT 'OPEN'
                 CHECK (status IN ('OPEN','SHOW_CAUSE','INQUIRY','CLOSED')),
  opened_at     date,
  closed_at     date,
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #17 Grievance (may be confidential / anonymous)
CREATE TABLE IF NOT EXISTS hr.grievance (
  id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id     uuid NOT NULL REFERENCES core.company(id),
  employee_id    uuid REFERENCES hr.employee(id),       -- null = anonymous
  category       text NOT NULL,
  description    text,
  is_confidential boolean NOT NULL DEFAULT false,
  status         text NOT NULL DEFAULT 'OPEN'
                  CHECK (status IN ('OPEN','IN_PROGRESS','RESOLVED','CLOSED')),
  resolution     text,
  created_at     timestamptz NOT NULL DEFAULT now()
);

-- #18 POSH case (CONFIDENTIAL — restrict access by role; never in general dashboards)
CREATE TABLE IF NOT EXISTS hr.posh_case (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  complaint_no  text NOT NULL,
  summary       text,
  status        text NOT NULL DEFAULT 'REGISTERED'
                 CHECK (status IN ('REGISTERED','INQUIRY','COMPLETED','CLOSED')),
  reported_at   date,
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, complaint_no)
);

-- #25 Legal compliance obligations / calendar  (+ #26 registers tracked here)
CREATE TABLE IF NOT EXISTS hr.compliance_obligation (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  law_name      text NOT NULL,
  activity      text NOT NULL,
  frequency     text,                               -- DAILY, WEEKLY, MONTHLY, QUARTERLY, ANNUAL
  due_date      date,
  responsible   text,
  status        text NOT NULL DEFAULT 'AMBER'
                 CHECK (status IN ('GREEN','AMBER','RED')),  -- done / due soon / overdue
  proof_url     text,
  created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_disc_emp ON hr.disciplinary_case(company_id, employee_id);
CREATE INDEX IF NOT EXISTS idx_compliance_due ON hr.compliance_obligation(company_id, due_date);

-- End V022

-- =====================================================================
-- Sahara Bazaar ERP  |  V021  HRMS Phase 4 — Performance, Tasks, Training, Communication
-- Schema: hr
-- Blueprint: #13 Performance/KPI, #14 Task Management, #15 Training, #21 Staff Communication
-- Depends on: V012 (hr), V001 (core)
-- =====================================================================

-- #13 Performance & KPI
CREATE TABLE IF NOT EXISTS hr.kpi_review (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  period_code   text NOT NULL,                 -- e.g. 2026-Q4, 2026-12
  kpi_area      text,                          -- Billing accuracy, Sales, etc.
  score         numeric(5,2),
  rating        text,                          -- EXCEEDS, MEETS, BELOW / A,B,C
  remarks       text,
  reviewer_id   uuid REFERENCES core.app_user(id),
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','FINALIZED')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #14 Task & responsibility management
CREATE TABLE IF NOT EXISTS hr.hr_task (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  title         text NOT NULL,
  detail        text,
  task_type     text NOT NULL DEFAULT 'ADHOC',  -- DAILY, OPENING, CLOSING, ADHOC
  assigned_to   uuid REFERENCES hr.employee(id),
  due_date      date,
  priority      text NOT NULL DEFAULT 'NORMAL',
  status        text NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING','DONE','OVERDUE','CANCELLED')),
  evidence_url  text,
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- #15 Training & development
CREATE TABLE IF NOT EXISTS hr.training (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id      uuid NOT NULL REFERENCES core.company(id),
  title           text NOT NULL,
  training_type   text,                         -- INDUCTION, SAFETY, POSH, PRODUCT, ...
  employee_id     uuid REFERENCES hr.employee(id) ON DELETE CASCADE,
  status          text NOT NULL DEFAULT 'ASSIGNED'
                   CHECK (status IN ('ASSIGNED','COMPLETED','EXPIRED')),
  assigned_date   date,
  completed_date  date,
  certificate_url text,
  expiry_date     date,
  created_at      timestamptz NOT NULL DEFAULT now()
);

-- #21 Staff communication (notices & circulars)
CREATE TABLE IF NOT EXISTS hr.communication (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  title         text NOT NULL,
  body          text,
  audience      text NOT NULL DEFAULT 'ALL',    -- ALL, BRANCH, DEPARTMENT
  created_by    uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_kpi_emp ON hr.kpi_review(company_id, employee_id);
CREATE INDEX IF NOT EXISTS idx_training_emp ON hr.training(company_id, employee_id);

-- End V021

-- =====================================================================
-- Sahara Bazaar ERP  |  V016  HRMS Phase 1 — Employee Master (full file)
-- Schema: hr
-- Blueprint: Complete HRMS §3 (Employee Master), §19 (Staff Documents)
-- Depends on: V012 (hr schema), V001 (core.company/app_user)
-- Access note: personal / bank / statutory data restricted to HR roles.
-- Additive only (ADD COLUMN IF NOT EXISTS) — safe on the live database.
-- =====================================================================

-- A. Employee master — personal, employment, bank & statutory (§3.A–C)
ALTER TABLE hr.employee
  ADD COLUMN IF NOT EXISTS father_husband_name   text,
  ADD COLUMN IF NOT EXISTS date_of_birth         date,
  ADD COLUMN IF NOT EXISTS gender                text,
  ADD COLUMN IF NOT EXISTS email                 text,
  ADD COLUMN IF NOT EXISTS current_address       text,
  ADD COLUMN IF NOT EXISTS permanent_address     text,
  ADD COLUMN IF NOT EXISTS photo_url             text,
  ADD COLUMN IF NOT EXISTS id_verification_status text NOT NULL DEFAULT 'PENDING',
  ADD COLUMN IF NOT EXISTS reporting_manager_id  uuid REFERENCES hr.employee(id),
  ADD COLUMN IF NOT EXISTS employment_type       text,
  ADD COLUMN IF NOT EXISTS probation_months      integer,
  ADD COLUMN IF NOT EXISTS confirmation_date     date,
  ADD COLUMN IF NOT EXISTS grade_band            text,
  ADD COLUMN IF NOT EXISTS notice_period_days    integer,
  ADD COLUMN IF NOT EXISTS weekly_off            text,
  ADD COLUMN IF NOT EXISTS bank_account_no       text,
  ADD COLUMN IF NOT EXISTS bank_ifsc             text,
  ADD COLUMN IF NOT EXISTS bank_name             text,
  ADD COLUMN IF NOT EXISTS pan                   text,
  ADD COLUMN IF NOT EXISTS uan                   text,
  ADD COLUMN IF NOT EXISTS esic_ip_no            text,
  ADD COLUMN IF NOT EXISTS pf_applicable         boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS esi_applicable        boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS nominee_name          text,
  ADD COLUMN IF NOT EXISTS nominee_relation      text;

-- B. Digital employee file — documents with expiry & verification (§3.D, §19)
CREATE TABLE IF NOT EXISTS hr.employee_document (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  doc_type      text NOT NULL,                -- AADHAAR, PAN, APPOINTMENT_LETTER, ...
  doc_number    text,
  file_url      text,
  issue_date    date,
  expiry_date   date,
  verification_status text NOT NULL DEFAULT 'PENDING'
                  CHECK (verification_status IN ('PENDING','VERIFIED','REJECTED','EXPIRED')),
  verified_by   uuid REFERENCES core.app_user(id),
  uploaded_at   timestamptz NOT NULL DEFAULT now(),
  version_no    integer NOT NULL DEFAULT 1
);

CREATE INDEX IF NOT EXISTS idx_emp_doc_employee ON hr.employee_document(employee_id);

-- End V016

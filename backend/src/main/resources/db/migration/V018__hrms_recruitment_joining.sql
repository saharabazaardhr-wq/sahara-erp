-- =====================================================================
-- Sahara Bazaar ERP  |  V018  HRMS Phase 1 — Recruitment + Joining
-- Schema: hr
-- Blueprint: Complete HRMS §3 (#03 Recruitment, #04 Joining & Onboarding)
-- Depends on: V012 (hr), V016 (employee master), V001 (core)
-- =====================================================================

-- #03a Manpower requisition
CREATE TABLE IF NOT EXISTS hr.job_requisition (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  department    text,
  designation   text NOT NULL,
  headcount     integer NOT NULL DEFAULT 1,
  justification text,
  status        text NOT NULL DEFAULT 'REQUESTED'
                 CHECK (status IN ('REQUESTED','APPROVED','REJECTED','CLOSED')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);

-- #03b Candidate pipeline
CREATE TABLE IF NOT EXISTS hr.candidate (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id      uuid NOT NULL REFERENCES core.company(id),
  requisition_id  uuid REFERENCES hr.job_requisition(id),
  full_name       text NOT NULL,
  phone           text,
  email           text,
  applied_designation text,
  source          text,                 -- WHATSAPP, WEBSITE, REFERRAL, PORTAL, WALK_IN
  resume_url      text,
  status          text NOT NULL DEFAULT 'APPLIED'
                   CHECK (status IN ('APPLIED','SHORTLISTED','INTERVIEWED','SELECTED','REJECTED','OFFERED','JOINED')),
  interview_notes text,
  created_at      timestamptz NOT NULL DEFAULT now(),
  created_by      uuid,
  updated_at      timestamptz NOT NULL DEFAULT now(),
  updated_by      uuid,
  version         integer NOT NULL DEFAULT 1
);

-- #03c Offer
CREATE TABLE IF NOT EXISTS hr.job_offer (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  candidate_id  uuid NOT NULL REFERENCES hr.candidate(id) ON DELETE CASCADE,
  designation   text,
  offered_ctc   numeric(18,2),
  join_date     date,
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','SENT','ACCEPTED','DECLINED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);

-- #04 Joining & onboarding checklist
CREATE TABLE IF NOT EXISTS hr.joining (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  candidate_id  uuid REFERENCES hr.candidate(id),
  employee_id   uuid REFERENCES hr.employee(id),
  join_date     date,
  status        text NOT NULL DEFAULT 'IN_PROGRESS'
                 CHECK (status IN ('IN_PROGRESS','COMPLETED','CANCELLED')),
  docs_verified       boolean NOT NULL DEFAULT false,
  id_card_issued      boolean NOT NULL DEFAULT false,
  device_mapped       boolean NOT NULL DEFAULT false,
  department_allocated boolean NOT NULL DEFAULT false,
  training_assigned   boolean NOT NULL DEFAULT false,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);

CREATE INDEX IF NOT EXISTS idx_candidate_company ON hr.candidate(company_id, status);
CREATE INDEX IF NOT EXISTS idx_offer_candidate ON hr.job_offer(candidate_id);

-- End V018

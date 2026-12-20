-- =====================================================================
-- Sahara Bazaar ERP  |  V001  Foundation
-- Schemas: core, audit
-- Blueprint refs: §3 (roles/access), §8.2 (conventions), §12 (security/audit)
-- CODING-READY. Forward-only migration. Apply in order.
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;        -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS citext;          -- case-insensitive email

CREATE SCHEMA IF NOT EXISTS core;
CREATE SCHEMA IF NOT EXISTS audit;

-- ---------------------------------------------------------------------
-- Shared helpers
-- ---------------------------------------------------------------------
-- Auto-maintain updated_at on every UPDATE.
-- NOTE: the `version` column is the optimistic-lock token, owned by the ORM
-- (JPA @Version) so it is intentionally NOT bumped here — bumping it in both
-- the trigger and the ORM would double-increment and break lock checks.
-- A raw-SQL writer that updates a master row should set version itself.
CREATE OR REPLACE FUNCTION core.set_updated_at() RETURNS trigger AS $$
BEGIN
  NEW.updated_at := now();
  RETURN NEW;
END $$ LANGUAGE plpgsql;

-- Status enum reused by master tables (soft-deactivation).
DO $$ BEGIN
  CREATE TYPE core.master_status AS ENUM ('ACTIVE','INACTIVE','BLOCKED','DISCONTINUED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ---------------------------------------------------------------------
-- Company / Store / Warehouse (scope backbone)
-- ---------------------------------------------------------------------
CREATE TABLE core.company (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  code          text NOT NULL UNIQUE,
  legal_name    text NOT NULL,
  trade_name    text,
  gstin         text,
  pan           text,
  base_currency char(3) NOT NULL DEFAULT 'INR',
  timezone      text NOT NULL DEFAULT 'Asia/Kolkata',
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);

CREATE TABLE core.store (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  gstin       text,
  address     jsonb,
  phone       text,
  open_time   time,
  close_time  time,
  is_warehouse boolean NOT NULL DEFAULT false,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

CREATE TABLE core.warehouse (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  address     jsonb,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

-- ---------------------------------------------------------------------
-- Users, roles, permissions, scope + transaction limits  (§3)
-- RBAC + scope filter (company/store/warehouse/department/terminal) +
-- transaction-level limits. Least privilege + maker-checker.
-- ---------------------------------------------------------------------
CREATE TABLE core.app_user (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  username      text NOT NULL,
  full_name     text NOT NULL,
  email         citext,
  phone         text,
  -- Auth is delegated to the identity provider (OAuth2/OIDC, Blueprint §9);
  -- no password hash stored here. external_subject = IdP subject claim.
  external_subject text,
  mfa_required  boolean NOT NULL DEFAULT false,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, username)
);

CREATE TABLE core.role (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,          -- OWNER, STORE_MANAGER, CASHIER, BUYER, FINANCE...
  name        text NOT NULL,
  description text,
  is_system   boolean NOT NULL DEFAULT false,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

CREATE TABLE core.permission (
  id       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  code     text NOT NULL UNIQUE,      -- e.g. 'po.approve', 'pos.refund', 'price.override'
  module   text NOT NULL,             -- catalogue, procurement, inventory, pos, finance...
  name     text NOT NULL,
  description text
);

CREATE TABLE core.role_permission (
  role_id       uuid NOT NULL REFERENCES core.role(id) ON DELETE CASCADE,
  permission_id uuid NOT NULL REFERENCES core.permission(id) ON DELETE CASCADE,
  PRIMARY KEY (role_id, permission_id)
);

-- A user holds a role within a scope, optionally with a monetary/transaction limit.
-- scope_type NULL = company-wide. Limits (discount %, approval amount) are parameters.
CREATE TABLE core.user_role (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  user_id       uuid NOT NULL REFERENCES core.app_user(id) ON DELETE CASCADE,
  role_id       uuid NOT NULL REFERENCES core.role(id),
  scope_type    text CHECK (scope_type IN ('COMPANY','STORE','WAREHOUSE','DEPARTMENT','TERMINAL')),
  scope_id      uuid,                 -- id of the store/warehouse/etc. (NULL = all in company)
  approval_amount_limit  numeric(18,2),   -- max value this grant may approve
  discount_percent_limit numeric(5,2),    -- max discount this grant may give at POS
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);
CREATE INDEX ix_user_role_user ON core.user_role(user_id);
CREATE INDEX ix_user_role_scope ON core.user_role(scope_type, scope_id);

-- ---------------------------------------------------------------------
-- Units of measure (base units; product-level pack conversions live in V002)
-- ---------------------------------------------------------------------
CREATE TABLE core.uom (
  id        uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id uuid NOT NULL REFERENCES core.company(id),
  code      text NOT NULL,            -- EA, KG, G, L, ML, CASE, PACK...
  name      text NOT NULL,
  dimension text NOT NULL CHECK (dimension IN ('COUNT','WEIGHT','VOLUME','LENGTH')),
  is_weighable boolean NOT NULL DEFAULT false,
  status    core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at timestamptz NOT NULL DEFAULT now(),
  created_by uuid,
  updated_at timestamptz NOT NULL DEFAULT now(),
  updated_by uuid,
  version   integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

-- ---------------------------------------------------------------------
-- Tax codes (GST). Rates/rules are PARAMETERS; CA sign-off required (§8.5).
-- ---------------------------------------------------------------------
CREATE TABLE core.tax_code (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,          -- GST0, GST5, GST12, GST18, GST28, EXEMPT...
  name        text NOT NULL,
  rate_percent numeric(6,3) NOT NULL DEFAULT 0,  -- total rate; split handled in finance module
  is_inclusive boolean NOT NULL DEFAULT false,
  hsn_default  text,
  effective_from date NOT NULL DEFAULT CURRENT_DATE,
  effective_to   date,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code, effective_from)
);

-- ---------------------------------------------------------------------
-- Document numbering (§8.2: every posted doc has a document_no)
-- Atomic allocation via UPDATE ... RETURNING next_value.
-- ---------------------------------------------------------------------
CREATE TABLE core.number_sequence (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  store_id    uuid REFERENCES core.store(id),
  doc_type    text NOT NULL,          -- PO, GRN, INV, TRF, ADJ, JV, RCT, PMT...
  prefix      text NOT NULL DEFAULT '',
  suffix      text NOT NULL DEFAULT '',
  pad_width   integer NOT NULL DEFAULT 6,
  next_value  bigint NOT NULL DEFAULT 1,
  reset_cycle text NOT NULL DEFAULT 'NEVER' CHECK (reset_cycle IN ('NEVER','YEARLY','MONTHLY','FY')),
  period_key  text,                   -- last period the sequence was reset for
  created_at  timestamptz NOT NULL DEFAULT now(),
  updated_at  timestamptz NOT NULL DEFAULT now(),
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, doc_type)
);

CREATE OR REPLACE FUNCTION core.next_document_no(p_company uuid, p_store uuid, p_doc_type text)
RETURNS text AS $$
DECLARE v_seq core.number_sequence; v_num bigint;
BEGIN
  UPDATE core.number_sequence
     SET next_value = next_value + 1, updated_at = now()
   WHERE company_id = p_company
     AND (store_id IS NOT DISTINCT FROM p_store)
     AND doc_type = p_doc_type
  RETURNING * INTO v_seq;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'No number_sequence for doc_type %, company %, store %', p_doc_type, p_company, p_store;
  END IF;
  v_num := v_seq.next_value - 1;
  RETURN v_seq.prefix || lpad(v_num::text, v_seq.pad_width, '0') || v_seq.suffix;
END $$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------------
-- Audit log (§12): actor, action, object, before/after, reason, ip, correlation
-- ---------------------------------------------------------------------
CREATE TABLE audit.audit_log (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  company_id    uuid,
  actor_user_id uuid,
  action        text NOT NULL,        -- CREATE, UPDATE, DELETE, APPROVE, VOID, LOGIN...
  object_type   text NOT NULL,        -- fully-qualified table or logical entity
  object_id     text,
  before_data   jsonb,
  after_data    jsonb,
  reason        text,
  source_ip     inet,
  device        text,
  correlation_id uuid,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_audit_object ON audit.audit_log(object_type, object_id);
CREATE INDEX ix_audit_actor  ON audit.audit_log(actor_user_id, created_at);
CREATE INDEX ix_audit_corr   ON audit.audit_log(correlation_id);

-- Convenience writer used by the API/service layer.
CREATE OR REPLACE FUNCTION audit.log(
  p_company uuid, p_actor uuid, p_action text, p_object_type text, p_object_id text,
  p_before jsonb, p_after jsonb, p_reason text DEFAULT NULL, p_corr uuid DEFAULT NULL)
RETURNS void AS $$
BEGIN
  INSERT INTO audit.audit_log(company_id,actor_user_id,action,object_type,object_id,
                              before_data,after_data,reason,correlation_id)
  VALUES (p_company,p_actor,p_action,p_object_type,p_object_id,p_before,p_after,p_reason,p_corr);
END $$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------------
-- Attach updated_at/version trigger to all master tables
-- ---------------------------------------------------------------------
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'core.company','core.store','core.warehouse','core.app_user','core.role',
    'core.user_role','core.uom','core.tax_code'
  ] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V001

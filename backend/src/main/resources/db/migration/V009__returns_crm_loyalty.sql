-- =====================================================================
-- Sahara Bazaar ERP  |  V009  Returns, Refunds, CRM & Loyalty
-- Schemas: crm, svc; extends pos
-- Blueprint refs: §4.9 (Returns/Refunds/Service), §4.10 (CRM/Loyalty)
-- Depends on: V001, V002, V008
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS crm;
CREATE SCHEMA IF NOT EXISTS svc;

-- ---------------------------------------------------------------------
-- Customer (§4.10): optional profile, consent timestamp, anonymous allowed.
-- PII is masked by role at the app layer; store only what is necessary.
-- ---------------------------------------------------------------------
CREATE TABLE crm.customer (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  mobile        text,
  email         citext,
  name          text,
  segment_code  text,
  consent_at    timestamptz,               -- marketing/data consent timestamp
  consent_source text,
  is_anonymized boolean NOT NULL DEFAULT false,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);
CREATE UNIQUE INDEX uq_customer_mobile ON crm.customer(company_id, mobile) WHERE mobile IS NOT NULL;

-- Now that crm.customer exists, wire the FK deferred from V008.
ALTER TABLE pos.sale
  ADD CONSTRAINT fk_sale_customer FOREIGN KEY (customer_id) REFERENCES crm.customer(id);

CREATE TABLE crm.customer_segment (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  definition  jsonb,                        -- rule definition for membership
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

-- Consent / privacy actions (§4.10): opt-out, correction, deletion/anonymization.
CREATE TABLE crm.customer_consent_event (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id uuid NOT NULL REFERENCES crm.customer(id) ON DELETE CASCADE,
  action      text NOT NULL CHECK (action IN ('OPT_IN','OPT_OUT','CORRECTION','DELETE_REQUEST','ANONYMIZED')),
  detail      text,
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid
);

-- Loyalty account + points ledger (§4.10): earn/redeem/expiry/reversal/adjustment.
CREATE TABLE crm.loyalty_account (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  customer_id   uuid NOT NULL REFERENCES crm.customer(id) ON DELETE CASCADE,
  points_balance numeric(18,2) NOT NULL DEFAULT 0,  -- maintained projection of ledger
  tier          text,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  updated_at    timestamptz NOT NULL DEFAULT now(),
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, customer_id)
);

CREATE TABLE crm.loyalty_ledger (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  account_id    uuid NOT NULL REFERENCES crm.loyalty_account(id) ON DELETE CASCADE,
  entry_type    text NOT NULL CHECK (entry_type IN ('EARN','REDEEM','EXPIRY','REVERSAL','ADJUSTMENT')),
  points        numeric(18,2) NOT NULL,          -- signed
  source_type   text,                            -- 'POS_SALE','RETURN','MANUAL'...
  source_id     uuid,
  expires_on    date,
  reason        text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);
CREATE INDEX ix_loyalty_ledger_acct ON crm.loyalty_ledger(account_id, created_at);

-- Keep account balance in step with the ledger.
CREATE OR REPLACE FUNCTION crm.apply_loyalty() RETURNS trigger AS $$
BEGIN
  UPDATE crm.loyalty_account
     SET points_balance = points_balance + NEW.points, updated_at = now()
   WHERE id = NEW.account_id;
  RETURN NULL;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_apply_loyalty AFTER INSERT ON crm.loyalty_ledger
  FOR EACH ROW EXECUTE FUNCTION crm.apply_loyalty();

-- ---------------------------------------------------------------------
-- Sale return / refund (§4.9): against original invoice; disposition routing.
-- ---------------------------------------------------------------------
CREATE TABLE pos.sale_return (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  document_no   text NOT NULL,
  business_date date NOT NULL DEFAULT CURRENT_DATE,
  original_sale_id uuid REFERENCES pos.sale(id),   -- NULL only for authorized exception
  is_exception  boolean NOT NULL DEFAULT false,
  reason        text,
  refund_tender text CHECK (refund_tender IN ('CASH','UPI','CARD','STORE_CREDIT','ORIGINAL_TENDER')),
  refund_amount numeric(18,2) NOT NULL DEFAULT 0,
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','REFUNDED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);

CREATE TABLE pos.sale_return_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  return_id     uuid NOT NULL REFERENCES pos.sale_return(id) ON DELETE CASCADE,
  original_line_id uuid REFERENCES pos.sale_line(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  qty           numeric(18,6) NOT NULL CHECK (qty > 0),
  condition     text,
  -- disposition (§4.9): sellable back to stock after inspection, else quarantine/write-off
  disposition   text NOT NULL DEFAULT 'INSPECT' CHECK (disposition IN ('INSPECT','SELLABLE','QUARANTINE','SUPPLIER_RETURN','WRITE_OFF')),
  refund_amount numeric(18,2) NOT NULL DEFAULT 0,
  tax_amount    numeric(18,2) NOT NULL DEFAULT 0
);

-- ---------------------------------------------------------------------
-- Customer service / complaint tickets (§4.9)
-- ---------------------------------------------------------------------
CREATE TABLE svc.complaint (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  ticket_no     text NOT NULL,
  customer_id   uuid REFERENCES crm.customer(id),
  category      text,
  severity      text CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
  subject       text,
  detail        text,
  related_sale_id uuid REFERENCES pos.sale(id),
  related_product_id uuid REFERENCES cat.product(id),
  owner_id      uuid REFERENCES core.app_user(id),
  sla_due_at    timestamptz,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','IN_PROGRESS','WAITING','RESOLVED','CLOSED')),
  resolution    text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, ticket_no)
);

CREATE TABLE svc.complaint_event (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  complaint_id  uuid NOT NULL REFERENCES svc.complaint(id) ON DELETE CASCADE,
  event_type    text NOT NULL,                  -- NOTE, STATUS_CHANGE, COMMUNICATION, ATTACHMENT
  detail        text,
  attachment_url text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['crm.customer','crm.loyalty_account','pos.sale_return','svc.complaint'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V009

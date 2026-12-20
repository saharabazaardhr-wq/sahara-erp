-- =====================================================================
-- Sahara Bazaar ERP  |  V003  Suppliers & Vendor Management
-- Schema: proc  (shared with V004/V005)
-- Blueprint refs: §4.3
-- Depends on: V001, V002
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS proc;

-- ---------------------------------------------------------------------
-- Supplier master (§4.3)
-- Duplicate-GSTIN guard via partial unique index; bank-detail changes
-- are approved (see supplier_bank_change below).
-- ---------------------------------------------------------------------
CREATE TABLE proc.supplier (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  code          text NOT NULL,
  legal_name    text NOT NULL,
  trade_name    text,
  gstin         text,
  pan           text,
  address       jsonb,
  payment_terms text,                 -- free text / terms code
  credit_days   integer NOT NULL DEFAULT 0,
  credit_limit  numeric(18,2) NOT NULL DEFAULT 0,
  -- current approved bank details (history in supplier_bank_change)
  bank_name     text,
  bank_account  text,
  bank_ifsc     text,
  onboarding_status text NOT NULL DEFAULT 'DRAFT'
    CHECK (onboarding_status IN ('DRAFT','PENDING_APPROVAL','APPROVED','HOLD','BLOCKED')),
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);
-- Duplicate GSTIN check within company (only when gstin present).
CREATE UNIQUE INDEX uq_supplier_gstin
  ON proc.supplier(company_id, gstin) WHERE gstin IS NOT NULL;

CREATE TABLE proc.supplier_contact (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id uuid NOT NULL REFERENCES proc.supplier(id) ON DELETE CASCADE,
  name        text NOT NULL,
  role        text,
  phone       text,
  email       citext,
  is_primary  boolean NOT NULL DEFAULT false,
  created_at  timestamptz NOT NULL DEFAULT now()
);

-- Compliance documents (FSSAI, agreements, PAN copy, etc.)
CREATE TABLE proc.supplier_document (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id uuid NOT NULL REFERENCES proc.supplier(id) ON DELETE CASCADE,
  doc_type    text NOT NULL,
  doc_ref     text,
  file_url    text,                   -- stored in object storage, not DB
  valid_from  date,
  valid_to    date,
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid
);

-- Maker-checker trail for bank-detail changes (§4.3).
CREATE TABLE proc.supplier_bank_change (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id) ON DELETE CASCADE,
  old_bank      jsonb,
  new_bank      jsonb NOT NULL,
  requested_by  uuid REFERENCES core.app_user(id),
  requested_at  timestamptz NOT NULL DEFAULT now(),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  state         text NOT NULL DEFAULT 'PENDING' CHECK (state IN ('PENDING','APPROVED','REJECTED'))
);

-- Supplier -> SKU catalogue mapping (which supplier sells which product).
CREATE TABLE proc.supplier_product (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  supplier_sku  text,
  purchase_uom_id uuid REFERENCES core.uom(id),
  moq           numeric(18,6),
  lead_time_days integer,
  is_preferred  boolean NOT NULL DEFAULT false,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, supplier_id, product_id)
);

-- Quotations: validity, MOQ, lead time, freight, scheme, tax, landed cost (§4.3).
CREATE TABLE proc.supplier_quotation (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  quote_no      text,
  quote_date    date NOT NULL DEFAULT CURRENT_DATE,
  valid_until   date,
  notes         text,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','SELECTED','EXPIRED','REJECTED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);

CREATE TABLE proc.supplier_quotation_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  quotation_id  uuid NOT NULL REFERENCES proc.supplier_quotation(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  base_rate     numeric(18,2) NOT NULL,
  discount_percent numeric(6,3) NOT NULL DEFAULT 0,
  scheme        text,
  tax_code_id   uuid REFERENCES core.tax_code(id),
  freight_per_unit numeric(18,4) NOT NULL DEFAULT 0,
  -- landed cost is compared, not just base rate (§4.3)
  landed_cost   numeric(18,4) GENERATED ALWAYS AS
                 (base_rate * (1 - discount_percent/100.0) + freight_per_unit) STORED,
  moq           numeric(18,6),
  lead_time_days integer
);

-- Purchase rate history per supplier-SKU (landed cost over time).
CREATE TABLE proc.supplier_rate_history (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  base_rate     numeric(18,2) NOT NULL,
  landed_cost   numeric(18,4) NOT NULL,
  source_type   text,                 -- QUOTATION, PO, GRN_INVOICE
  source_id     uuid,
  effective_on  date NOT NULL DEFAULT CURRENT_DATE,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_rate_hist ON proc.supplier_rate_history(supplier_id, product_id, effective_on DESC);

-- Supplier score components (§4.3): quality, OTIF, price variance, fill rate, returns, disputes.
CREATE TABLE proc.supplier_score (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  period_start  date NOT NULL,
  period_end    date NOT NULL,
  quality_accept_pct numeric(6,2),
  otif_pct      numeric(6,2),
  price_variance_pct numeric(6,2),
  fill_rate_pct numeric(6,2),
  return_rate_pct numeric(6,2),
  dispute_count integer,
  composite_score numeric(6,2),       -- weighted; weights are parameters
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, supplier_id, period_start, period_end)
);

-- Vendor ledger: statement, outstanding, debit/credit notes, payment ageing (§4.3).
-- Authoritative AP postings live in finance (V011); this is the operational vendor view.
CREATE TABLE proc.vendor_ledger (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  entry_type    text NOT NULL CHECK (entry_type IN ('INVOICE','PAYMENT','DEBIT_NOTE','CREDIT_NOTE','OPENING','ADJUSTMENT')),
  document_no   text,
  document_date date NOT NULL,
  due_date      date,
  debit         numeric(18,2) NOT NULL DEFAULT 0,
  credit        numeric(18,2) NOT NULL DEFAULT 0,
  source_type   text,
  source_id     uuid,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);
CREATE INDEX ix_vendor_ledger ON proc.vendor_ledger(supplier_id, document_date);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'proc.supplier','proc.supplier_product','proc.supplier_quotation'
  ] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V003

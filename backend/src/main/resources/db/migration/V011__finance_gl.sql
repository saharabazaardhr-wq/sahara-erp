-- =====================================================================
-- Sahara Bazaar ERP  |  V011  Finance & Accounting
-- Schema: fin
-- Blueprint refs: §4.14, §8.5 (posting model)
-- Depends on: V001 (+ operational modules as journal sources)
-- IMPORTANT (§8.5): exact GST posting and revenue/discount treatment MUST be
-- signed off by Sahara Bazaar's CA. Rates/accounts here are PARAMETERS.
-- Double-entry invariant: every posted journal must balance (debit = credit).
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS fin;

-- ---------------------------------------------------------------------
-- Chart of accounts, cost centres, periods (§4.14)
-- ---------------------------------------------------------------------
CREATE TABLE fin.account (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  account_type text NOT NULL CHECK (account_type IN ('ASSET','LIABILITY','EQUITY','INCOME','EXPENSE')),
  parent_id   uuid REFERENCES fin.account(id),
  is_postable boolean NOT NULL DEFAULT true,       -- leaf accounts only
  currency    char(3) NOT NULL DEFAULT 'INR',
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);
CREATE INDEX ix_account_parent ON fin.account(parent_id);

CREATE TABLE fin.cost_center (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  store_id    uuid REFERENCES core.store(id),
  department_id uuid REFERENCES cat.category(id),
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

CREATE TABLE fin.period (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,                       -- e.g. 2026-12, FY2026-27
  start_date  date NOT NULL,
  end_date    date NOT NULL,
  status      text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','CLOSING','LOCKED')),
  locked_by   uuid REFERENCES core.app_user(id),
  locked_at   timestamptz,
  reopen_reason text,
  reopened_by uuid REFERENCES core.app_user(id),
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

-- ---------------------------------------------------------------------
-- Journals (§4.14): double-entry; each posted journal must balance and
-- carry a source document + audit reference. Maker-checker on vouchers.
-- ---------------------------------------------------------------------
CREATE TABLE fin.journal (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  voucher_type  text NOT NULL CHECK (voucher_type IN
                 ('JOURNAL','RECEIPT','PAYMENT','CONTRA','DEBIT_NOTE','CREDIT_NOTE','SALES','PURCHASE','ADJUSTMENT')),
  document_date date NOT NULL,
  posting_date  date NOT NULL,
  period_id     uuid REFERENCES fin.period(id),
  narration     text,
  source_type   text,                              -- 'POS_SALE','GRN_INVOICE','PAYROLL'...
  source_id     uuid,
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','SUBMITTED','POSTED','REVERSED','CANCELLED')),
  maker_id      uuid REFERENCES core.app_user(id),
  checker_id    uuid REFERENCES core.app_user(id),
  posted_at     timestamptz,
  reversed_by_journal_id uuid REFERENCES fin.journal(id),
  idempotency_key text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);
CREATE UNIQUE INDEX uq_journal_idem ON fin.journal(company_id, idempotency_key) WHERE idempotency_key IS NOT NULL;
CREATE INDEX ix_journal_source ON fin.journal(source_type, source_id);

CREATE TABLE fin.journal_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  journal_id    uuid NOT NULL REFERENCES fin.journal(id) ON DELETE CASCADE,
  line_no       integer NOT NULL,
  account_id    uuid NOT NULL REFERENCES fin.account(id),
  cost_center_id uuid REFERENCES fin.cost_center(id),
  debit         numeric(18,2) NOT NULL DEFAULT 0 CHECK (debit >= 0),
  credit        numeric(18,2) NOT NULL DEFAULT 0 CHECK (credit >= 0),
  -- subledger linkage (sales/AP/AR/inventory/tax...) lives here as a tag
  subledger     text,                              -- 'SALES','AP','AR','INVENTORY','TAX','CASH','BANK'
  party_type    text,                              -- 'SUPPLIER','CUSTOMER'
  party_id      uuid,
  tax_code_id   uuid REFERENCES core.tax_code(id),
  narration     text,
  UNIQUE (journal_id, line_no),
  CHECK ( (debit > 0 AND credit = 0) OR (credit > 0 AND debit = 0) )   -- exactly one side
);
CREATE INDEX ix_jline_account ON fin.journal_line(account_id);

-- Post a journal: enforce balance + open period, then flip to POSTED (§4.14).
CREATE OR REPLACE FUNCTION fin.post_journal(p_journal uuid, p_checker uuid DEFAULT NULL)
RETURNS void AS $$
DECLARE v_debit numeric(18,2); v_credit numeric(18,2); v_status text; v_period text;
BEGIN
  SELECT status INTO v_status FROM fin.journal WHERE id = p_journal FOR UPDATE;
  IF v_status IS NULL THEN RAISE EXCEPTION 'Journal % not found', p_journal; END IF;
  IF v_status = 'POSTED' THEN RAISE EXCEPTION 'Journal already posted'; END IF;

  SELECT p.status INTO v_period
    FROM fin.journal j LEFT JOIN fin.period p ON p.id = j.period_id
   WHERE j.id = p_journal;
  IF v_period = 'LOCKED' THEN RAISE EXCEPTION 'Period is locked; cannot post'; END IF;

  SELECT COALESCE(sum(debit),0), COALESCE(sum(credit),0)
    INTO v_debit, v_credit FROM fin.journal_line WHERE journal_id = p_journal;
  IF v_debit <> v_credit THEN
    RAISE EXCEPTION 'Journal not balanced: debit % <> credit %', v_debit, v_credit;
  END IF;
  IF v_debit = 0 THEN RAISE EXCEPTION 'Journal has no lines'; END IF;

  UPDATE fin.journal
     SET status='POSTED', posted_at=now(), checker_id=COALESCE(p_checker,checker_id)
   WHERE id = p_journal;
END $$ LANGUAGE plpgsql;

-- Posting rules: map operational events to accounts (§4.14 / §8.5). Parameters.
CREATE TABLE fin.posting_rule (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  event_type    text NOT NULL,            -- 'SALE_REVENUE','SALE_TAX_OUTPUT','COGS','AP_INVOICE'...
  dr_account_id uuid REFERENCES fin.account(id),
  cr_account_id uuid REFERENCES fin.account(id),
  notes         text,
  effective_from date NOT NULL DEFAULT CURRENT_DATE,
  effective_to   date,
  UNIQUE (company_id, event_type, effective_from)
);

-- ---------------------------------------------------------------------
-- Bank / cash + reconciliation (§4.14)
-- ---------------------------------------------------------------------
CREATE TABLE fin.bank_account (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  gl_account_id uuid NOT NULL REFERENCES fin.account(id),
  bank_name   text NOT NULL,
  account_no  text,
  ifsc        text,
  account_type text CHECK (account_type IN ('CURRENT','SAVINGS','CC','OD')),
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, gl_account_id)
);

CREATE TABLE fin.bank_statement (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  bank_account_id uuid NOT NULL REFERENCES fin.bank_account(id),
  statement_date date NOT NULL,
  opening_balance numeric(18,2),
  closing_balance numeric(18,2),
  imported_at   timestamptz NOT NULL DEFAULT now(),
  imported_by   uuid REFERENCES core.app_user(id)
);

CREATE TABLE fin.bank_statement_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  statement_id  uuid NOT NULL REFERENCES fin.bank_statement(id) ON DELETE CASCADE,
  txn_date      date NOT NULL,
  description   text,
  reference     text,
  debit         numeric(18,2) NOT NULL DEFAULT 0,
  credit        numeric(18,2) NOT NULL DEFAULT 0,
  matched_journal_id uuid REFERENCES fin.journal(id),
  match_status  text NOT NULL DEFAULT 'UNMATCHED' CHECK (match_status IN ('UNMATCHED','MATCHED','IGNORED')),
  reconciled_by uuid REFERENCES core.app_user(id),
  reconciled_at timestamptz
);

-- ---------------------------------------------------------------------
-- GST registers (§4.14) — tax professional validates rules/returns.
-- ---------------------------------------------------------------------
CREATE TABLE fin.gst_register (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  direction     text NOT NULL CHECK (direction IN ('OUTPUT','INPUT')),
  period_id     uuid REFERENCES fin.period(id),
  document_no   text,
  document_date date,
  party_gstin   text,
  taxable_value numeric(18,2) NOT NULL DEFAULT 0,
  cgst          numeric(18,2) NOT NULL DEFAULT 0,
  sgst          numeric(18,2) NOT NULL DEFAULT 0,
  igst          numeric(18,2) NOT NULL DEFAULT 0,
  cess          numeric(18,2) NOT NULL DEFAULT 0,
  hsn_sac       text,
  source_type   text,
  source_id     uuid,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_gst_reg ON fin.gst_register(company_id, direction, period_id);

-- ---------------------------------------------------------------------
-- Fixed assets + depreciation (§4.14)
-- ---------------------------------------------------------------------
CREATE TABLE fin.fixed_asset (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  code          text NOT NULL,
  name          text NOT NULL,
  category      text,
  capitalized_on date,
  cost          numeric(18,2) NOT NULL,
  depreciation_method text CHECK (depreciation_method IN ('SLM','WDV')),
  useful_life_months integer,
  salvage_value numeric(18,2) NOT NULL DEFAULT 0,
  accumulated_depreciation numeric(18,2) NOT NULL DEFAULT 0,
  status        text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','DISPOSED','WRITTEN_OFF')),
  disposed_on   date,
  disposal_value numeric(18,2),
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

CREATE TABLE fin.depreciation_entry (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  asset_id      uuid NOT NULL REFERENCES fin.fixed_asset(id) ON DELETE CASCADE,
  period_id     uuid REFERENCES fin.period(id),
  amount        numeric(18,2) NOT NULL,
  journal_id    uuid REFERENCES fin.journal(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['fin.account','fin.journal'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V011

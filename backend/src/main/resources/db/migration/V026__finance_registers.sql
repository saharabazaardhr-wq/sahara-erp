-- Sahara Bazaar ERP  |  V026  Finance registers (F4 TDS, F6 Loan/CC, F7 Budget)
-- Fixed assets, cost centers, GST register already exist (V011). This adds the
-- transactional registers the remaining finance phases need.
-- Depends on: V011 (fin), V001 (core)
-- =====================================================================

-- F7 · Budget (per account, per period)
CREATE TABLE IF NOT EXISTS fin.budget (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  account_id  uuid NOT NULL REFERENCES fin.account(id),
  period_code text NOT NULL,                       -- 'YYYY-MM' or 'YYYY-YY'
  amount      numeric(18,2) NOT NULL DEFAULT 0,
  note        text,
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, account_id, period_code)
);

-- F6 · Loan / CC / OD facilities
CREATE TABLE IF NOT EXISTS fin.loan (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  lender        text NOT NULL,
  loan_type     text NOT NULL DEFAULT 'TERM' CHECK (loan_type IN ('TERM','CC','OD','VEHICLE','OTHER')),
  account_no    text,
  principal     numeric(18,2) NOT NULL DEFAULT 0,
  interest_rate numeric(6,3) NOT NULL DEFAULT 0,   -- annual %
  start_date    date,
  tenure_months integer,
  emi           numeric(18,2) NOT NULL DEFAULT 0,
  outstanding   numeric(18,2) NOT NULL DEFAULT 0,
  status        text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','CLOSED')),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- F4 · TDS / TCS entries
CREATE TABLE IF NOT EXISTS fin.tds_entry (
  id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id   uuid NOT NULL REFERENCES core.company(id),
  party_name   text NOT NULL,
  pan          text,
  section      text NOT NULL,                       -- e.g. 194C, 194J, 194Q
  base_amount  numeric(18,2) NOT NULL DEFAULT 0,
  tds_rate     numeric(6,3) NOT NULL DEFAULT 0,
  tds_amount   numeric(18,2) NOT NULL DEFAULT 0,
  deducted_on  date,
  deposited    boolean NOT NULL DEFAULT false,
  challan_no   text,
  created_at   timestamptz NOT NULL DEFAULT now()
);

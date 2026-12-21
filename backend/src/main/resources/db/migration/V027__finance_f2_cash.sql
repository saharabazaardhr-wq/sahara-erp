-- Finance F2 · Module 8: Cash Management
-- Cash books per branch (MAIN/PETTY/TILL) mapped to GL, daily cash book with
-- carry-forward, POS till sessions (opening float -> expected -> counted ->
-- short/excess -> supervisor approval), cash movements (deposit-to-bank,
-- branch/book transfers, petty cash), and day lock/reopen.
--
-- Additive & F1-safe: adds a nullable branch_id to fin.journal (F2 multi-branch
-- requirement). Existing F1 journals keep branch_id NULL; nothing is rewritten.

-- 1) Multi-branch dimension on the GL journal header (nullable; F1 journals = NULL).
ALTER TABLE fin.journal ADD COLUMN IF NOT EXISTS branch_id uuid REFERENCES core.store(id);
CREATE INDEX IF NOT EXISTS ix_journal_branch ON fin.journal(company_id, branch_id);

-- 2) Cash book master: one per branch per type (MAIN / PETTY / TILL). Each maps
--    to a postable GL cash ledger so every movement hits the General Ledger.
CREATE TABLE fin.cash_book (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  branch_id     uuid NOT NULL REFERENCES core.store(id),
  code          text NOT NULL,
  name          text NOT NULL,
  book_type     text NOT NULL CHECK (book_type IN ('MAIN','PETTY','TILL')),
  gl_account_id uuid NOT NULL REFERENCES fin.account(id),
  imprest_limit numeric(18,2),            -- PETTY books only; top-up ceiling
  active        boolean NOT NULL DEFAULT true,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 0,
  UNIQUE (company_id, code)
);
CREATE INDEX ix_cash_book_branch ON fin.cash_book(company_id, branch_id);

-- 3) Daily cash book: opening balance carried forward from the prior day's
--    closing; LOCKED freezes a day so no back-dated movement can change it.
CREATE TABLE fin.cash_day (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id      uuid NOT NULL REFERENCES core.company(id),
  cash_book_id    uuid NOT NULL REFERENCES fin.cash_book(id),
  book_date       date NOT NULL,
  opening_balance numeric(18,2) NOT NULL DEFAULT 0,
  closing_balance numeric(18,2),
  status          text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','LOCKED')),
  locked_by       uuid,
  locked_at       timestamptz,
  created_at      timestamptz NOT NULL DEFAULT now(),
  version         integer NOT NULL DEFAULT 0,
  UNIQUE (cash_book_id, book_date)
);

-- 4) Till session (one POS shift): opening float, expected cash from the day's
--    cash sales + float, physically counted cash, and the short/excess variance.
CREATE TABLE fin.till_session (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  branch_id     uuid NOT NULL REFERENCES core.store(id),
  cash_book_id  uuid NOT NULL REFERENCES fin.cash_book(id),
  terminal_code text,
  cashier_id    uuid,
  opened_at     timestamptz NOT NULL DEFAULT now(),
  opening_float numeric(18,2) NOT NULL DEFAULT 0,
  expected_cash numeric(18,2),
  counted_cash  numeric(18,2),
  short_excess  numeric(18,2),           -- counted - expected (negative = short)
  status        text NOT NULL DEFAULT 'OPEN'
                  CHECK (status IN ('OPEN','COUNTED','APPROVED','REJECTED')),
  supervisor_id uuid,
  approved_at   timestamptz,
  notes         text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 0
);
CREATE INDEX ix_till_session_branch ON fin.till_session(company_id, branch_id, status);

-- 5) Denomination count lines captured at till close (500 x n, 200 x n, ...).
CREATE TABLE fin.till_denomination (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  till_session_id uuid NOT NULL REFERENCES fin.till_session(id) ON DELETE CASCADE,
  denom           numeric(10,2) NOT NULL,
  qty             integer NOT NULL DEFAULT 0,
  line_amount     numeric(18,2) NOT NULL DEFAULT 0
);

-- 6) Cash movement: every posted movement links to one GL journal, posted
--    idempotently (idempotency_key = 'CASH_TXN:<id>') via JournalService.
CREATE TABLE fin.cash_txn (
  id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id           uuid NOT NULL REFERENCES core.company(id),
  cash_book_id         uuid NOT NULL REFERENCES fin.cash_book(id),
  branch_id            uuid NOT NULL REFERENCES core.store(id),
  txn_date             date NOT NULL DEFAULT current_date,
  txn_type             text NOT NULL CHECK (txn_type IN
                         ('OPENING_FLOAT','SALE','PAYOUT','DEPOSIT_TO_BANK',
                          'TRANSFER_OUT','TRANSFER_IN','PETTY_EXPENSE','PETTY_TOPUP',
                          'SHORT_EXCESS','ADJUSTMENT')),
  direction            text NOT NULL CHECK (direction IN ('IN','OUT')),
  amount               numeric(18,2) NOT NULL CHECK (amount >= 0),
  counter_cash_book_id uuid REFERENCES fin.cash_book(id),     -- book/branch transfers
  bank_account_id      uuid REFERENCES fin.bank_account(id),  -- deposit-to-bank
  contra_account_id    uuid REFERENCES fin.account(id),       -- expense/income side
  till_session_id      uuid REFERENCES fin.till_session(id),
  reference_no         text,
  bill_photo_url       text,
  narration            text,
  journal_id           uuid REFERENCES fin.journal(id),
  status               text NOT NULL DEFAULT 'POSTED' CHECK (status IN ('POSTED','CANCELLED')),
  created_at           timestamptz NOT NULL DEFAULT now(),
  created_by           uuid,
  updated_at           timestamptz NOT NULL DEFAULT now(),
  updated_by           uuid,
  version              integer NOT NULL DEFAULT 0
);
CREATE INDEX ix_cash_txn_book_date ON fin.cash_txn(cash_book_id, txn_date);
CREATE INDEX ix_cash_txn_branch ON fin.cash_txn(company_id, branch_id, txn_date);

-- =====================================================================
-- Sahara Bazaar ERP  |  V008  POS & Checkout
-- Schema: pos
-- Blueprint refs: §4.7 (POS & Checkout), §11.1 (offline conflict/sync)
-- Depends on: V001, V002, V006 (inventory), V007 (pricing)
-- Notes:
--  * customer_id is a nullable uuid WITHOUT FK here; the FK to crm.customer
--    is added in V009 (forward-only ordering). Anonymous checkout allowed (§4.10).
--  * POS posting creates signed inv.stock_movement rows (V006) and finance
--    journals (V011) at the service layer; this module stores the sale,
--    tenders, applied promotions, overrides and the offline sync envelope.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS pos;

-- ---------------------------------------------------------------------
-- Terminal register (§4.7, §11.1): unique terminal id per store.
-- ---------------------------------------------------------------------
CREATE TABLE pos.terminal (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  code          text NOT NULL,              -- globally stable terminal ID
  name          text,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, code)
);

-- ---------------------------------------------------------------------
-- Cashier shift (§4.7): opening float, paid-in/out, close, expected vs actual.
-- ---------------------------------------------------------------------
CREATE TABLE pos.cashier_shift (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  terminal_id   uuid NOT NULL REFERENCES pos.terminal(id),
  cashier_id    uuid NOT NULL REFERENCES core.app_user(id),
  business_date date NOT NULL,
  opened_at     timestamptz NOT NULL DEFAULT now(),
  opening_float numeric(18,2) NOT NULL DEFAULT 0,
  closed_at     timestamptz,
  expected_cash numeric(18,2),            -- float + cash sales + paid-in - paid-out
  counted_cash  numeric(18,2),
  cash_variance numeric(18,2),            -- counted - expected (set at close)
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','CLOSING','CLOSED','VERIFIED')),
  verified_by   uuid REFERENCES core.app_user(id),
  verified_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  updated_at    timestamptz NOT NULL DEFAULT now(),
  version       integer NOT NULL DEFAULT 1
);
CREATE INDEX ix_shift_open ON pos.cashier_shift(terminal_id, status);

-- Paid-in / paid-out with reason (§4.7).
CREATE TABLE pos.shift_cash_movement (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  shift_id      uuid NOT NULL REFERENCES pos.cashier_shift(id) ON DELETE CASCADE,
  direction     text NOT NULL CHECK (direction IN ('PAID_IN','PAID_OUT','DROP','PICKUP')),
  amount        numeric(18,2) NOT NULL CHECK (amount > 0),
  reason        text NOT NULL,
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);

-- ---------------------------------------------------------------------
-- Sale (bill/invoice) header (§4.7)
-- Offline envelope (§11.1): terminal local sequence + globally unique
-- transaction UUID + catalog/price snapshot version are carried on the sale.
-- ---------------------------------------------------------------------
CREATE TABLE pos.sale (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  terminal_id   uuid NOT NULL REFERENCES pos.terminal(id),
  shift_id      uuid REFERENCES pos.cashier_shift(id),
  cashier_id    uuid NOT NULL REFERENCES core.app_user(id),
  customer_id   uuid,                       -- FK added in V009 (crm.customer); NULL = anonymous
  invoice_no    text,                        -- assigned at posting via core.next_document_no
  business_date date NOT NULL,
  -- offline / idempotency (§11.1)
  transaction_uuid uuid NOT NULL UNIQUE,     -- globally unique; duplicate replay returns prior result
  terminal_seq  bigint NOT NULL,             -- per-terminal local sequence
  catalog_version text,                      -- price/catalog snapshot the sale was priced against
  is_offline_origin boolean NOT NULL DEFAULT false,
  -- money (§8.2: DECIMAL, never float)
  gross_amount  numeric(18,2) NOT NULL DEFAULT 0,
  discount_amount numeric(18,2) NOT NULL DEFAULT 0,
  tax_amount    numeric(18,2) NOT NULL DEFAULT 0,
  net_amount    numeric(18,2) NOT NULL DEFAULT 0,
  rounding_amount numeric(18,2) NOT NULL DEFAULT 0,
  payable_amount numeric(18,2) NOT NULL DEFAULT 0,
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','SUSPENDED','COMPLETED','VOIDED','RETURNED','PARTIALLY_RETURNED')),
  inventory_posted boolean NOT NULL DEFAULT false,
  finance_posted   boolean NOT NULL DEFAULT false,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, invoice_no)
);
CREATE UNIQUE INDEX uq_sale_terminal_seq ON pos.sale(terminal_id, terminal_seq);
CREATE INDEX ix_sale_date ON pos.sale(company_id, store_id, business_date);
CREATE INDEX ix_sale_shift ON pos.sale(shift_id);

CREATE TABLE pos.sale_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id       uuid NOT NULL REFERENCES pos.sale(id) ON DELETE CASCADE,
  line_no       integer NOT NULL,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  barcode_scanned text,
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  qty           numeric(18,6) NOT NULL CHECK (qty <> 0),   -- negative for in-bill returns
  weight        numeric(18,6),                              -- for weighed goods
  unit_price    numeric(18,2) NOT NULL,                     -- effective price snapshot
  mrp           numeric(18,2),
  unit_cost     numeric(18,4),                              -- cost snapshot for COGS/margin
  discount_amount numeric(18,2) NOT NULL DEFAULT 0,
  tax_code_id   uuid REFERENCES core.tax_code(id),
  tax_amount    numeric(18,2) NOT NULL DEFAULT 0,
  line_net      numeric(18,2) NOT NULL DEFAULT 0,
  is_below_margin_floor boolean NOT NULL DEFAULT false,     -- flagged; needs override (§4.8)
  UNIQUE (sale_id, line_no)
);
CREATE INDEX ix_sale_line_product ON pos.sale_line(product_id);

-- Split tender + payment reference (§4.7). Idempotency key prevents duplicate capture.
CREATE TABLE pos.sale_tender (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id       uuid NOT NULL REFERENCES pos.sale(id) ON DELETE CASCADE,
  tender_type   text NOT NULL CHECK (tender_type IN ('CASH','UPI','CARD','GIFT_VOUCHER','STORE_CREDIT','LOYALTY_POINTS','OTHER')),
  amount        numeric(18,2) NOT NULL CHECK (amount > 0),
  reference_no  text,                        -- UPI/card txn ref, voucher no
  provider      text,
  idempotency_key text,                      -- prevents duplicate payment capture (§4.7)
  reconciled    boolean NOT NULL DEFAULT false,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_tender_idem ON pos.sale_tender(idempotency_key) WHERE idempotency_key IS NOT NULL;

-- Which promotion/offer applied and why (§4.8 explainability).
CREATE TABLE pos.sale_promotion (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id       uuid NOT NULL REFERENCES pos.sale(id) ON DELETE CASCADE,
  sale_line_id  uuid REFERENCES pos.sale_line(id) ON DELETE CASCADE,
  promotion_id  uuid REFERENCES price.promotion(id),
  coupon_id     uuid REFERENCES price.coupon(id),
  discount_amount numeric(18,2) NOT NULL DEFAULT 0,
  explanation   text NOT NULL,               -- human-readable reason the offer applied
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Manager override log (§4.7): discount, void, refund, price override,
-- no-sale drawer open, transaction cancellation.
-- ---------------------------------------------------------------------
CREATE TABLE pos.manager_override (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  sale_id       uuid REFERENCES pos.sale(id),
  terminal_id   uuid REFERENCES pos.terminal(id),
  override_type text NOT NULL CHECK (override_type IN
                 ('DISCOUNT','VOID','REFUND','PRICE_OVERRIDE','NO_SALE_DRAWER','CANCEL','BELOW_FLOOR')),
  cashier_id    uuid REFERENCES core.app_user(id),
  manager_id    uuid NOT NULL REFERENCES core.app_user(id),
  amount        numeric(18,2),
  reason        text NOT NULL,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_override_sale ON pos.manager_override(sale_id);

-- ---------------------------------------------------------------------
-- Offline transaction queue (§11.1)
-- Append-only encrypted envelope mirrored from the terminal. Server accepts
-- idempotent replay keyed on transaction_uuid; validation failures land in an
-- exception state and are never silently discarded or altered.
-- ---------------------------------------------------------------------
CREATE TABLE pos.offline_queue (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  company_id      uuid NOT NULL REFERENCES core.company(id),
  terminal_id     uuid NOT NULL REFERENCES pos.terminal(id),
  transaction_uuid uuid NOT NULL,            -- matches pos.sale.transaction_uuid
  terminal_seq    bigint NOT NULL,
  payload_cipher  bytea NOT NULL,            -- encrypted signed transaction blob
  created_time_device timestamptz NOT NULL,  -- device clock at creation
  catalog_version text,
  sync_status     text NOT NULL DEFAULT 'PENDING'
                   CHECK (sync_status IN ('PENDING','SYNCED','DUPLICATE','EXCEPTION')),
  sync_attempts   integer NOT NULL DEFAULT 0,
  exception_reason text,
  received_at     timestamptz NOT NULL DEFAULT now(),
  synced_at       timestamptz,
  UNIQUE (terminal_id, transaction_uuid)     -- idempotent replay guard
);
CREATE INDEX ix_offline_status ON pos.offline_queue(sync_status, received_at);

-- Idempotent sync resolver: returns prior result instead of double-posting (§11.1).
CREATE OR REPLACE FUNCTION pos.resolve_offline(p_terminal uuid, p_txn uuid)
RETURNS text AS $$
DECLARE v_status text;
BEGIN
  SELECT sync_status INTO v_status FROM pos.offline_queue
   WHERE terminal_id = p_terminal AND transaction_uuid = p_txn;
  IF FOUND THEN
    RETURN v_status;            -- already seen -> caller returns prior result
  END IF;
  RETURN 'NEW';
END $$ LANGUAGE plpgsql;

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['pos.terminal','pos.cashier_shift','pos.sale'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V008

-- =====================================================================
-- Sahara Bazaar ERP  |  V006  Inventory & Warehouse
-- Schema: inv
-- Blueprint refs: §4.6, §8.4 (stock ledger rules)
-- Depends on: V001..V005
-- CORE PRINCIPLE (§8.4): the signed, immutable movement ledger is the
-- source of truth. stock_balance is a maintained projection reconciled to it.
-- Never edit historical rows; corrections are new reason-coded movements.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS inv;

-- Stock statuses (§4.6)
DO $$ BEGIN
  CREATE TYPE inv.stock_status AS ENUM
    ('SELLABLE','RESERVED','QUARANTINE','DAMAGED','EXPIRED','IN_TRANSIT','NON_SELLABLE');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ---------------------------------------------------------------------
-- Immutable stock movement ledger (§8.4)
-- qty is signed: positive = into (location,status); negative = out of it.
-- Every movement cites a source document, user, timestamp and location.
-- Lot/expiry preserved at all downstream movements.
-- ---------------------------------------------------------------------
CREATE TABLE inv.stock_movement (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  movement_uuid uuid NOT NULL DEFAULT gen_random_uuid() UNIQUE,  -- external ref / idempotency
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  location_id   uuid REFERENCES cat.store_location(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  batch_no      text,
  expiry_date   date,
  stock_status  inv.stock_status NOT NULL DEFAULT 'SELLABLE',
  qty           numeric(18,6) NOT NULL CHECK (qty <> 0),         -- signed
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  unit_cost     numeric(18,4),                                   -- for valuation layers
  movement_type text NOT NULL CHECK (movement_type IN
                 ('RECEIPT','SALE','SALE_RETURN','TRANSFER_OUT','TRANSFER_IN',
                  'ADJUSTMENT','WASTAGE','COUNT_ADJUST','RESERVE','UNRESERVE',
                  'STATUS_CHANGE','OPENING')),
  source_type   text NOT NULL,          -- 'GRN','POS_SALE','TRANSFER','COUNT','ADJUSTMENT'...
  source_id     uuid,
  source_line_id uuid,
  business_date date NOT NULL DEFAULT CURRENT_DATE,
  posted_by     uuid REFERENCES core.app_user(id),
  reason_code   text,                    -- required for ADJUSTMENT/WASTAGE
  correlation_id uuid,
  created_at    timestamptz NOT NULL DEFAULT now()
);
-- Movement ledger is append-only: block UPDATE/DELETE.
CREATE OR REPLACE FUNCTION inv.block_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'inv.stock_movement is immutable (append-only, Blueprint §8.4)';
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_no_update BEFORE UPDATE ON inv.stock_movement
  FOR EACH ROW EXECUTE FUNCTION inv.block_mutation();
CREATE TRIGGER trg_no_delete BEFORE DELETE ON inv.stock_movement
  FOR EACH ROW EXECUTE FUNCTION inv.block_mutation();

CREATE INDEX ix_move_product_loc ON inv.stock_movement
  (company_id, product_id, store_id, warehouse_id, stock_status);
CREATE INDEX ix_move_source ON inv.stock_movement(source_type, source_id);
CREATE INDEX ix_move_batch ON inv.stock_movement(product_id, batch_no, expiry_date);
CREATE INDEX ix_move_business_date ON inv.stock_movement(company_id, business_date);

-- ---------------------------------------------------------------------
-- Stock balance projection (maintained from movements; reconciled, not authoritative)
-- One row per (scope, product, batch, status, location).
-- ---------------------------------------------------------------------
CREATE TABLE inv.stock_balance (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  location_id   uuid REFERENCES cat.store_location(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  batch_no      text NOT NULL DEFAULT '',             -- '' sentinel for non-batch items
  expiry_date   date,
  stock_status  inv.stock_status NOT NULL DEFAULT 'SELLABLE',
  qty           numeric(18,6) NOT NULL DEFAULT 0,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  -- NULLS NOT DISTINCT so NULL scope columns (warehouse/location) still collide
  -- and merge via ON CONFLICT instead of creating duplicate projection rows.
  UNIQUE NULLS NOT DISTINCT
    (company_id, store_id, warehouse_id, location_id, product_id, batch_no, stock_status)
);
CREATE INDEX ix_balance_product ON inv.stock_balance(company_id, product_id, stock_status);

-- Apply a movement to the balance projection (called after insert).
CREATE OR REPLACE FUNCTION inv.apply_movement() RETURNS trigger AS $$
BEGIN
  INSERT INTO inv.stock_balance AS b
    (company_id, store_id, warehouse_id, location_id, product_id, batch_no,
     expiry_date, stock_status, qty, updated_at)
  VALUES
    (NEW.company_id, NEW.store_id, NEW.warehouse_id, NEW.location_id, NEW.product_id,
     COALESCE(NEW.batch_no,''), NEW.expiry_date, NEW.stock_status, NEW.qty, now())
  ON CONFLICT (company_id, store_id, warehouse_id, location_id, product_id, batch_no, stock_status)
  DO UPDATE SET qty = b.qty + EXCLUDED.qty, updated_at = now();
  RETURN NULL;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_apply_movement AFTER INSERT ON inv.stock_movement
  FOR EACH ROW EXECUTE FUNCTION inv.apply_movement();

-- ---------------------------------------------------------------------
-- Replenishment parameters per SKU/store (§4.6)
-- ---------------------------------------------------------------------
CREATE TABLE inv.replenishment_param (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  min_qty       numeric(18,6),
  max_qty       numeric(18,6),
  reorder_point numeric(18,6),
  safety_stock  numeric(18,6),
  lead_time_days integer,
  review_period_days integer,
  pack_round_qty numeric(18,6),
  picking_policy text NOT NULL DEFAULT 'FEFO' CHECK (picking_policy IN ('FIFO','FEFO')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, warehouse_id, product_id)
);

-- ---------------------------------------------------------------------
-- Inter-store / warehouse transfer with in-transit (§4.6, §5.3)
-- ---------------------------------------------------------------------
CREATE TABLE inv.stock_transfer (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  from_store_id uuid REFERENCES core.store(id),
  from_warehouse_id uuid REFERENCES core.warehouse(id),
  to_store_id   uuid REFERENCES core.store(id),
  to_warehouse_id uuid REFERENCES core.warehouse(id),
  status        text NOT NULL DEFAULT 'REQUESTED'
                 CHECK (status IN ('REQUESTED','APPROVED','DISPATCHED','IN_TRANSIT','RECEIVED','CLOSED','CANCELLED')),
  dispatched_at timestamptz,
  received_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);

CREATE TABLE inv.stock_transfer_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  transfer_id   uuid NOT NULL REFERENCES inv.stock_transfer(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  batch_no      text,
  expiry_date   date,
  dispatched_qty numeric(18,6) NOT NULL DEFAULT 0,
  received_qty   numeric(18,6) NOT NULL DEFAULT 0,
  discrepancy_qty numeric(18,6) NOT NULL DEFAULT 0
);

-- ---------------------------------------------------------------------
-- Cycle counts / stocktake + reason-coded adjustments (§4.6)
-- ---------------------------------------------------------------------
CREATE TABLE inv.cycle_count (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  count_type    text NOT NULL DEFAULT 'CYCLE' CHECK (count_type IN ('CYCLE','FULL','ABC','SPOT')),
  is_blind      boolean NOT NULL DEFAULT true,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','COUNTED','RECOUNT','APPROVED','POSTED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);

CREATE TABLE inv.cycle_count_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  count_id      uuid NOT NULL REFERENCES inv.cycle_count(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  batch_no      text,
  system_qty    numeric(18,6),
  counted_qty   numeric(18,6),
  recount_qty   numeric(18,6),
  variance_qty  numeric(18,6) GENERATED ALWAYS AS (COALESCE(counted_qty,0) - COALESCE(system_qty,0)) STORED,
  reason_code   text
);

-- Standalone reason-coded adjustment (separate from count; approval required).
CREATE TABLE inv.stock_adjustment (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  reason_code   text NOT NULL,
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','POSTED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  UNIQUE (company_id, document_no)
);

CREATE TABLE inv.stock_adjustment_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  adjustment_id uuid NOT NULL REFERENCES inv.stock_adjustment(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  batch_no      text,
  qty_delta     numeric(18,6) NOT NULL CHECK (qty_delta <> 0),
  from_status   inv.stock_status,
  to_status     inv.stock_status,
  reason_code   text
);

-- ---------------------------------------------------------------------
-- Valuation layers (WAC/FIFO) — maintained per product/scope (§4.6).
-- Exact method selected by finance; applied consistently. Postings to GL in V011.
-- ---------------------------------------------------------------------
CREATE TABLE inv.valuation_layer (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  method        text NOT NULL CHECK (method IN ('WEIGHTED_AVG','FIFO')),
  qty_remaining numeric(18,6) NOT NULL,
  unit_cost     numeric(18,4) NOT NULL,
  source_movement_id bigint REFERENCES inv.stock_movement(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_valuation ON inv.valuation_layer(company_id, product_id, created_at);

-- ---------------------------------------------------------------------
-- Available-to-promise helper (§4.6): on_hand - reserved - quarantine - unavailable
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW inv.v_available_to_sell AS
SELECT company_id, store_id, warehouse_id, product_id,
       SUM(qty) FILTER (WHERE stock_status = 'SELLABLE')    AS on_hand,
       SUM(qty) FILTER (WHERE stock_status = 'RESERVED')    AS reserved,
       SUM(qty) FILTER (WHERE stock_status = 'QUARANTINE')  AS quarantine,
       GREATEST(
         COALESCE(SUM(qty) FILTER (WHERE stock_status = 'SELLABLE'),0)
         - COALESCE(SUM(qty) FILTER (WHERE stock_status = 'RESERVED'),0), 0
       ) AS available_to_sell
FROM inv.stock_balance
GROUP BY company_id, store_id, warehouse_id, product_id;

-- Triggers (master-ish tables only; ledger is immutable)
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'inv.replenishment_param','inv.stock_transfer','inv.cycle_count'
  ] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V006

-- =====================================================================
-- Sahara Bazaar ERP  |  V005  Goods Receiving / GRN / 3-way Match
-- Schema: proc
-- Blueprint refs: §4.5, §5.1
-- Depends on: V001..V004
-- Note: accepted qty updates stock only via inv.stock_movement (V006) at
--       the configured acceptance/posting point. This module records the
--       receipt documents and the match outcome; it does NOT mutate balances.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Goods Receipt Note (GRN)
-- ---------------------------------------------------------------------
CREATE TABLE proc.goods_receipt (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  po_id         uuid REFERENCES proc.purchase_order(id),      -- NULL only for approved blind receiving
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  receive_store_id     uuid REFERENCES core.store(id),
  receive_warehouse_id uuid REFERENCES core.warehouse(id),
  gate_entry_ref text,
  vehicle_no    text,
  is_blind      boolean NOT NULL DEFAULT false,               -- requires approval + audit (§4.5)
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','INSPECTED','POSTED','CANCELLED')),
  posted_at     timestamptz,                                  -- when stock was posted (V006)
  idempotency_key text,
  notes         text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no),
  CHECK (receive_store_id IS NOT NULL OR receive_warehouse_id IS NOT NULL)
);
CREATE UNIQUE INDEX uq_grn_idem ON proc.goods_receipt(company_id, idempotency_key)
  WHERE idempotency_key IS NOT NULL;
CREATE INDEX ix_grn_po ON proc.goods_receipt(po_id);

CREATE TABLE proc.goods_receipt_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  grn_id        uuid NOT NULL REFERENCES proc.goods_receipt(id) ON DELETE CASCADE,
  line_no       integer NOT NULL,
  po_line_id    uuid REFERENCES proc.purchase_order_line(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  -- quantities captured separately (§4.5)
  received_qty  numeric(18,6) NOT NULL DEFAULT 0,
  accepted_qty  numeric(18,6) NOT NULL DEFAULT 0,
  rejected_qty  numeric(18,6) NOT NULL DEFAULT 0,
  short_qty     numeric(18,6) NOT NULL DEFAULT 0,
  excess_qty    numeric(18,6) NOT NULL DEFAULT 0,
  -- batch / cold-chain attributes
  batch_no      text,
  mfg_date      date,
  expiry_date   date,
  received_temp numeric(6,2),
  -- pricing for purchase price variance (PPV) vs PO
  unit_rate     numeric(18,2),
  po_unit_rate  numeric(18,2),
  reject_reason text,
  UNIQUE (grn_id, line_no),
  CHECK (accepted_qty >= 0 AND rejected_qty >= 0)
);
CREATE INDEX ix_grn_line_product ON proc.goods_receipt_line(product_id);

-- Put-away tasks generated from accepted quantities (§4.5).
CREATE TABLE proc.putaway_task (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  grn_line_id   uuid NOT NULL REFERENCES proc.goods_receipt_line(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  qty           numeric(18,6) NOT NULL,
  to_location_id uuid REFERENCES cat.store_location(id),
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','IN_PROGRESS','DONE','CANCELLED')),
  assigned_to   uuid REFERENCES core.app_user(id),
  completed_at  timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Supplier invoice + three-way match (PO · GRN · Invoice), §4.5
-- Mismatch routed by quantity/price/tax/freight tolerance (tolerances = params).
-- ---------------------------------------------------------------------
CREATE TABLE proc.supplier_invoice (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  invoice_no    text NOT NULL,
  invoice_date  date NOT NULL,
  po_id         uuid REFERENCES proc.purchase_order(id),
  grn_id        uuid REFERENCES proc.goods_receipt(id),
  subtotal      numeric(18,2) NOT NULL DEFAULT 0,
  tax_total     numeric(18,2) NOT NULL DEFAULT 0,
  freight_total numeric(18,2) NOT NULL DEFAULT 0,
  grand_total   numeric(18,2) NOT NULL DEFAULT 0,
  match_status  text NOT NULL DEFAULT 'PENDING'
                 CHECK (match_status IN ('PENDING','MATCHED','EXCEPTION','APPROVED_WITH_VARIANCE','REJECTED')),
  payable_status text NOT NULL DEFAULT 'NOT_PAYABLE'
                 CHECK (payable_status IN ('NOT_PAYABLE','PAYABLE','PAID','PARTIALLY_PAID')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, supplier_id, invoice_no)
);

CREATE TABLE proc.invoice_match_exception (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  invoice_id    uuid NOT NULL REFERENCES proc.supplier_invoice(id) ON DELETE CASCADE,
  product_id    uuid REFERENCES cat.product(id),
  exception_type text NOT NULL CHECK (exception_type IN ('QTY','PRICE','TAX','FREIGHT','MISSING_GRN','OVER_RECEIPT')),
  po_value      numeric(18,4),
  grn_value     numeric(18,4),
  invoice_value numeric(18,4),
  tolerance_pct numeric(6,3),
  within_tolerance boolean,
  resolution    text,
  resolved_by   uuid REFERENCES core.app_user(id),
  resolved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Return to vendor + debit note (§4.5)
-- ---------------------------------------------------------------------
CREATE TABLE proc.return_to_vendor (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  grn_id        uuid REFERENCES proc.goods_receipt(id),
  reason        text NOT NULL,
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','DISPATCHED','CLOSED','CANCELLED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);

CREATE TABLE proc.return_to_vendor_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  rtv_id        uuid NOT NULL REFERENCES proc.return_to_vendor(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  qty           numeric(18,6) NOT NULL CHECK (qty > 0),
  batch_no      text,
  unit_rate     numeric(18,2),
  reason        text
);

CREATE TABLE proc.debit_note (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  rtv_id        uuid REFERENCES proc.return_to_vendor(id),
  invoice_id    uuid REFERENCES proc.supplier_invoice(id),
  amount        numeric(18,2) NOT NULL,
  tax_amount    numeric(18,2) NOT NULL DEFAULT 0,
  reason        text,
  evidence_url  text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  UNIQUE (company_id, document_no)
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'proc.goods_receipt','proc.supplier_invoice','proc.return_to_vendor'
  ] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V005

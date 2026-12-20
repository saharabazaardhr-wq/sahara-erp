-- =====================================================================
-- Sahara Bazaar ERP  |  V004  Procurement & Purchase Orders
-- Schema: proc
-- Blueprint refs: §4.4, §5.1 (Requisition-to-Payment)
-- Depends on: V001, V002, V003
-- =====================================================================

-- ---------------------------------------------------------------------
-- Purchase requisition (§4.4): from min/max, ROP, forecast, promo, manual.
-- ---------------------------------------------------------------------
CREATE TABLE proc.purchase_requisition (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  source_type   text NOT NULL DEFAULT 'MANUAL'
                 CHECK (source_type IN ('MANUAL','MIN_MAX','REORDER_POINT','FORECAST','PROMOTION')),
  department_id uuid REFERENCES cat.category(id),   -- department node
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','REJECTED','CONVERTED','CANCELLED')),
  notes         text,
  requested_by  uuid REFERENCES core.app_user(id),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);

CREATE TABLE proc.purchase_requisition_line (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  requisition_id  uuid NOT NULL REFERENCES proc.purchase_requisition(id) ON DELETE CASCADE,
  product_id      uuid NOT NULL REFERENCES cat.product(id),
  uom_id          uuid NOT NULL REFERENCES core.uom(id),
  requested_qty   numeric(18,6) NOT NULL CHECK (requested_qty > 0),
  -- suggested-order inputs (§4.4): on_hand + open_po + reserved + forecast - safety
  on_hand_qty     numeric(18,6),
  open_po_qty     numeric(18,6),
  reserved_qty    numeric(18,6),
  forecast_qty    numeric(18,6),
  safety_stock    numeric(18,6),
  suggested_qty   numeric(18,6),
  approved_qty    numeric(18,6),
  line_no         integer
);

-- ---------------------------------------------------------------------
-- Purchase order (§4.4): lifecycle Draft..Closed/Cancelled, versioned amends.
-- ---------------------------------------------------------------------
CREATE TABLE proc.purchase_order (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  document_no   text NOT NULL,
  document_date date NOT NULL DEFAULT CURRENT_DATE,
  supplier_id   uuid NOT NULL REFERENCES proc.supplier(id),
  purchase_mode text NOT NULL DEFAULT 'CENTRAL' CHECK (purchase_mode IN ('CENTRAL','STORE_DIRECT')),
  -- delivery location: a store or a warehouse (exactly one)
  delivery_store_id     uuid REFERENCES core.store(id),
  delivery_warehouse_id uuid REFERENCES core.warehouse(id),
  expected_delivery_date date,
  currency      char(3) NOT NULL DEFAULT 'INR',
  freight_total numeric(18,2) NOT NULL DEFAULT 0,
  terms         text,
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','SENT',
                                   'PARTIALLY_RECEIVED','RECEIVED','INVOICED','CLOSED','CANCELLED')),
  amendment_no  integer NOT NULL DEFAULT 0,          -- bumped on each approved amendment
  amend_reason  text,
  requisition_id uuid REFERENCES proc.purchase_requisition(id),
  quotation_id  uuid REFERENCES proc.supplier_quotation(id),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  idempotency_key text,                              -- external/API write guard (§9)
  notes         text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no),
  CHECK (delivery_store_id IS NOT NULL OR delivery_warehouse_id IS NOT NULL)
);
CREATE UNIQUE INDEX uq_po_idem ON proc.purchase_order(company_id, idempotency_key)
  WHERE idempotency_key IS NOT NULL;
CREATE INDEX ix_po_supplier ON proc.purchase_order(supplier_id, status);

CREATE TABLE proc.purchase_order_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  po_id         uuid NOT NULL REFERENCES proc.purchase_order(id) ON DELETE CASCADE,
  line_no       integer NOT NULL,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  uom_id        uuid NOT NULL REFERENCES core.uom(id),
  ordered_qty   numeric(18,6) NOT NULL CHECK (ordered_qty > 0),
  received_qty  numeric(18,6) NOT NULL DEFAULT 0,    -- maintained by GRN postings (V005)
  unit_rate     numeric(18,2) NOT NULL,
  discount_percent numeric(6,3) NOT NULL DEFAULT 0,
  tax_code_id   uuid REFERENCES core.tax_code(id),
  freight_alloc numeric(18,2) NOT NULL DEFAULT 0,
  line_total    numeric(18,2) GENERATED ALWAYS AS
                 (round(ordered_qty * unit_rate * (1 - discount_percent/100.0), 2)) STORED,
  expected_delivery_date date,
  UNIQUE (po_id, line_no)
);
CREATE INDEX ix_po_line_product ON proc.purchase_order_line(product_id);

-- Approval / exception workflow (§4.4): enforce budget, credit, approval limits.
-- Generic approval record reused across procurement docs.
CREATE TABLE proc.approval_action (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  object_type   text NOT NULL,        -- 'PO','REQUISITION','PAYMENT','PRICE_BELOW_FLOOR'...
  object_id     uuid NOT NULL,
  action        text NOT NULL CHECK (action IN ('SUBMIT','APPROVE','REJECT','ESCALATE','RETURN')),
  actor_user_id uuid REFERENCES core.app_user(id),
  limit_checked numeric(18,2),        -- the limit evaluated at decision time
  amount        numeric(18,2),
  reason        text,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_approval_object ON proc.approval_action(object_type, object_id);

-- PO status history (preserve all versions / transitions, §4.4).
CREATE TABLE proc.po_status_history (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  po_id       uuid NOT NULL REFERENCES proc.purchase_order(id) ON DELETE CASCADE,
  from_status text,
  to_status   text NOT NULL,
  reason      text,
  changed_by  uuid REFERENCES core.app_user(id),
  changed_at  timestamptz NOT NULL DEFAULT now()
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['proc.purchase_requisition','proc.purchase_order'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V004

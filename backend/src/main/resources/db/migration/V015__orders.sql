-- =====================================================================
-- Sahara Bazaar ERP  |  V015  Orders (online / B2B / delivery)
-- Schema: ord
-- Blueprint refs: §4.17 (E-commerce / Delivery readiness, Phase 2)
-- Depends on: V001..V014
-- Reservation model: placing an order posts a RESERVE movement (+qty into the
-- RESERVED status) so available-to-sell drops without touching SELLABLE.
-- Dispatch posts SALE (−SELLABLE) + UNRESERVE (−RESERVED); cancel posts UNRESERVE.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS ord;

CREATE TABLE ord.customer_order (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id      uuid NOT NULL REFERENCES core.company(id),
  document_no     text NOT NULL,
  channel         text NOT NULL DEFAULT 'ONLINE' CHECK (channel IN ('ONLINE','B2B','STORE')),
  customer_id     uuid REFERENCES crm.customer(id),      -- null = guest
  store_id        uuid REFERENCES core.store(id),        -- fulfilling store
  order_date      date NOT NULL DEFAULT CURRENT_DATE,
  status          text NOT NULL DEFAULT 'PLACED'
                  CHECK (status IN ('DRAFT','PLACED','RESERVED','PICKING','PACKED',
                                    'DISPATCHED','DELIVERED','CANCELLED','RETURNED')),
  delivery_type   text NOT NULL DEFAULT 'DELIVERY' CHECK (delivery_type IN ('PICKUP','DELIVERY')),
  delivery_address jsonb,
  delivery_slot   text,
  subtotal        numeric(18,2) NOT NULL DEFAULT 0,
  discount_amount numeric(18,2) NOT NULL DEFAULT 0,
  tax_amount      numeric(18,2) NOT NULL DEFAULT 0,
  total_amount    numeric(18,2) NOT NULL DEFAULT 0,
  payment_status  text NOT NULL DEFAULT 'UNPAID' CHECK (payment_status IN ('UNPAID','PAID','COD_PENDING')),
  idempotency_key text,
  notes           text,
  created_at      timestamptz NOT NULL DEFAULT now(),
  created_by      uuid,
  updated_at      timestamptz NOT NULL DEFAULT now(),
  updated_by      uuid,
  version         integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, document_no)
);
CREATE UNIQUE INDEX uq_order_idem ON ord.customer_order(company_id, idempotency_key)
  WHERE idempotency_key IS NOT NULL;
CREATE INDEX ix_order_customer ON ord.customer_order(customer_id);
CREATE INDEX ix_order_status ON ord.customer_order(company_id, status);

CREATE TABLE ord.order_line (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id        uuid NOT NULL REFERENCES ord.customer_order(id) ON DELETE CASCADE,
  line_no         integer NOT NULL,
  product_id      uuid NOT NULL REFERENCES cat.product(id),
  uom_id          uuid NOT NULL REFERENCES core.uom(id),
  qty             numeric(18,6) NOT NULL CHECK (qty > 0),
  unit_price      numeric(18,2) NOT NULL,
  discount_amount numeric(18,2) NOT NULL DEFAULT 0,
  tax_amount      numeric(18,2) NOT NULL DEFAULT 0,
  line_net        numeric(18,2) GENERATED ALWAYS AS
                  (round(qty * unit_price - discount_amount + tax_amount, 2)) STORED,
  reserved_qty    numeric(18,6) NOT NULL DEFAULT 0,
  picked_qty      numeric(18,6) NOT NULL DEFAULT 0,
  substitute_product_id uuid REFERENCES cat.product(id),
  status          text NOT NULL DEFAULT 'ORDERED'
                  CHECK (status IN ('ORDERED','RESERVED','PICKED','SUBSTITUTED','CANCELLED')),
  UNIQUE (order_id, line_no)
);
CREATE INDEX ix_order_line_product ON ord.order_line(product_id);

CREATE TABLE ord.delivery (
  id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id      uuid NOT NULL REFERENCES core.company(id),
  order_id        uuid NOT NULL REFERENCES ord.customer_order(id) ON DELETE CASCADE,
  rider_id        uuid REFERENCES core.app_user(id),
  status          text NOT NULL DEFAULT 'ASSIGNED'
                  CHECK (status IN ('ASSIGNED','PICKED_UP','EN_ROUTE','DELIVERED','FAILED')),
  assigned_at     timestamptz,
  picked_up_at    timestamptz,
  delivered_at    timestamptz,
  proof_url       text,
  notes           text,
  created_at      timestamptz NOT NULL DEFAULT now(),
  updated_at      timestamptz NOT NULL DEFAULT now(),
  version         integer NOT NULL DEFAULT 1
);
CREATE INDEX ix_delivery_order ON ord.delivery(order_id);
CREATE INDEX ix_delivery_rider ON ord.delivery(rider_id, status);

-- updated_at triggers (reuse core.set_updated_at from V001)
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['ord.customer_order','ord.delivery'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V015

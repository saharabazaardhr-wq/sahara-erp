-- =====================================================================
-- Sahara Bazaar ERP  |  V007  Pricing, Promotions & Offers
-- Schema: price
-- Blueprint refs: §4.8
-- Depends on: V001, V002
-- Note: base/selling/cost prices + history live in cat (V002). This module
--       adds the promotion engine inputs, margin controls and shelf labels.
--       The engine evaluation itself is service-layer; POS records which
--       offer applied and why in pos.sale_promotion (V008) for explainability.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS price;

-- ---------------------------------------------------------------------
-- Promotion header (§4.8)
-- stacking_priority + is_exclusive drive how multiple promos combine.
-- margin_floor / discount_cap enforce below-floor approval.
-- ---------------------------------------------------------------------
CREATE TABLE price.promotion (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  code          text NOT NULL,
  name          text NOT NULL,
  promo_type    text NOT NULL CHECK (promo_type IN
                 ('PERCENT','FIXED','MULTIBUY','BUNDLE','QTY_BREAK','COUPON','LOYALTY_REDEEM')),
  description   text,
  -- scheduling (§4.8): start/end, day-of-week mask, time window, channel, segment
  start_at      timestamptz NOT NULL,
  end_at        timestamptz,
  dow_mask      text,                  -- e.g. '1111100' Mon..Sun; NULL = all days
  time_from     time,
  time_to       time,
  channel       text NOT NULL DEFAULT 'STORE' CHECK (channel IN ('STORE','ONLINE','ALL')),
  customer_segment text,               -- NULL = all customers
  -- stacking control
  stacking_priority integer NOT NULL DEFAULT 100,  -- lower = applied first
  is_exclusive  boolean NOT NULL DEFAULT false,     -- blocks other promos when it applies
  -- margin controls
  margin_floor_percent numeric(6,3),   -- below-floor sale needs elevated approval
  discount_cap_percent numeric(6,3),
  -- budget & simulation
  budget_amount numeric(18,2),
  expected_margin_percent numeric(6,3),
  status        text NOT NULL DEFAULT 'DRAFT'
                 CHECK (status IN ('DRAFT','SIMULATED','APPROVED','ACTIVE','PAUSED','EXPIRED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);
CREATE INDEX ix_promo_active ON price.promotion(company_id, status, start_at, end_at);

-- Store applicability (empty set = all stores).
CREATE TABLE price.promotion_store (
  promotion_id uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  store_id     uuid NOT NULL REFERENCES core.store(id),
  PRIMARY KEY (promotion_id, store_id)
);

-- Conditions: what must be in the basket to trigger (SKU / category / min qty / min amount).
CREATE TABLE price.promotion_condition (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  promotion_id  uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  scope_type    text NOT NULL CHECK (scope_type IN ('PRODUCT','CATEGORY','BRAND','BASKET')),
  product_id    uuid REFERENCES cat.product(id),
  category_id   uuid REFERENCES cat.category(id),
  brand_id      uuid REFERENCES cat.brand(id),
  min_qty       numeric(18,6),
  min_amount    numeric(18,2)
);

-- Rewards: what the customer gets (percent/fixed off, free qty, bundle price).
CREATE TABLE price.promotion_reward (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  promotion_id  uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  reward_type   text NOT NULL CHECK (reward_type IN ('PERCENT_OFF','FIXED_OFF','FREE_QTY','BUNDLE_PRICE','POINTS')),
  value         numeric(18,4),         -- percent, amount, qty or points per reward_type
  applies_to    text NOT NULL DEFAULT 'MATCHING' CHECK (applies_to IN ('MATCHING','CHEAPEST','BASKET','SPECIFIC')),
  target_product_id uuid REFERENCES cat.product(id),
  max_reward_qty numeric(18,6)
);

-- Quantity-break tiers (e.g. 1-5 @ full, 6-11 @ -5%, 12+ @ -10%).
CREATE TABLE price.promotion_qty_break (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  promotion_id  uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  min_qty       numeric(18,6) NOT NULL,
  max_qty       numeric(18,6),
  discount_percent numeric(6,3),
  unit_price    numeric(18,2)
);

-- ---------------------------------------------------------------------
-- Coupons (for COUPON promotions)
-- ---------------------------------------------------------------------
CREATE TABLE price.coupon (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  promotion_id  uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  code          text NOT NULL,
  max_uses      integer,
  used_count    integer NOT NULL DEFAULT 0,
  per_customer_limit integer,
  valid_from    timestamptz,
  valid_to      timestamptz,
  status        text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','DISABLED','EXHAUSTED','EXPIRED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

-- ---------------------------------------------------------------------
-- Margin floor / discount cap by SKU or category (§4.8)
-- Below-floor sale requires elevated approval (enforced at POS, V008).
-- ---------------------------------------------------------------------
CREATE TABLE price.margin_rule (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  scope_type    text NOT NULL CHECK (scope_type IN ('PRODUCT','CATEGORY','GLOBAL')),
  product_id    uuid REFERENCES cat.product(id),
  category_id   uuid REFERENCES cat.category(id),
  min_margin_percent numeric(6,3),
  max_discount_percent numeric(6,3),
  effective_from date NOT NULL DEFAULT CURRENT_DATE,
  effective_to   date,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);
CREATE INDEX ix_margin_rule ON price.margin_rule(company_id, scope_type, product_id, category_id);

-- ---------------------------------------------------------------------
-- Promotion simulation record (§4.8): record expected margin & budget before publish.
-- ---------------------------------------------------------------------
CREATE TABLE price.promotion_simulation (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  promotion_id  uuid NOT NULL REFERENCES price.promotion(id) ON DELETE CASCADE,
  simulated_at  timestamptz NOT NULL DEFAULT now(),
  basis         text,                  -- 'history-30d', 'forecast'...
  est_units     numeric(18,6),
  est_revenue   numeric(18,2),
  est_discount  numeric(18,2),
  est_margin_percent numeric(6,3),
  within_budget boolean,
  simulated_by  uuid REFERENCES core.app_user(id)
);

-- ---------------------------------------------------------------------
-- Shelf price labels (§4.8, §4.2): generate by SKU/location/promo/effective date.
-- Labels auto-expire when the promo ends (service job flips status).
-- ---------------------------------------------------------------------
CREATE TABLE price.price_label (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  promotion_id  uuid REFERENCES price.promotion(id),
  label_type    text NOT NULL DEFAULT 'REGULAR' CHECK (label_type IN ('REGULAR','PROMO','MARKDOWN','SHELF_EDGE')),
  mrp           numeric(18,2),
  selling_price numeric(18,2),
  promo_price   numeric(18,2),
  effective_from timestamptz NOT NULL DEFAULT now(),
  effective_to   timestamptz,
  status        text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','PRINTED','EXPIRED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);
CREATE INDEX ix_price_label ON price.price_label(company_id, store_id, product_id, status);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['price.promotion','price.margin_rule'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V007

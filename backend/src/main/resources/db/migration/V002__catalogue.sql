-- =====================================================================
-- Sahara Bazaar ERP  |  V002  Catalogue & Store Layout
-- Schema: cat
-- Blueprint refs: §4.1 (Product & Catalogue), §4.2 (Category/Dept/Layout)
-- Depends on: V001
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS cat;

-- ---------------------------------------------------------------------
-- Hierarchy: department > category > subcategory > brand  (§4.2)
-- Single self-referencing tree allows configurable depth.
-- ---------------------------------------------------------------------
CREATE TABLE cat.category (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  parent_id   uuid REFERENCES cat.category(id),
  level_type  text NOT NULL CHECK (level_type IN ('DEPARTMENT','CATEGORY','SUBCATEGORY')),
  code        text NOT NULL,
  name        text NOT NULL,
  sort_order  integer NOT NULL DEFAULT 0,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);
CREATE INDEX ix_category_parent ON cat.category(parent_id);

CREATE TABLE cat.brand (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  is_private_label boolean NOT NULL DEFAULT false,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

-- ---------------------------------------------------------------------
-- Product / SKU master  (§4.1)
-- cost_method & valuation chosen by finance (consistent application, §4.6).
-- ---------------------------------------------------------------------
CREATE TABLE cat.product (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  sku           text NOT NULL,
  name          text NOT NULL,
  short_desc    text,
  long_desc     text,
  brand_id      uuid REFERENCES cat.brand(id),
  category_id   uuid REFERENCES cat.category(id),      -- lowest-level node (subcategory)
  hsn_sac       text,
  tax_code_id   uuid REFERENCES core.tax_code(id),
  base_uom_id   uuid NOT NULL REFERENCES core.uom(id), -- the stock-keeping unit of measure
  purchase_uom_id uuid REFERENCES core.uom(id),
  sale_uom_id   uuid REFERENCES core.uom(id),
  mrp           numeric(18,2),
  selling_price numeric(18,2),                          -- current effective (mirror of latest price_history)
  cost_method   text NOT NULL DEFAULT 'WEIGHTED_AVG' CHECK (cost_method IN ('WEIGHTED_AVG','FIFO','STANDARD')),
  food_flag     boolean NOT NULL DEFAULT false,         -- food / non-food classification
  is_weighed    boolean NOT NULL DEFAULT false,         -- variable-weight goods
  storage_req   text,                                   -- AMBIENT, CHILLED, FROZEN...
  is_batch_tracked  boolean NOT NULL DEFAULT false,
  is_expiry_tracked boolean NOT NULL DEFAULT false,
  replacement_sku_id uuid REFERENCES cat.product(id),   -- for discontinued -> replacement mapping
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, sku)                               -- SKU unique within company scope
);
CREATE INDEX ix_product_category ON cat.product(category_id);
CREATE INDEX ix_product_brand ON cat.product(brand_id);

-- Multiple barcodes per SKU incl. unit & case; uniqueness within company scope (§4.1).
CREATE TABLE cat.product_barcode (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  product_id  uuid NOT NULL REFERENCES cat.product(id) ON DELETE CASCADE,
  barcode     text NOT NULL,
  pack_type   text NOT NULL DEFAULT 'UNIT' CHECK (pack_type IN ('UNIT','CASE','PACK','INNER')),
  uom_id      uuid NOT NULL REFERENCES core.uom(id),
  is_weight_embedded boolean NOT NULL DEFAULT false,     -- variable-weight barcode (hardware/format confirmed)
  is_primary  boolean NOT NULL DEFAULT false,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, barcode)
);
CREATE INDEX ix_barcode_product ON cat.product_barcode(product_id);

-- Pack / UOM conversions per product (e.g. 1 CASE = 24 EA).
CREATE TABLE cat.product_uom_conversion (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  product_id  uuid NOT NULL REFERENCES cat.product(id) ON DELETE CASCADE,
  from_uom_id uuid NOT NULL REFERENCES core.uom(id),
  to_uom_id   uuid NOT NULL REFERENCES core.uom(id),
  factor      numeric(18,6) NOT NULL CHECK (factor > 0),  -- 1 from_uom = factor * to_uom
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, product_id, from_uom_id, to_uom_id)
);

-- Effective-dated price history with approval + full field audit (§4.1).
CREATE TABLE cat.price_history (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id) ON DELETE CASCADE,
  store_id      uuid REFERENCES core.store(id),          -- NULL = company-wide
  price_type    text NOT NULL CHECK (price_type IN ('MRP','SELLING','COST')),
  old_value     numeric(18,2),
  new_value     numeric(18,2) NOT NULL,
  reason        text,
  effective_from timestamptz NOT NULL DEFAULT now(),
  effective_to   timestamptz,
  approved_by   uuid REFERENCES core.app_user(id),
  approved_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);
CREATE INDEX ix_price_hist_product ON cat.price_history(product_id, price_type, effective_from DESC);

-- ---------------------------------------------------------------------
-- Store layout: aisle > bay > rack > shelf, plus zones (§4.2, §4.11)
-- Self-referencing location tree per store.
-- ---------------------------------------------------------------------
CREATE TABLE cat.store_location (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  store_id    uuid NOT NULL REFERENCES core.store(id),
  parent_id   uuid REFERENCES cat.store_location(id),
  loc_type    text NOT NULL CHECK (loc_type IN ('ZONE','AISLE','BAY','RACK','SHELF','BACKROOM','RECEIVING')),
  code        text NOT NULL,
  name        text,
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, code)
);
CREATE INDEX ix_store_location_parent ON cat.store_location(parent_id);

-- Map SKU -> shelf location(s) with planogram/capacity/facing (§4.2).
CREATE TABLE cat.product_location (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id) ON DELETE CASCADE,
  location_id   uuid NOT NULL REFERENCES cat.store_location(id),
  shelf_capacity   numeric(18,6),
  min_presentation numeric(18,6),
  facing_count     integer,
  planogram_ref    text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, product_id, location_id)
);

-- Assortment / ranging per store: unranged products are not auto-replenished (§4.2).
CREATE TABLE cat.store_assortment (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  store_id    uuid NOT NULL REFERENCES core.store(id),
  product_id  uuid NOT NULL REFERENCES cat.product(id) ON DELETE CASCADE,
  is_ranged   boolean NOT NULL DEFAULT true,
  effective_from date NOT NULL DEFAULT CURRENT_DATE,
  effective_to   date,
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid,
  updated_at  timestamptz NOT NULL DEFAULT now(),
  updated_by  uuid,
  version     integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, store_id, product_id)
);

-- Guard: block delete of a product that has transaction history is enforced at
-- service layer + FK RESTRICT from transactional tables (V004+). Masters use status.

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'cat.category','cat.brand','cat.product','cat.product_barcode',
    'cat.product_uom_conversion','cat.store_location','cat.product_location','cat.store_assortment'
  ] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V002

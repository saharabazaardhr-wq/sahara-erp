-- =====================================================================
-- Sahara Bazaar ERP  |  V014  MIS, Analytics & Anomaly signals
-- Schema: rpt
-- Blueprint refs: §4.18 (MIS/Analytics/AI), §13 (Reports)
-- Depends on: V001..V013
-- Notes:
--  * Reporting reads use views here (use materialized views / replicas in prod, §8).
--  * Forecasts & anomaly detections are produced by the service/AI layer and
--    STORED here. Per §4.18, AI never posts journals / approves / writes off /
--    changes prices autonomously; these tables are advisory until a human acts.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS rpt;

-- ---------------------------------------------------------------------
-- Daily sales (§13): by company/store/business date.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW rpt.v_daily_sales AS
SELECT s.company_id, s.store_id, s.business_date,
       count(*)                           AS bills,
       sum(s.gross_amount)                AS gross,
       sum(s.discount_amount)             AS discount,
       sum(s.tax_amount)                  AS tax,
       sum(s.net_amount)                  AS net
FROM pos.sale s
WHERE s.status IN ('COMPLETED','PARTIALLY_RETURNED')
GROUP BY s.company_id, s.store_id, s.business_date;

-- ---------------------------------------------------------------------
-- Category margin (§4.18): drill KPI → category → SKU.
-- Margin = net sale - cost (cost snapshot captured on the sale line).
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW rpt.v_category_margin AS
SELECT s.company_id, s.store_id, s.business_date,
       p.category_id, c.name AS category_name,
       sum(l.line_net)                              AS revenue,
       sum(COALESCE(l.unit_cost,0) * l.qty)         AS cost,
       sum(l.line_net) - sum(COALESCE(l.unit_cost,0) * l.qty) AS margin,
       CASE WHEN sum(l.line_net) <> 0
            THEN round(100.0 * (sum(l.line_net) - sum(COALESCE(l.unit_cost,0)*l.qty)) / sum(l.line_net), 2)
            ELSE 0 END                              AS margin_percent
FROM pos.sale_line l
JOIN pos.sale s     ON s.id = l.sale_id AND s.status IN ('COMPLETED','PARTIALLY_RETURNED')
JOIN cat.product p  ON p.id = l.product_id
LEFT JOIN cat.category c ON c.id = p.category_id
GROUP BY s.company_id, s.store_id, s.business_date, p.category_id, c.name;

-- ---------------------------------------------------------------------
-- Stock on hand & valuation (§4.6/§13).
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW rpt.v_stock_on_hand AS
SELECT b.company_id, b.store_id, b.warehouse_id, b.product_id, p.sku, p.name,
       sum(b.qty) FILTER (WHERE b.stock_status = 'SELLABLE') AS sellable_qty,
       sum(b.qty)                                            AS total_qty
FROM inv.stock_balance b
JOIN cat.product p ON p.id = b.product_id
GROUP BY b.company_id, b.store_id, b.warehouse_id, b.product_id, p.sku, p.name;

-- Near-expiry horizons (§4.12): expired / 0-2 / 3-7 / 8-30 days (thresholds configurable).
CREATE OR REPLACE VIEW rpt.v_near_expiry AS
SELECT b.company_id, b.store_id, b.product_id, p.sku, p.name,
       b.batch_no, b.expiry_date, b.qty,
       CASE
         WHEN b.expiry_date < CURRENT_DATE                         THEN 'EXPIRED'
         WHEN b.expiry_date <= CURRENT_DATE + 2                    THEN '0-2D'
         WHEN b.expiry_date <= CURRENT_DATE + 7                    THEN '3-7D'
         WHEN b.expiry_date <= CURRENT_DATE + 30                   THEN '8-30D'
         ELSE '30D+'
       END AS horizon
FROM inv.stock_balance b
JOIN cat.product p ON p.id = b.product_id
WHERE b.expiry_date IS NOT NULL AND b.qty > 0;

-- ---------------------------------------------------------------------
-- Supplier ageing (§13): outstanding by supplier with ageing buckets.
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW rpt.v_supplier_ageing AS
SELECT v.company_id, v.supplier_id, s.legal_name,
       sum(v.debit - v.credit) AS outstanding,
       sum((v.debit - v.credit)) FILTER (WHERE v.due_date >= CURRENT_DATE)                              AS not_due,
       sum((v.debit - v.credit)) FILTER (WHERE v.due_date <  CURRENT_DATE AND v.due_date >= CURRENT_DATE-30) AS d0_30,
       sum((v.debit - v.credit)) FILTER (WHERE v.due_date <  CURRENT_DATE-30 AND v.due_date >= CURRENT_DATE-60) AS d31_60,
       sum((v.debit - v.credit)) FILTER (WHERE v.due_date <  CURRENT_DATE-60)                           AS d60_plus
FROM proc.vendor_ledger v
JOIN proc.supplier s ON s.id = v.supplier_id
GROUP BY v.company_id, v.supplier_id, s.legal_name;

-- ---------------------------------------------------------------------
-- Demand forecast (§4.18): stored outputs with confidence + human override.
-- ---------------------------------------------------------------------
CREATE TABLE rpt.demand_forecast (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  horizon_start date NOT NULL,
  horizon_end   date NOT NULL,
  forecast_qty  numeric(18,6) NOT NULL,
  confidence    numeric(5,2),                  -- 0..100
  method        text,                          -- 'MA','ETS','SEASONAL'...
  data_as_of    timestamptz NOT NULL,          -- report/query period the figure rests on (§4.18)
  override_qty  numeric(18,6),                 -- human override
  override_by   uuid REFERENCES core.app_user(id),
  override_reason text,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_forecast ON rpt.demand_forecast(company_id, product_id, horizon_start);

-- ---------------------------------------------------------------------
-- Anomaly events (§4.18): unusual refunds, repeated voids, below-floor margin,
-- unusual stock adjustment, cash variance. Rule/AI output; advisory only.
-- ---------------------------------------------------------------------
CREATE TABLE rpt.anomaly_event (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  signal_type   text NOT NULL CHECK (signal_type IN
                 ('UNUSUAL_REFUND','REPEATED_VOID','MARGIN_BELOW_FLOOR','UNUSUAL_ADJUSTMENT','CASH_VARIANCE','OTHER')),
  severity      text NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW','MEDIUM','HIGH')),
  subject_type  text,                          -- 'CASHIER','PRODUCT','SHIFT','STORE'
  subject_id    uuid,
  detail        text NOT NULL,
  metric_value  numeric(18,4),
  threshold     numeric(18,4),
  data_as_of    timestamptz NOT NULL,          -- timestamp of the data the signal rests on (§4.18)
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','REVIEWED','DISMISSED','ESCALATED')),
  reviewed_by   uuid REFERENCES core.app_user(id),
  reviewed_at   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_anomaly ON rpt.anomaly_event(company_id, signal_type, status);

-- Helper view feeding the MARGIN_BELOW_FLOOR signal directly from POS lines.
CREATE OR REPLACE VIEW rpt.v_below_floor_sales AS
SELECT s.company_id, s.store_id, s.business_date, s.cashier_id,
       l.product_id, l.unit_price, l.unit_cost, l.qty, s.id AS sale_id
FROM pos.sale_line l
JOIN pos.sale s ON s.id = l.sale_id
WHERE l.is_below_margin_floor = true;

-- Helper view: cashier cash variance from shift close (feeds CASH_VARIANCE signal).
CREATE OR REPLACE VIEW rpt.v_cash_variance AS
SELECT company_id, store_id, cashier_id, business_date, terminal_id,
       expected_cash, counted_cash, cash_variance
FROM pos.cashier_shift
WHERE status IN ('CLOSED','VERIFIED') AND COALESCE(cash_variance,0) <> 0;

-- End V014

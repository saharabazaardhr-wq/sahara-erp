-- =====================================================================
-- Sahara Bazaar ERP  |  V010  Store Floor, Perishable & Wastage
-- Schema: ops
-- Blueprint refs: §4.11 (Floor Ops), §4.12 (Fresh/Perishable), §4.13 (Wastage/Shrinkage)
-- Depends on: V001, V002, V006
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS ops;

-- ---------------------------------------------------------------------
-- Floor task management (§4.11): replenishment, price verify, facing,
-- cleaning, expiry check, promotional display. Mobile accept/start/complete.
-- ---------------------------------------------------------------------
CREATE TABLE ops.task (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  task_type     text NOT NULL CHECK (task_type IN
                 ('REPLENISH','PRICE_VERIFY','FACING','CLEANING','EXPIRY_CHECK','PROMO_DISPLAY','OTHER')),
  title         text NOT NULL,
  detail        text,
  product_id    uuid REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  priority      text NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('LOW','NORMAL','HIGH','URGENT')),
  requires_evidence boolean NOT NULL DEFAULT false,
  requires_supervisor_verify boolean NOT NULL DEFAULT false,
  assigned_to   uuid REFERENCES core.app_user(id),
  due_at        timestamptz,
  status        text NOT NULL DEFAULT 'OPEN'
                 CHECK (status IN ('OPEN','ACCEPTED','IN_PROGRESS','COMPLETED','VERIFIED','CANCELLED')),
  accepted_at   timestamptz,
  started_at    timestamptz,
  completed_at  timestamptz,
  verified_by   uuid REFERENCES core.app_user(id),
  verified_at   timestamptz,
  source_type   text,                         -- 'SHELF_ALERT','SCHEDULE','MANUAL'
  source_id     uuid,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1
);
CREATE INDEX ix_task_store_status ON ops.task(company_id, store_id, status);
CREATE INDEX ix_task_assignee ON ops.task(assigned_to, status);

CREATE TABLE ops.task_evidence (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  task_id     uuid NOT NULL REFERENCES ops.task(id) ON DELETE CASCADE,
  photo_url   text,
  note        text,
  created_at  timestamptz NOT NULL DEFAULT now(),
  created_by  uuid
);

-- Shelf out-of-stock alert where shelf minimum breached but backroom stock exists (§4.11).
CREATE TABLE ops.shelf_alert (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  shelf_min     numeric(18,6),
  shelf_qty     numeric(18,6),
  backroom_qty  numeric(18,6),
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','TASKED','RESOLVED')),
  task_id       uuid REFERENCES ops.task(id),
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Checklists (§4.11, §4.16): opening/closing/housekeeping by zone & frequency.
-- ---------------------------------------------------------------------
CREATE TABLE ops.checklist (
  id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id  uuid NOT NULL REFERENCES core.company(id),
  code        text NOT NULL,
  name        text NOT NULL,
  frequency   text NOT NULL DEFAULT 'DAILY' CHECK (frequency IN ('DAILY','WEEKLY','MONTHLY','PER_SHIFT','ADHOC')),
  scope       text,                           -- STORE, DEPARTMENT, ZONE
  status      core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at  timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, code)
);

CREATE TABLE ops.checklist_item (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  checklist_id  uuid NOT NULL REFERENCES ops.checklist(id) ON DELETE CASCADE,
  seq           integer NOT NULL,
  text          text NOT NULL,
  requires_evidence boolean NOT NULL DEFAULT false
);

CREATE TABLE ops.checklist_run (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  checklist_id  uuid NOT NULL REFERENCES ops.checklist(id),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  business_date date NOT NULL DEFAULT CURRENT_DATE,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','COMPLETED','SIGNED_OFF')),
  performed_by  uuid REFERENCES core.app_user(id),
  signed_off_by uuid REFERENCES core.app_user(id),
  signed_off_at timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE ops.checklist_run_item (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  run_id        uuid NOT NULL REFERENCES ops.checklist_run(id) ON DELETE CASCADE,
  item_id       uuid NOT NULL REFERENCES ops.checklist_item(id),
  is_done       boolean NOT NULL DEFAULT false,
  value         text,
  evidence_url  text,
  note          text
);

-- ---------------------------------------------------------------------
-- Cold chain log (§4.12): receiving/holding temperature inspections.
-- (Receiving temp is also captured on GRN line in V005.)
-- ---------------------------------------------------------------------
CREATE TABLE ops.cold_chain_log (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  location_id   uuid REFERENCES cat.store_location(id),   -- freezer/chiller zone
  equipment_ref text,
  temperature   numeric(6,2) NOT NULL,
  unit          text NOT NULL DEFAULT 'C',
  within_range  boolean,
  recorded_by   uuid REFERENCES core.app_user(id),
  recorded_at   timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Near-expiry markdown (§4.12): price reduction with margin & approval.
-- Links to price.price_label (V007) when published.
-- ---------------------------------------------------------------------
CREATE TABLE ops.markdown (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid NOT NULL REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  batch_no      text,
  expiry_date   date,
  original_price numeric(18,2),
  markdown_price numeric(18,2) NOT NULL,
  reason        text NOT NULL DEFAULT 'NEAR_EXPIRY',
  margin_percent numeric(6,3),
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','ACTIVE','EXPIRED')),
  approved_by   uuid REFERENCES core.app_user(id),
  effective_from timestamptz,
  effective_to   timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid
);

-- ---------------------------------------------------------------------
-- Wastage / damage / shrinkage (§4.13)
-- Reason-coded; known wastage kept separate from unexplained shrinkage.
-- Posting to inventory is via inv.stock_movement (WASTAGE) at service layer.
-- ---------------------------------------------------------------------
CREATE TABLE ops.wastage (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  document_no   text NOT NULL,
  business_date date NOT NULL DEFAULT CURRENT_DATE,
  loss_class    text NOT NULL CHECK (loss_class IN ('KNOWN_WASTAGE','UNEXPLAINED_SHRINKAGE')),
  status        text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','POSTED','CANCELLED')),
  approved_by   uuid REFERENCES core.app_user(id),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  UNIQUE (company_id, document_no)
);

CREATE TABLE ops.wastage_line (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  wastage_id    uuid NOT NULL REFERENCES ops.wastage(id) ON DELETE CASCADE,
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  location_id   uuid REFERENCES cat.store_location(id),
  batch_no      text,
  qty           numeric(18,6) NOT NULL CHECK (qty > 0),
  unit          text,
  unit_cost     numeric(18,4),
  total_cost    numeric(18,2),
  reason_code   text NOT NULL CHECK (reason_code IN
                 ('EXPIRY','DAMAGE','HANDLING','QUALITY_REJECT','THEFT_SUSPECTED','COUNT_VARIANCE','OTHER')),
  evidence_url  text
);

-- Disposal evidence for expired/unsafe goods (§4.12).
CREATE TABLE ops.disposal (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  product_id    uuid NOT NULL REFERENCES cat.product(id),
  batch_no      text,
  qty           numeric(18,6) NOT NULL,
  reason        text NOT NULL,
  evidence_url  text,
  disposed_by   uuid REFERENCES core.app_user(id),
  disposed_at   timestamptz NOT NULL DEFAULT now()
);

-- Investigation case for repeated/high-value variance (§4.13).
CREATE TABLE ops.investigation_case (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  case_no       text NOT NULL,
  trigger_type  text,                          -- 'REPEAT_VARIANCE','HIGH_VALUE_LOSS'...
  subject       text,
  owner_id      uuid REFERENCES core.app_user(id),
  due_date      date,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','INVESTIGATING','RESOLVED','CLOSED')),
  findings      text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  UNIQUE (company_id, case_no)
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['ops.task'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V010

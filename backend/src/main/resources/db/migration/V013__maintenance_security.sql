-- =====================================================================
-- Sahara Bazaar ERP  |  V013  Maintenance, Housekeeping & Security
-- Schema: mnt
-- Blueprint refs: §4.16
-- Depends on: V001, V002 (locations), V003/V004 (PO/GRN for gate entry)
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS mnt;

-- Equipment asset register (§4.16): POS, scanners, printers, freezers,
-- refrigerators, AC, weighing scales, UPS, other.
CREATE TABLE mnt.equipment (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  code          text NOT NULL,
  name          text NOT NULL,
  equip_type    text NOT NULL CHECK (equip_type IN
                 ('POS','SCANNER','PRINTER','FREEZER','REFRIGERATOR','AC','WEIGHING_SCALE','UPS','CCTV','OTHER')),
  location_id   uuid REFERENCES cat.store_location(id),
  serial_no     text,
  purchase_date date,
  warranty_until date,
  fixed_asset_id uuid,                     -- optional link to fin.fixed_asset (V011)
  status        text NOT NULL DEFAULT 'OPERATIONAL'
                 CHECK (status IN ('OPERATIONAL','UNDER_MAINTENANCE','BREAKDOWN','RETIRED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  updated_at    timestamptz NOT NULL DEFAULT now(),
  updated_by    uuid,
  version       integer NOT NULL DEFAULT 1,
  UNIQUE (company_id, code)
);

-- Preventive maintenance schedule (§4.16).
CREATE TABLE mnt.pm_schedule (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  equipment_id  uuid NOT NULL REFERENCES mnt.equipment(id) ON DELETE CASCADE,
  frequency     text NOT NULL CHECK (frequency IN ('WEEKLY','MONTHLY','QUARTERLY','HALF_YEARLY','YEARLY')),
  next_due_date date,
  last_done_date date,
  vendor        text,
  notes         text,
  status        core.master_status NOT NULL DEFAULT 'ACTIVE',
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- Breakdown / maintenance ticket (§4.16): vendor, cost, downtime, closure evidence.
CREATE TABLE mnt.breakdown_ticket (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  equipment_id  uuid NOT NULL REFERENCES mnt.equipment(id),
  ticket_no     text NOT NULL,
  reported_at   timestamptz NOT NULL DEFAULT now(),
  reported_by   uuid REFERENCES core.app_user(id),
  issue         text NOT NULL,
  severity      text CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
  vendor        text,
  cost          numeric(18,2),
  downtime_minutes integer,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','IN_PROGRESS','RESOLVED','CLOSED')),
  resolved_at   timestamptz,
  closure_evidence_url text,
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (company_id, ticket_no)
);

-- Gate entry log (§4.16): supplier vehicles/deliveries, link to PO/GRN where possible.
CREATE TABLE mnt.gate_entry (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  warehouse_id  uuid REFERENCES core.warehouse(id),
  entry_no      text NOT NULL,
  vehicle_no    text,
  driver_name   text,
  supplier_id   uuid REFERENCES proc.supplier(id),
  po_id         uuid REFERENCES proc.purchase_order(id),
  grn_id        uuid REFERENCES proc.goods_receipt(id),
  purpose       text,
  entry_time    timestamptz NOT NULL DEFAULT now(),
  exit_time     timestamptz,
  recorded_by   uuid REFERENCES core.app_user(id),
  UNIQUE (company_id, entry_no)
);

-- Incident register (§4.16): safety, security, damage, suspected theft.
-- Evidence access is role-restricted (enforced at app layer).
CREATE TABLE mnt.incident (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  store_id      uuid REFERENCES core.store(id),
  incident_no   text NOT NULL,
  incident_type text NOT NULL CHECK (incident_type IN ('SAFETY','SECURITY','DAMAGE','SUSPECTED_THEFT','OTHER')),
  severity      text CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
  occurred_at   timestamptz,
  description   text,
  owner_id      uuid REFERENCES core.app_user(id),
  evidence_url  text,
  status        text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','INVESTIGATING','RESOLVED','CLOSED')),
  created_at    timestamptz NOT NULL DEFAULT now(),
  created_by    uuid,
  UNIQUE (company_id, incident_no)
);

-- Triggers
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['mnt.equipment'] LOOP
    EXECUTE format(
      'CREATE TRIGGER trg_set_updated_at BEFORE UPDATE ON %s
       FOR EACH ROW EXECUTE FUNCTION core.set_updated_at();', t);
  END LOOP;
END $$;

-- End V013

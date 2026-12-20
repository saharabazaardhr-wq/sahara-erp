-- =====================================================================
-- Sahara Bazaar ERP  |  V017  Staff login (username/password → JWT)
-- Seeds the company + two branches, and an admin login with all scopes.
-- Self-contained auth so the app is usable without an external IdP.
-- Depends on: V001 (core.company/store)
-- =====================================================================

-- A. Seed the company (idempotent on code)
INSERT INTO core.company (id, code, legal_name, trade_name, gstin)
VALUES ('11111111-1111-1111-1111-111111111111', 'SB', 'Sahara Bazaar India Pvt Ltd', 'Sahara Bazaar Hyper Mart', NULL)
ON CONFLICT (code) DO NOTHING;

-- B. Seed the two branches
INSERT INTO core.store (id, company_id, code, name, open_time, close_time)
VALUES
  ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111', 'BR1', 'Branch 1 — Sonha Road', '08:00', '21:00'),
  ('23232323-2323-2323-2323-232323232323', '11111111-1111-1111-1111-111111111111', 'BR2', 'Branch 2 — Sector 4 & 6 Road', '08:00', '21:00')
ON CONFLICT (company_id, code) DO NOTHING;

-- B2. Mirror the admin into core.app_user so audit FKs (created_by / verified_by
--     / corrected_by → core.app_user) are satisfied for actions by this login.
INSERT INTO core.app_user (id, company_id, username, full_name)
VALUES ('33333333-3333-3333-3333-333333333333', '11111111-1111-1111-1111-111111111111', 'admin', 'Mohit (Administrator)')
ON CONFLICT (company_id, username) DO NOTHING;

-- C. Login table (password-based; separate from core.app_user which is IdP-based)
CREATE TABLE IF NOT EXISTS core.app_login (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  username      text NOT NULL UNIQUE,
  password_hash text NOT NULL,
  full_name     text,
  scopes        text NOT NULL,            -- space-separated OAuth2 scopes
  is_active     boolean NOT NULL DEFAULT true,
  created_at    timestamptz NOT NULL DEFAULT now()
);

-- D. Seed the admin login (password: set at go-live; BCrypt hash below).
-- Scopes = every scope the API enforces, so the owner can use all modules.
INSERT INTO core.app_login (id, company_id, username, password_hash, full_name, scopes)
VALUES (
  '33333333-3333-3333-3333-333333333333',
  '11111111-1111-1111-1111-111111111111',
  'admin',
  '$2b$10$EhVbotqSY0tQ0YfYsxvnIespzoLpL.ooNzq1HHl9../PHrV/vpIby',
  'Mohit (Administrator)',
  'catalogue.read catalogue.write crm.read crm.write deliveries.read deliveries.update finance.post finance.read finance.write hr.attendance hr.read hr.write inventory.read maintenance.read maintenance.write ops.approve ops.read ops.write orders.fulfil orders.read orders.write pos.read pos.sell pricing.approve pricing.read pricing.write procurement.approve procurement.read procurement.write receiving.post receiving.read receiving.write reports.read reports.review returns.approve returns.read returns.write suppliers.approve suppliers.read suppliers.write'
)
ON CONFLICT (username) DO NOTHING;

-- End V017

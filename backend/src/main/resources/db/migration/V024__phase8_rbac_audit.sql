-- =====================================================================
-- Sahara Bazaar ERP  |  V024  Phase 8 — RBAC, audit, multi-entity, POSH isolation
-- Uses existing tables: core.app_login (V017), core.company (V001), audit.audit_log (V001).
-- Adds a dedicated POSH scope and grants it to the admin so POSH can be
-- isolated to a committee role instead of general hr.write.
-- Depends on: V017, V001
-- =====================================================================

-- Give the seeded admin the new posh.access + admin.manage scopes (idempotent).
UPDATE core.app_login
   SET scopes = scopes || ' posh.access'
 WHERE username = 'admin' AND scopes NOT LIKE '%posh.access%';

UPDATE core.app_login
   SET scopes = scopes || ' admin.manage'
 WHERE username = 'admin' AND scopes NOT LIKE '%admin.manage%';

-- End V024

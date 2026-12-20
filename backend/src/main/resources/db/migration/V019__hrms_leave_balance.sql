-- =====================================================================
-- Sahara Bazaar ERP  |  V019  HRMS Phase 2 — Leave balances
-- Attendance, shift_roster, leave and overtime tables already exist (V012);
-- this adds per-employee leave balances to support Leave Management (#07).
-- Depends on: V012 (hr)
-- =====================================================================

CREATE TABLE IF NOT EXISTS hr.leave_balance (
  id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  company_id    uuid NOT NULL REFERENCES core.company(id),
  employee_id   uuid NOT NULL REFERENCES hr.employee(id) ON DELETE CASCADE,
  leave_type    text NOT NULL,              -- CL, SL, EL, ...
  year          integer NOT NULL,
  entitled      numeric(5,1) NOT NULL DEFAULT 0,
  used          numeric(5,1) NOT NULL DEFAULT 0,
  UNIQUE (company_id, employee_id, leave_type, year)
);

CREATE INDEX IF NOT EXISTS idx_leave_balance_emp ON hr.leave_balance(company_id, employee_id);

-- End V019

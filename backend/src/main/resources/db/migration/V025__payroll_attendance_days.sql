-- Sahara Bazaar ERP  |  V025  Attendance → Payroll link
-- Adds attendance-derived day counts to each payroll line so the salary sheet
-- shows present / paid / month days and salary can be prorated by attendance.
-- Depends on: V012 (hr.payroll_line), V020 (payroll breakdown)
-- =====================================================================

ALTER TABLE hr.payroll_line
  ADD COLUMN IF NOT EXISTS present_days numeric(5,1) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS paid_days    numeric(5,1) NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS month_days   numeric(5,1) NOT NULL DEFAULT 0;

-- Geo-tagged attendance (GPS mark from the field) alongside manual mark.
ALTER TABLE hr.attendance
  ADD COLUMN IF NOT EXISTS latitude    numeric(10,7),
  ADD COLUMN IF NOT EXISTS longitude   numeric(10,7),
  ADD COLUMN IF NOT EXISTS geo_address text;

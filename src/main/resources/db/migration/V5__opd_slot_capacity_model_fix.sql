-- =====================================================
-- V4__opd_slot_capacity_model_fix.sql
-- Fix slot capacity model: emergency-only overflow
-- =====================================================

BEGIN;

-- =====================================================
-- 1. REMOVE QUOTA-BASED COLUMNS (obsolete & dangerous)
-- =====================================================

ALTER TABLE slots
  DROP COLUMN IF EXISTS emergency_quota,
  DROP COLUMN IF EXISTS paid_quota,
  DROP COLUMN IF EXISTS general_quota,
  DROP COLUMN IF EXISTS total_capacity;

-- =====================================================
-- 2. ENSURE CAPACITY-BASED MODEL EXISTS
-- =====================================================

ALTER TABLE slots
  ADD COLUMN IF NOT EXISTS normal_capacity INT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS emergency_capacity INT NOT NULL DEFAULT 0;

-- =====================================================
-- 3. HARD SAFETY CHECKS (doctor protection)
-- =====================================================

ALTER TABLE slots
  ADD CONSTRAINT chk_slot_capacity_non_negative
  CHECK (
    normal_capacity >= 0
    AND emergency_capacity >= 0
  );

-- =====================================================
-- 4. SLOT COUNTERS — ALIGN WITH CAPACITY MODEL
-- =====================================================

-- Rename columns for semantic clarity
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_name = 'slot_counters'
      AND column_name = 'general_used'
  ) THEN
    ALTER TABLE slot_counters
      RENAME COLUMN general_used TO normal_used;
  END IF;
END $$;

-- Ensure required columns exist
ALTER TABLE slot_counters
  ADD COLUMN IF NOT EXISTS normal_used INT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS emergency_used INT NOT NULL DEFAULT 0;

-- =====================================================
-- 5. COUNTER SANITY CONSTRAINTS
-- =====================================================

ALTER TABLE slot_counters
  ADD CONSTRAINT chk_slot_counter_non_negative
  CHECK (
    normal_used >= 0
    AND emergency_used >= 0
  );

-- =====================================================
-- 6. STRONG DB-LEVEL HARD CAP ENFORCEMENT
-- =====================================================

CREATE OR REPLACE FUNCTION enforce_slot_capacity_v4()
RETURNS TRIGGER AS $$
DECLARE
  v_normal_capacity    INT;
  v_emergency_capacity INT;
BEGIN
  SELECT
    s.normal_capacity,
    s.emergency_capacity
  INTO
    v_normal_capacity,
    v_emergency_capacity
  FROM slots s
  WHERE s.slot_id = NEW.slot_id;

  IF NEW.normal_used > v_normal_capacity THEN
    RAISE EXCEPTION
      'Normal capacity exceeded for slot % (used %, limit %)',
      NEW.slot_id, NEW.normal_used, v_normal_capacity;
  END IF;

  IF NEW.emergency_used > v_emergency_capacity THEN
    RAISE EXCEPTION
      'Emergency capacity exceeded for slot % (used %, limit %)',
      NEW.slot_id, NEW.emergency_used, v_emergency_capacity;
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_enforce_slot_capacity ON slot_counters;

CREATE TRIGGER trg_enforce_slot_capacity
AFTER INSERT OR UPDATE ON slot_counters
FOR EACH ROW
EXECUTE FUNCTION enforce_slot_capacity_v4();
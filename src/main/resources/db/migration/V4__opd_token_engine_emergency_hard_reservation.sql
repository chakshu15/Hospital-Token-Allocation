-- =====================================================
-- V4__opd_token_engine_emergency_hard_reservation.sql
-- Emergency isolation, overflow safety, and DB invariants
-- =====================================================

BEGIN;

-- =====================================================
-- 1. Strong queue type domain (prevents enum drift)
-- =====================================================

CREATE DOMAIN queue_type AS VARCHAR(10)
CHECK (VALUE IN ('NORMAL', 'EMERGENCY'));

-- =====================================================
-- 2. Slot: hard-reserved emergency capacity
-- =====================================================

ALTER TABLE slots
ADD COLUMN normal_capacity INT,
ADD COLUMN emergency_capacity INT;

UPDATE slots
SET
  emergency_capacity = emergency_quota,
  normal_capacity = total_capacity - emergency_quota;

ALTER TABLE slots
ALTER COLUMN normal_capacity SET NOT NULL,
ALTER COLUMN emergency_capacity SET NOT NULL;

ALTER TABLE slots
ADD CONSTRAINT chk_capacity_split
CHECK (normal_capacity + emergency_capacity = total_capacity);

-- =====================================================
-- 3. Slot counters: binary capacity model (safe)
-- =====================================================

ALTER TABLE slot_counters
DROP COLUMN IF EXISTS paid_used,
DROP COLUMN IF EXISTS general_used;


ALTER TABLE slot_counters
ADD COLUMN IF NOT EXISTS normal_used INT NOT NULL DEFAULT 0,
ADD COLUMN IF NOT EXISTS emergency_used INT NOT NULL DEFAULT 0;

-- =====================================================
-- 4. Token request: emergency flag (DB-enforced)
-- =====================================================

ALTER TABLE token_requests
ADD COLUMN is_emergency BOOLEAN NOT NULL DEFAULT FALSE,
ADD COLUMN queue queue_type NOT NULL DEFAULT 'NORMAL';

-- Emergency requests must map correctly
ALTER TABLE token_requests
ADD CONSTRAINT chk_emergency_queue_match
CHECK (
  (is_emergency = TRUE AND queue = 'EMERGENCY')
  OR
  (is_emergency = FALSE AND queue = 'NORMAL')
);

CREATE INDEX idx_token_requests_queue_priority
ON token_requests (slot_id, queue, priority_rank, created_at);

-- =====================================================
-- 5. Tokens: queue awareness (audit + safety)
-- =====================================================

ALTER TABLE tokens
ADD COLUMN queue queue_type NOT NULL DEFAULT 'NORMAL';

-- =====================================================
-- 6. Emergency-safe capacity enforcement (CRITICAL)
-- =====================================================

CREATE OR REPLACE FUNCTION enforce_slot_capacity()
RETURNS TRIGGER AS $$
DECLARE
  normal_cap INT;
  emergency_cap INT;
BEGIN
  SELECT s.normal_capacity, s.emergency_capacity
  INTO normal_cap, emergency_cap
  FROM slots s
  WHERE s.slot_id = NEW.slot_id;

  IF NEW.normal_used > normal_cap THEN
    RAISE EXCEPTION
      'Normal capacity exceeded for slot % (used %, cap %)',
      NEW.slot_id, NEW.normal_used, normal_cap;
  END IF;

  IF NEW.emergency_used > emergency_cap THEN
    RAISE EXCEPTION
      'Emergency capacity exceeded for slot % (used %, cap %)',
      NEW.slot_id, NEW.emergency_used, emergency_cap;
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_enforce_slot_capacity ON slot_counters;

CREATE TRIGGER trg_enforce_slot_capacity
BEFORE UPDATE ON slot_counters
FOR EACH ROW
EXECUTE FUNCTION enforce_slot_capacity();

-- =====================================================
-- 7. Waitlist: queue-aware ordering
-- =====================================================

ALTER TABLE waitlist
ADD COLUMN queue queue_type NOT NULL DEFAULT 'NORMAL';

CREATE INDEX idx_waitlist_slot_queue_priority
ON waitlist (slot_id, queue, priority, enqueued_at);

-- =====================================================
-- 8. Allocation events: emergency visibility
-- =====================================================

ALTER TABLE allocation_events
ADD COLUMN queue queue_type;

CREATE INDEX idx_allocation_events_queue
ON allocation_events (queue, created_at);

-- =====================================================
-- 9. Safety invariant: emergency cannot be downgraded
-- =====================================================

CREATE OR REPLACE FUNCTION prevent_emergency_downgrade()
RETURNS TRIGGER AS $$
BEGIN
  IF OLD.queue = 'EMERGENCY' AND NEW.queue = 'NORMAL' THEN
    RAISE EXCEPTION 'Emergency token/request cannot be downgraded';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_emergency_downgrade_requests
BEFORE UPDATE ON token_requests
FOR EACH ROW
EXECUTE FUNCTION prevent_emergency_downgrade();

CREATE TRIGGER trg_prevent_emergency_downgrade_tokens
BEFORE UPDATE ON tokens
FOR EACH ROW
EXECUTE FUNCTION prevent_emergency_downgrade();

COMMIT;

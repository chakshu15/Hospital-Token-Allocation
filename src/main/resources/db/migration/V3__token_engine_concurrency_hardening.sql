-- =====================================================
-- V3__opd_token_engine_concurrency_hardening.sql
-- Concurrency, ordering, and safety hardening
-- =====================================================

-- =====================================================
-- 1. Strong enum-like domains (future-proof)
-- =====================================================

CREATE DOMAIN token_state AS VARCHAR(20)
CHECK (
  VALUE IN (
    'PENDING',
    'CONFIRMED',
    'WAITLISTED',
    'CHECKED_IN',
    'SERVED',
    'CANCELLED',
    'NO_SHOW',
    'REJECTED'
  )
);

CREATE DOMAIN slot_status AS VARCHAR(20)
CHECK (VALUE IN ('OPEN', 'PAUSED', 'CLOSED'));

-- =====================================================
-- 2. Allocation lock per slot (critical for concurrency)
-- =====================================================
-- Only ONE allocator (worker/service) can allocate a slot at a time

CREATE TABLE slot_allocation_locks (
  slot_id        UUID PRIMARY KEY,
  locked_by      VARCHAR(100) NOT NULL,   -- workerId / serviceId
  locked_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at     TIMESTAMP NOT NULL,

  CONSTRAINT fk_lock_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id)
);

CREATE INDEX idx_slot_allocation_locks_expiry
  ON slot_allocation_locks (expires_at);

-- =====================================================
-- 3. Deterministic priority ordering
-- =====================================================
-- Avoid starvation & ambiguity when priorities are equal

ALTER TABLE token_requests
ADD COLUMN priority_rank INT NOT NULL DEFAULT 0;

-- priority_rank meaning (example):
-- 0 = Emergency
-- 1 = Paid
-- 2 = Follow-up
-- 3 = General

CREATE INDEX idx_token_requests_priority_order
  ON token_requests (slot_id, priority_rank, created_at);

-- =====================================================
-- 4. Token uniqueness hardening
-- =====================================================
-- Prevent multiple tokens for same patient + slot

CREATE UNIQUE INDEX uq_patient_slot_token
  ON tokens (patient_id, slot_id)
  WHERE state NOT IN ('CANCELLED', 'REJECTED');

-- =====================================================
-- 5. Slot time validity enforcement
-- =====================================================
-- Prevent allocation after slot end time

ALTER TABLE slots
ADD COLUMN allocation_cutoff TIMESTAMP;

UPDATE slots
SET allocation_cutoff =
  (slot_date + end_time);

ALTER TABLE slots
ALTER COLUMN allocation_cutoff SET NOT NULL;

CREATE INDEX idx_slots_allocation_cutoff
  ON slots (allocation_cutoff);

-- =====================================================
-- 6. Slot counters consistency protection
-- =====================================================
-- Optimistic locking via version column

ALTER TABLE slot_counters
ADD CONSTRAINT slot_counter_version_check
CHECK (version >= 0);

-- =====================================================
-- 7. Waitlist promotion safety
-- =====================================================
-- Prevent same request being waitlisted twice

CREATE UNIQUE INDEX uq_waitlist_request
  ON waitlist (request_id);

-- =====================================================
-- 8. Allocation event classification
-- =====================================================
-- Helps analytics & debugging at scale

ALTER TABLE allocation_events
ADD COLUMN severity VARCHAR(20) DEFAULT 'INFO'
CHECK (severity IN ('INFO', 'WARN', 'ERROR', 'CRITICAL'));

CREATE INDEX idx_allocation_events_severity
  ON allocation_events (severity, created_at);

-- =====================================================
-- 9. Slot hard-cap enforcement (DB-level guard)
-- =====================================================
-- This prevents ANY bug from exceeding capacity

CREATE OR REPLACE FUNCTION enforce_slot_capacity()
RETURNS TRIGGER AS $$
DECLARE
  total_used INT;
  total_capacity INT;
BEGIN
  SELECT
    (emergency_used + paid_used + general_used),
    s.total_capacity
  INTO total_used, total_capacity
  FROM slot_counters sc
  JOIN slots s ON s.slot_id = sc.slot_id
  WHERE sc.slot_id = NEW.slot_id;

  IF total_used > total_capacity THEN
    RAISE EXCEPTION 'Slot capacity exceeded for slot %', NEW.slot_id;
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_enforce_slot_capacity
AFTER UPDATE ON slot_counters
FOR EACH ROW
EXECUTE FUNCTION enforce_slot_capacity();

-- =====================================================
-- 10. Read model performance indexes
-- =====================================================

CREATE INDEX idx_tokens_doctor_slot_state
  ON tokens (doctor_id, slot_id, state);

CREATE INDEX idx_tokens_allocated_time
  ON tokens (allocated_at);


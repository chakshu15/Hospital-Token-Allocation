-- Enable UUID support
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE doctors (
  doctor_id        UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  name             VARCHAR(100) NOT NULL,
  specialization   VARCHAR(100),
  is_active        BOOLEAN NOT NULL DEFAULT TRUE,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


-- Slots (Doctor + Date + Time)
CREATE TABLE slots (
  slot_id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  doctor_id          UUID NOT NULL,
  slot_date          DATE NOT NULL,
  start_time         TIME NOT NULL,
  end_time           TIME NOT NULL,

  total_capacity     INT NOT NULL,
  emergency_quota    INT NOT NULL,
  paid_quota         INT NOT NULL,
  general_quota      INT NOT NULL,

  status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_slot_doctor
    FOREIGN KEY (doctor_id)
    REFERENCES doctors (doctor_id),

  CONSTRAINT capacity_check
    CHECK (
      emergency_quota + paid_quota + general_quota = total_capacity
    ),

  CONSTRAINT slot_status_check
    CHECK (status IN ('OPEN', 'PAUSED', 'CLOSED'))
);

CREATE INDEX idx_slots_doctor_date
  ON slots (doctor_id, slot_date);


-- Token Requests (Ingress / Async / Idempotent)
CREATE TABLE token_requests (
  request_id       UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

  idempotency_key  VARCHAR(100) NOT NULL,

  patient_id       VARCHAR(50) NOT NULL,
  doctor_id        UUID NOT NULL,
  slot_id          UUID NOT NULL,

  priority         INT NOT NULL,
  source           VARCHAR(30) NOT NULL,

  status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_request_doctor
    FOREIGN KEY (doctor_id)
    REFERENCES doctors (doctor_id),

  CONSTRAINT fk_request_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id),

  CONSTRAINT request_status_check
    CHECK (status IN ('PENDING', 'PROCESSED', 'FAILED'))
);

-- Exactly-once ingestion guarantee
CREATE UNIQUE INDEX uq_token_requests_idempotency
  ON token_requests (idempotency_key);

CREATE INDEX idx_token_requests_slot_created
  ON token_requests (slot_id, created_at);

-- Tokens (Single Source of Truth)
CREATE TABLE tokens (
  token_id        UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  request_id      UUID NOT NULL,

  patient_id      VARCHAR(50) NOT NULL,
  doctor_id       UUID NOT NULL,
  slot_id         UUID NOT NULL,

  priority        INT NOT NULL,
  source          VARCHAR(30) NOT NULL,

  state           VARCHAR(20) NOT NULL,
  allocated_at    TIMESTAMP,
  checked_in_at   TIMESTAMP,
  completed_at    TIMESTAMP,

  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_token_request
    FOREIGN KEY (request_id)
    REFERENCES token_requests (request_id),

  CONSTRAINT fk_token_doctor
    FOREIGN KEY (doctor_id)
    REFERENCES doctors (doctor_id),

  CONSTRAINT fk_token_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id),

  CONSTRAINT token_state_check
    CHECK (
      state IN (
        'PENDING',
        'CONFIRMED',
        'WAITLISTED',
        'CHECKED_IN',
        'SERVED',
        'CANCELLED',
        'NO_SHOW',
        'REJECTED'
      )
    )
);

-- Prevent multiple active tokens per patient
CREATE UNIQUE INDEX uq_active_token_per_patient
  ON tokens (patient_id)
  WHERE state IN ('CONFIRMED', 'CHECKED_IN');

CREATE INDEX idx_tokens_slot_state
  ON tokens (slot_id, state);

-- Slot Counters (Derived / Eventually Consistent)
CREATE TABLE slot_counters (
  slot_id        UUID PRIMARY KEY,

  emergency_used INT NOT NULL DEFAULT 0,
  paid_used      INT NOT NULL DEFAULT 0,
  general_used   INT NOT NULL DEFAULT 0,

  version        INT NOT NULL DEFAULT 0,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_counter_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id)
);


-- Waitlist
CREATE TABLE waitlist (
  waitlist_id    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  slot_id        UUID NOT NULL,
  request_id     UUID NOT NULL,

  priority       INT NOT NULL,
  enqueued_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_waitlist_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id),

  CONSTRAINT fk_waitlist_request
    FOREIGN KEY (request_id)
    REFERENCES token_requests (request_id)
);

CREATE INDEX idx_waitlist_slot_priority
  ON waitlist (slot_id, priority, enqueued_at);


-- Allocation Events (Audit Trail + Structured Actor)
CREATE TABLE allocation_events (
  event_id       UUID PRIMARY KEY DEFAULT uuid_generate_v4(),

  slot_id        UUID,
  token_id       UUID,

  event_type     VARCHAR(50) NOT NULL,

  actor_type     VARCHAR(30) NOT NULL,   -- USER / SYSTEM / SERVICE / ADMIN
  actor_id       VARCHAR(100),           -- userId / serviceName / jobId
  actor_source   VARCHAR(50),            -- API / CRON / WORKER / ADMIN_PANEL

  metadata       JSONB,

  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

  CONSTRAINT fk_event_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id),

  CONSTRAINT fk_event_token
    FOREIGN KEY (token_id)
    REFERENCES tokens (token_id)
);

CREATE INDEX idx_allocation_events_slot_created
  ON allocation_events (slot_id, created_at);


-- Slot Queue Mapping (Infra Abstraction)
CREATE TABLE slot_queue_mapping (
  slot_id        UUID PRIMARY KEY,
  queue_name     VARCHAR(100) NOT NULL,
  partition_key  VARCHAR(100) NOT NULL,

  CONSTRAINT fk_queue_slot
    FOREIGN KEY (slot_id)
    REFERENCES slots (slot_id)
);

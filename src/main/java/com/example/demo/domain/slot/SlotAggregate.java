package com.example.demo.domain.slot;

import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.SlotStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class SlotAggregate {

    private final UUID slotId;

    private final int normalCapacity;
    private final int emergencyQuota;
    private final UUID doctorId;

    private int normalUsed;
    private int emergencyUsed;

    private SlotStatus status;
    private final Instant allocationCutoff;

    public SlotAggregate(
            UUID slotId,

            int normalCapacity,
            int emergencyQuota,
            UUID doctorId,
            int normalUsed,
            int emergencyUsed,
            SlotStatus status,
            Instant allocationCutoff
    ) {

        if (normalCapacity < 0 || emergencyQuota < 0) {
            throw new IllegalArgumentException("Capacities cannot be negative");
        }

        if (normalUsed < 0 || emergencyUsed < 0) {
            throw new IllegalArgumentException("Usage counters cannot be negative");
        }

        if (normalUsed > normalCapacity) {
            throw new IllegalStateException("Normal usage exceeds capacity");
        }

        if (emergencyUsed > emergencyQuota) {
            throw new IllegalStateException("Emergency usage exceeds quota");
        }

        this.slotId = slotId;
        this.normalCapacity = normalCapacity;
        this.emergencyQuota = emergencyQuota;
        this.normalUsed = normalUsed;
        this.emergencyUsed = emergencyUsed;
        this.doctorId = doctorId;
        this.status = status;
        this.allocationCutoff = allocationCutoff;
    }


    /* =======================
       Allocation decision
       ======================= */

    public AllocationDecision decide(QueueType queueType, Instant now) {

        if (status != SlotStatus.OPEN) {
            return AllocationDecision.reject("Slot is not open");
        }

        if (now.isAfter(allocationCutoff)) {
            return AllocationDecision.reject("Allocation cutoff passed");
        }

        // Normal queue
        if (queueType == QueueType.NORMAL) {
            if (normalUsed < normalCapacity) {
                normalUsed++;
                return AllocationDecision.allocateNormal();
            }
            return AllocationDecision.waitlist("Normal capacity exhausted");
        }

        // Emergency queue
        if (queueType == QueueType.EMERGENCY) {

            // 1️⃣ Use emergency quota first
            if (emergencyUsed < emergencyQuota) {
                emergencyUsed++;
                return AllocationDecision.allocateEmergency();
            }

            // 2️⃣ Overflow into normal capacity
            if (normalUsed < normalCapacity) {
                normalUsed++;
                return AllocationDecision.allocateEmergency();
            }

            return AllocationDecision.reject("Slot fully exhausted");
        }

        return AllocationDecision.reject("Unsupported queue type");
    }

    public AllocationDecision tryAllocate(QueueType queue, Instant now) {

        // 1. Slot must be open
        if (status != SlotStatus.OPEN) {
            return AllocationDecision.reject("Slot not open");
        }

        // 2. Cutoff enforcement
        if (now.isAfter(allocationCutoff)) {
            return AllocationDecision.reject("Allocation cutoff passed");
        }

        // 3. Emergency queue (overflow allowed ONLY here)
        if (queue == QueueType.EMERGENCY) {
            if (emergencyUsed < emergencyQuota) {
                emergencyUsed++;
                return AllocationDecision.allocateEmergency();
            }
            return AllocationDecision.waitlist("Emergency quota exhausted");
        }

        // 4. Normal / Paid / Follow-up (NO overflow)
        if (normalUsed < normalCapacity) {
            normalUsed++;
            return AllocationDecision.allocateNormal();
        }

        // 5. Slot full
        return AllocationDecision.waitlist("Slot full");
    }


    public int getRemainingNormal() {
        return normalCapacity - normalUsed;
    }

    public int getRemainingEmergency() {
        return emergencyQuota - emergencyUsed;
    }

    public void rollback(boolean emergency) {

        if (emergency) {
            if (emergencyUsed <= 0) {
                throw new IllegalStateException("Emergency counter underflow");
            }
            emergencyUsed--;
            return;
        }

        if (normalUsed <= 0) {
            throw new IllegalStateException("Normal counter underflow");
        }
        normalUsed--;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public UUID getDoctorId() {
        return doctorId;
    }

}

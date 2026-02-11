package com.example.demo.domain.slot;

public final class AllocationDecision {

    private final boolean allocated;
    private final boolean emergency;
    private final boolean waitlisted;
    private final String reason;

    private AllocationDecision(boolean allocated, boolean emergency, boolean waitlisted, String reason) {
        this.allocated = allocated;
        this.emergency = emergency;
        this.waitlisted = waitlisted;
        this.reason = reason;
    }

    public static AllocationDecision allocateNormal() {
        return new AllocationDecision(true, false, false, null);
    }

    public static AllocationDecision allocateEmergency() {
        return new AllocationDecision(true, true, false, null);
    }

    public static AllocationDecision waitlist(String reason) {
        return new AllocationDecision(false, false, true, reason);
    }

    public static AllocationDecision reject(String reason) {
        return new AllocationDecision(false, false, false, reason);
    }

    // ---- getters ----
    public boolean isAllocated() {
        return allocated;
    }

    public boolean isEmergency() {
        return emergency;
    }

    public boolean isWaitlisted() {
        return waitlisted;
    }

    public boolean isRejected() {
        return !allocated && !waitlisted;
    }

    public String getReason() {
        return reason;
    }
}

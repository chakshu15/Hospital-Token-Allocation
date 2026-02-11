package com.example.demo.domain.token;

import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.TokenState;

import java.util.UUID;

public final class TokenAggregate {

    private final UUID tokenId;
    private final UUID requestId;
    private final UUID patientId;
    private final UUID doctorId;
    private final UUID slotId;


    private final QueueType queueType;
    private final int priority;
    private final String source;
    private TokenState state;
    private boolean consumedEmergencyCapacity;

    public TokenAggregate(
            UUID tokenId,
            UUID requestId,
            UUID patientId,
            UUID doctorId,
            UUID slotId,
            QueueType queueType,
            int priority,
            String source
    ) {
        this.tokenId = tokenId;
        this.requestId = requestId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.slotId = slotId;
        this.queueType = queueType;
        this.priority = priority;
        this.source = source;
        this.state = TokenState.PENDING;
    }

    public static TokenAggregate createToken(
            UUID tokenId,
            UUID requestId,
            UUID patientId,
            UUID doctorId,
            UUID slotId,
            QueueType queueType,
            int priority,
            String source,
            TokenState initialState
    ) {
        TokenAggregate token = new TokenAggregate(
                tokenId,
                requestId,
                patientId,
                doctorId,
                slotId,
                queueType,
                priority,
                source
        );
        if (initialState != null && initialState != TokenState.PENDING) {
            token.state = initialState;
        }
        return token;
    }


    /* =======================
       State transitions
       ======================= */

    public void confirm(boolean emergency) {
        requireState(TokenState.PENDING);
        this.consumedEmergencyCapacity = emergency;
        this.state = TokenState.CONFIRMED;
    }

    public void waitlist() {
        requireState(TokenState.PENDING);
        this.state = TokenState.WAITLISTED;
    }

    public void cancel() {
        if (state != TokenState.CONFIRMED && state != TokenState.WAITLISTED) {
            throw new IllegalStateException(
                    "Only confirmed or waitlisted tokens can be cancelled"
            );
        }
        this.state = TokenState.CANCELLED;
    }

    /* =======================
       Getters
       ======================= */

    public UUID getTokenId() { return tokenId; }
    public UUID getRequestId() { return requestId; }
    public UUID getPatientId() { return patientId; }
    public UUID getDoctorId() { return doctorId; }
    public UUID getSlotId() { return slotId; }
    public QueueType getQueueType() { return queueType; }
    public int getPriority() { return priority; }
    public String getSource() { return source; }
    public TokenState getState() { return state; }
    public boolean usedEmergencyCapacity() { return consumedEmergencyCapacity; }

    private void requireState(TokenState expected) {
        if (state != expected) {
            throw new IllegalStateException(
                    "Invalid transition from " + state + ", expected " + expected
            );
        }
    }
}

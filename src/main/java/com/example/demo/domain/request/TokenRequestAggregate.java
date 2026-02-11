package com.example.demo.domain.request;


import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.TokenState;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class TokenRequestAggregate{
    private final UUID requestId;
    private final UUID patientId;
    private final UUID doctorId;
    private final UUID slotId;
    private final QueueType queueType;
    private final int priority;
    private final String source;
    private final String idempotencyKey;
    private final boolean emergency;

    private TokenState status;
    @Getter
    private UUID tokenId;
    private String rejectionReason;
    private Instant updatedAt;

    public TokenRequestAggregate(
            UUID requestId,
            UUID patientId,
            UUID doctorId,
            UUID slotId,
            QueueType queueType,
            int priority,
            String source,
            String idempotencyKey,
            boolean emergency
    ) {
        this.requestId = requestId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.slotId = slotId;
        this.queueType = queueType;
        this.priority = priority;
        this.source = source;
        this.idempotencyKey = idempotencyKey;
        this.emergency = emergency;
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public static TokenRequestAggregate create(
            UUID requestId,
            UUID patientId,
            UUID doctorId,
            UUID slotId,
            QueueType queueType,
            int priority,
            String source,
            String idempotencyKey,
            boolean emergency
    ) {
        return new TokenRequestAggregate(
                requestId,
                patientId,
                doctorId,
                slotId,
                queueType,
                priority,
                source,
                idempotencyKey,
                emergency
        );
    }
    public void markConfirmed(UUID tokenId) {
        if (this.status != TokenState.PENDING) {
            throw new InvalidTokenRequestStateException(
                    "Cannot confirm token request in state: " + status
            );
        }
        this.status = TokenState.CONFIRMED;
        this.tokenId = tokenId;
        this.updatedAt = Instant.now();
    }

    public void markRejected() {
        if (this.status != TokenState.PENDING) {
            throw new InvalidTokenRequestStateException(
                    "Cannot reject token request in state: " + status
            );
        }
        this.status = TokenState.REJECTED;
    }
    
    
    /* =========================
       State guards
       ========================= */

    public boolean isPending() {
        return status == TokenState.PENDING;
    }

    /* =========================
       State transitions
       ========================= */

 

    public void markWaitlisted(String reason) {
        ensurePending();
        this.status = TokenState.WAITLISTED;
        this.rejectionReason = reason;
        this.updatedAt = Instant.now();
    }
    public void markWaitlisted() {
        if (status != TokenState.PENDING) {
            throw new IllegalStateException("Cannot waitlist in state " + status);
        }
        this.status = TokenState.WAITLISTED;
    }


    public void markRejected(String reason) {
        ensurePending();
        this.status = TokenState.REJECTED;
        this.rejectionReason = reason;
        this.updatedAt = Instant.now();
    }

    /* =========================
       Invariant enforcement
       ========================= */

    private void ensurePending() {
        if (status != TokenState.PENDING) {
            throw new IllegalStateException(
                    "TokenRequest is not pending. Current state: " + status
            );
        }
    }

    public boolean isEmergency() {
        return this.queueType == QueueType.EMERGENCY;
    }

    public boolean isPaid() {
        return this.queueType == QueueType.NORMAL;
    }

    public boolean isGeneral() {
        return this.queueType == QueueType.NORMAL;
    }



    public UUID getRequestId() {
        return requestId;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public QueueType getQueueType() {
        return queueType;
    }

    public TokenState getStatus() {
        return status;
    }

}

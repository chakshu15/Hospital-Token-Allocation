package com.example.demo.infrastructure.persistence.entity;

import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.TokenState;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(
        name = "token_requests",
        indexes = {
                @Index(name = "idx_token_requests_slot", columnList = "slot_id"),
                @Index(name = "idx_token_requests_state", columnList = "status")
        }
)
public class TokenRequestEntity {

    @Id
    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "is_emergency", nullable = false)
    private boolean emergency;

    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Enumerated(EnumType.STRING)
    @Column(name = "queue", nullable = false)
    private QueueType queueType;

    @Column(name = "priority", nullable = false)
    private int priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TokenState status;

    @Column(name = "issued_token_id")
    private UUID issuedTokenId;

    @Column(name = "source", nullable = false)
    private String source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        requestId = requestId == null ? UUID.randomUUID() : requestId;
        if (idempotencyKey == null) {
            idempotencyKey = UUID.randomUUID().toString();
        }
        if (source == null) {
            source = "API";
        }
        createdAt = LocalDateTime.now();
    }
}

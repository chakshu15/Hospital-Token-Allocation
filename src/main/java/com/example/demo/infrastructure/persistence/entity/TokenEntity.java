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
        name = "tokens",
        indexes = {
                @Index(
                        name = "idx_tokens_doctor_slot_state",
                        columnList = "doctor_id, slot_id, state"
                ),
                @Index(
                        name = "idx_tokens_allocated_time",
                        columnList = "allocated_at"
                )
        }
)
public class TokenEntity {

    @Id
    @Column(name = "token_id", nullable = false, updatable = false)
    private UUID tokenId;

    @Column(name = "request_id", nullable = false, updatable = false)
    private UUID requestId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private String patientId;

    @Column(name = "doctor_id", nullable = false, updatable = false)
    private UUID doctorId;

    @Column(name = "slot_id", nullable = false, updatable = false)
    private UUID slotId;

    @Column(name = "priority", nullable = false)
    private int priority;

    @Column(name = "source", nullable = false)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 20)
    private TokenState state;

    @Enumerated(EnumType.STRING)
    @Column(name = "queue", nullable = false, length = 20)
    private QueueType queueType;

    /**
     * Set ONLY when token is CONFIRMED
     */
    @Column(name = "allocated_at")
    private LocalDateTime allocatedAt;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (tokenId == null) {
            tokenId = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
    }
}

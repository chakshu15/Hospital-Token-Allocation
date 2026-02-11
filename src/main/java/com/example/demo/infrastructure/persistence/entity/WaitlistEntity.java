package com.example.demo.infrastructure.persistence.entity;

import com.example.demo.domain.enums.QueueType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter
@Entity
@Table(
        name = "waitlist",
        indexes = {
                @Index(name = "idx_waitlist_slot_priority", columnList = "slot_id, priority, enqueued_at")
        }
)
public class WaitlistEntity {

    @Id
    @Column(name = "waitlist_id", nullable = false)
    private UUID waitlistId;

    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Column(name = "priority", nullable = false)
    private int priority;

    @Column(name = "enqueued_at", nullable = false)
    private LocalDateTime enqueuedAt;

    @Enumerated(EnumType.STRING)
    @Column(name ="queue", nullable = false)
    private QueueType queue;

    @PrePersist
    void onCreate() {
        waitlistId = waitlistId == null ? UUID.randomUUID() : waitlistId;
        enqueuedAt = LocalDateTime.now();
    }
}


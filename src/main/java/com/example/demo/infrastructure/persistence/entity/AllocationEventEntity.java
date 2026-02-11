package com.example.demo.infrastructure.persistence.entity;

import com.example.demo.domain.enums.QueueType;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "allocation_events",
        indexes = {
                @Index(name = "idx_allocation_events_slot_created", columnList = "slot_id, created_at")
        }
)
public class AllocationEventEntity {

    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "slot_id")
    private UUID slotId;

    @Column(name = "token_id")
    private UUID tokenId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "actor_type", nullable = false, length = 30)
    private String actorType;

    @Column(name = "actor_id", length = 100)
    private String actorId;

    @Column(name = "actor_source", length = 50)
    private String actorSource;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name ="queue", nullable = false)
    private QueueType queue;

    @PrePersist
    void onCreate() {
        eventId = eventId == null ? UUID.randomUUID() : eventId;
        createdAt = LocalDateTime.now();
    }
}


package com.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "slot_counters")
public class SlotCounterEntity {

    @Id
    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Column(name = "normal_used", nullable = false)
    private int normalUsed;

    @Column(name = "emergency_used", nullable = false)
    private int emergencyUsed;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

}

package com.example.demo.infrastructure.persistence.entity;

import com.example.demo.domain.enums.SlotStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.*;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "slots")
public class SlotEntity {

    /* ============================
       Getters (setters optional)
       ============================ */
    @Id
    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "allocation_cutoff", nullable = false)
    private LocalDateTime allocationCutoff;

    @Column(name = "normal_capacity", nullable = false)
    private int normalCapacity;

    @Column(name = "emergency_capacity", nullable = false)
    private int emergencyCapacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SlotStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /* ============================
       JPA lifecycle hooks
       ============================ */

    @PrePersist
    void onCreate() {
        if (slotId == null) {
            slotId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

}

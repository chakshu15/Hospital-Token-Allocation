
package com.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "doctors")
@Getter
@Setter
public class DoctorEntity {

    @Id
    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "specialization", length = 100)
    private String specialization;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (doctorId == null) {
            doctorId = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
    }
}

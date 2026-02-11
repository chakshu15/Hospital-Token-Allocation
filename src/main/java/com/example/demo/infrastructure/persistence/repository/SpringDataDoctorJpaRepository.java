package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.DoctorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataDoctorJpaRepository extends JpaRepository<DoctorEntity, UUID> {
}

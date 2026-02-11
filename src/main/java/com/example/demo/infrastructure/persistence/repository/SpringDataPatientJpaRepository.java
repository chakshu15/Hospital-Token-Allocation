package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.PatientEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataPatientJpaRepository extends JpaRepository<PatientEntity, UUID> {
}

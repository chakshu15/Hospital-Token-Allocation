package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.AllocationEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AllocationEventJpaRepository extends JpaRepository<AllocationEventEntity, UUID> {
}

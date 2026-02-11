package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.WaitlistEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WaitlistJpaRepository extends JpaRepository<WaitlistEntity, UUID> {

    List<WaitlistEntity> findBySlotIdAndQueueOrderByPriorityAsc(
            UUID slotId,
            Enum queue
    );
}

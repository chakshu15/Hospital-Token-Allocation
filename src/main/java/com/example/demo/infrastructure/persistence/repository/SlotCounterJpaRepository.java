package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.SlotCounterEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SlotCounterJpaRepository extends JpaRepository<SlotCounterEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sc FROM SlotCounterEntity sc WHERE sc.slotId = :slotId")
    Optional<SlotCounterEntity> findBySlotIdForUpdate(@Param("slotId") UUID slotId);
}

package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.SlotEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface SpringDataSlotJpaRepository
        extends JpaRepository<SlotEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SlotEntity s WHERE s.slotId = :slotId")
    SlotEntity lockById(@Param("slotId") UUID slotId);
}

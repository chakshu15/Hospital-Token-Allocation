package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.application.port.SlotRepository;
import com.example.demo.domain.enums.SlotStatus;
import com.example.demo.domain.slot.SlotAggregate;
import com.example.demo.infrastructure.persistence.entity.SlotCounterEntity;
import com.example.demo.infrastructure.persistence.entity.SlotEntity;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

@Repository
@Transactional
public class JpaSlotRepository implements SlotRepository {

    private final SpringDataSlotJpaRepository slotJpaRepository;
    private final SpringDataSlotCounterJpaRepository counterJpaRepository;

    public JpaSlotRepository(
            SpringDataSlotJpaRepository slotJpaRepository,
            SpringDataSlotCounterJpaRepository counterJpaRepository
    ) {
        this.slotJpaRepository = slotJpaRepository;
        this.counterJpaRepository = counterJpaRepository;
    }

    @Override
    public SlotAggregate loadForUpdate(UUID slotId) {

        // 🔒 Pessimistic lock
        SlotEntity slot = slotJpaRepository.lockById(slotId);
        if (slot == null) {
            throw new IllegalStateException("Slot not found: " + slotId);
        }

        SlotCounterEntity counter = counterJpaRepository.findById(slotId)
                .orElseThrow(() ->
                        new IllegalStateException("Slot counters missing for slot: " + slotId)
                );

        return new SlotAggregate(
                slot.getSlotId(),
                slot.getNormalCapacity(),
                slot.getEmergencyCapacity(),
                slot.getDoctorId(),
                counter.getNormalUsed(),
                counter.getEmergencyUsed(),
                slot.getStatus(),
                slot.getAllocationCutoff().atZone(ZoneId.systemDefault()).toInstant()
        );
    }

    @Override
    public void save(SlotAggregate aggregate) {

        SlotCounterEntity counter = counterJpaRepository.findById(aggregate.getSlotId())
                .orElseThrow(() ->
                        new IllegalStateException("Slot counters missing for slot: " + aggregate.getSlotId())
                );

        counter.setNormalUsed(aggregate.getNormalUsed());
        counter.setEmergencyUsed(aggregate.getEmergencyUsed());

        counterJpaRepository.save(counter);
    }
}

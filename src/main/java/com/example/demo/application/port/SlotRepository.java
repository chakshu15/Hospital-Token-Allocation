package com.example.demo.application.port;

import com.example.demo.domain.slot.SlotAggregate;

import java.util.UUID;

public interface SlotRepository {

    /**
     * Loads slot + counters with a DB lock.
     * Must block concurrent allocators.
     */
    SlotAggregate loadForUpdate(UUID slotId);

    /**
     * Persists updated counters back to DB.
     */
    void save(SlotAggregate slot);
}

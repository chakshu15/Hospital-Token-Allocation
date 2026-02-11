package com.example.demo.application.service;

import com.example.demo.application.port.SlotRepository;
import com.example.demo.application.port.TokenRepository;
import com.example.demo.domain.enums.TokenState;
import com.example.demo.domain.slot.SlotAggregate;
import com.example.demo.domain.token.TokenAggregate;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CancelTokenService {

    private final TokenRepository tokenRepository;
    private final SlotRepository slotRepository;

    public CancelTokenService(
            TokenRepository tokenRepository,
            SlotRepository slotRepository
    ) {
        this.tokenRepository = tokenRepository;
        this.slotRepository = slotRepository;
    }

    @Transactional
    public void cancel(UUID tokenId) {

        TokenAggregate token =
                (TokenAggregate) tokenRepository.findById(tokenId)
                        .orElseThrow(() ->
                                new IllegalStateException("Token not found: " + tokenId)
                        );

        if (token.getState() != TokenState.CONFIRMED) {
            return; // idempotent
        }

        SlotAggregate slot =
                slotRepository.loadForUpdate(token.getSlotId());

        // 🔑 rollback capacity
        slot.rollback(token.usedEmergencyCapacity());

        token.cancel();

        slotRepository.save(slot);
        tokenRepository.save(token);
    }
}


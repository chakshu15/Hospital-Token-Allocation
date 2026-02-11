package com.example.demo.application.service;

import com.example.demo.application.port.SlotRepository;
import com.example.demo.application.port.TokenRepository;
import com.example.demo.application.port.TokenRequestRepository;
import com.example.demo.domain.request.TokenRequestAggregate;
import com.example.demo.domain.slot.AllocationDecision;
import com.example.demo.domain.slot.SlotAggregate;
import com.example.demo.domain.token.TokenAggregate;
import com.example.demo.domain.enums.TokenState;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class AllocateTokenService {

    private final SlotRepository slotRepository;
    private final TokenRepository tokenRepository;
    private final TokenRequestRepository tokenRequestRepository;

    public AllocateTokenService(
            SlotRepository slotRepository,
            TokenRepository tokenRepository,
            TokenRequestRepository tokenRequestRepository
    ) {
        this.slotRepository = slotRepository;
        this.tokenRepository = tokenRepository;
        this.tokenRequestRepository = tokenRequestRepository;
    }

    @Transactional
    public void allocate(UUID requestId) {

        // 1️⃣ Load request (idempotent)
        TokenRequestAggregate request =
                tokenRequestRepository.findById(requestId)
                        .orElseThrow(() ->
                                new IllegalStateException("Token request not found: " + requestId)
                        );

        if (request.getStatus() != TokenState.PENDING) {
            return; // idempotent
        }

        // 2️⃣ Lock slot
        SlotAggregate slot =
                slotRepository.loadForUpdate(request.getSlotId());

        // 3️⃣ Decide allocation
        AllocationDecision decision =
                slot.decide(request.getQueueType(), Instant.now());

        // 4️⃣ Apply decision
        if (decision.isRejected()) {
            request.markRejected();
            tokenRequestRepository.save(request);
            return;
        }

        if (decision.isWaitlisted()) {
            request.markWaitlisted();
            tokenRequestRepository.save(request);
            return;
        }

        // 5️⃣ Allocate token
        UUID tokenId = UUID.randomUUID();

        TokenAggregate token = TokenAggregate.createToken(
                tokenId,
                request.getRequestId(),
                request.getPatientId(),
                slot.getDoctorId(),
                slot.getSlotId(),
                request.getQueueType(),
                request.getPriority(),
                request.getSource(),
                TokenState.PENDING
        );

        token.confirm(decision.isEmergency());

        tokenRepository.save(token);

        // 6️⃣ Update request
        request.markConfirmed(tokenId);

        // 7️⃣ Persist slot counters
        slotRepository.save(slot);
        tokenRequestRepository.save(request);
    }
}

package com.example.demo.api;

import com.example.demo.application.port.TokenRequestRepository;
import com.example.demo.application.service.AllocateTokenService;
import com.example.demo.application.service.CancelTokenService;
import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.TokenState;
import com.example.demo.domain.request.TokenRequestAggregate;
import com.example.demo.infrastructure.persistence.entity.SlotEntity;
import com.example.demo.infrastructure.persistence.repository.SpringDataSlotJpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TokenController {

    private final AllocateTokenService allocateTokenService;
    private final CancelTokenService cancelTokenService;
    private final TokenRequestRepository tokenRequestRepository;
    private final SpringDataSlotJpaRepository slotRepository;

    public TokenController(
            AllocateTokenService allocateTokenService,
            CancelTokenService cancelTokenService,
            TokenRequestRepository tokenRequestRepository,
            SpringDataSlotJpaRepository slotRepository
    ) {
        this.allocateTokenService = allocateTokenService;
        this.cancelTokenService = cancelTokenService;
        this.tokenRequestRepository = tokenRequestRepository;
        this.slotRepository = slotRepository;
    }

    @PostMapping("/token-requests")
    public ResponseEntity<TokenRequestResponse> createTokenRequest(
            @RequestBody TokenRequestCreateRequest request
    ) {
        SlotEntity slot = slotRepository.findById(request.getSlotId()).orElse(null);
        if (slot == null) {
            return ResponseEntity.badRequest().build();
        }

        int priority = request.getPriority() == null ? 0 : request.getPriority();
        String source = request.getSource() == null ? "API" : request.getSource();
        String idempotencyKey = request.getIdempotencyKey();
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = UUID.randomUUID().toString();
        }
        boolean emergency = request.getQueueType() == QueueType.EMERGENCY;
        TokenRequestAggregate aggregate = TokenRequestAggregate.create(
                UUID.randomUUID(),
                request.getPatientId(),
                slot.getDoctorId(),
                request.getSlotId(),
                request.getQueueType(),
                priority,
                source,
                idempotencyKey,
                emergency
        );
        aggregate.setStatus(TokenState.PENDING);
        aggregate.setUpdatedAt(Instant.now());

        tokenRequestRepository.save(aggregate);

        return ResponseEntity.ok(toResponse(aggregate));
    }

    @GetMapping("/token-requests/{requestId}")
    public ResponseEntity<TokenRequestResponse> getTokenRequest(
            @PathVariable UUID requestId
    ) {
        return tokenRequestRepository.findById(requestId)
                .map(aggregate -> ResponseEntity.ok(toResponse(aggregate)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/token-requests/{requestId}/allocate")
    public ResponseEntity<Void> allocate(@PathVariable UUID requestId) {
        allocateTokenService.allocate(requestId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tokens/{tokenId}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable UUID tokenId) {
        cancelTokenService.cancel(tokenId);
        return ResponseEntity.noContent().build();
    }

    private static TokenRequestResponse toResponse(TokenRequestAggregate aggregate) {
        return new TokenRequestResponse(
                aggregate.getRequestId(),
                aggregate.getPatientId(),
                aggregate.getSlotId(),
                aggregate.getQueueType(),
                aggregate.getPriority(),
                aggregate.getSource(),
                aggregate.getStatus(),
                aggregate.getTokenId(),
                aggregate.getRejectionReason(),
                aggregate.getUpdatedAt()
        );
    }

    public static class TokenRequestCreateRequest {
        private UUID patientId;
        private UUID slotId;
        private QueueType queueType;
        private Integer priority;
        private String source;
        private String idempotencyKey;

        public UUID getPatientId() {
            return patientId;
        }

        public void setPatientId(UUID patientId) {
            this.patientId = patientId;
        }

        public UUID getSlotId() {
            return slotId;
        }

        public void setSlotId(UUID slotId) {
            this.slotId = slotId;
        }

        public QueueType getQueueType() {
            return queueType;
        }

        public void setQueueType(QueueType queueType) {
            this.queueType = queueType;
        }

        public Integer getPriority() {
            return priority;
        }

        public void setPriority(Integer priority) {
            this.priority = priority;
        }

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }

        public String getIdempotencyKey() {
            return idempotencyKey;
        }

        public void setIdempotencyKey(String idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
        }
    }

    public static class TokenRequestResponse {
        private final UUID requestId;
        private final UUID patientId;
        private final UUID slotId;
        private final QueueType queueType;
        private final int priority;
        private final String source;
        private final TokenState status;
        private final UUID issuedTokenId;
        private final String rejectionReason;
        private final Instant updatedAt;

        public TokenRequestResponse(
                UUID requestId,
                UUID patientId,
                UUID slotId,
                QueueType queueType,
                int priority,
                String source,
                TokenState status,
                UUID issuedTokenId,
                String rejectionReason,
                Instant updatedAt
        ) {
            this.requestId = requestId;
            this.patientId = patientId;
            this.slotId = slotId;
            this.queueType = queueType;
            this.priority = priority;
            this.source = source;
            this.status = status;
            this.issuedTokenId = issuedTokenId;
            this.rejectionReason = rejectionReason;
            this.updatedAt = updatedAt;
        }

        public UUID getRequestId() {
            return requestId;
        }

        public UUID getPatientId() {
            return patientId;
        }

        public UUID getSlotId() {
            return slotId;
        }

        public QueueType getQueueType() {
            return queueType;
        }

        public int getPriority() {
            return priority;
        }

        public String getSource() {
            return source;
        }

        public TokenState getStatus() {
            return status;
        }

        public UUID getIssuedTokenId() {
            return issuedTokenId;
        }

        public String getRejectionReason() {
            return rejectionReason;
        }

        public Instant getUpdatedAt() {
            return updatedAt;
        }
    }
}

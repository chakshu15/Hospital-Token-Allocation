package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.application.port.TokenRequestRepository;
import com.example.demo.domain.request.TokenRequestAggregate;
import com.example.demo.infrastructure.persistence.entity.TokenRequestEntity;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
public class JpaTokenRequestRepository implements TokenRequestRepository {

    private final SpringDataTokenRequestJpaRepository jpaRepository;

    public JpaTokenRequestRepository(SpringDataTokenRequestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<TokenRequestAggregate> findById(UUID requestId) {
        return jpaRepository.findById(requestId)
                .map(this::toAggregate);
    }

    @Override
    public void save(TokenRequestAggregate request) {
        TokenRequestEntity entity = toEntity(request);
        jpaRepository.save(entity);
    }

    // ---------------- MAPPERS ----------------

    private TokenRequestAggregate toAggregate(TokenRequestEntity e) {
        TokenRequestAggregate agg =
                TokenRequestAggregate.create(
                        e.getRequestId(),
                        e.getPatientId(),
                        e.getDoctorId(),
                        e.getSlotId(),
                        e.getQueueType(),
                        e.getPriority(),
                        e.getSource(),
                        e.getIdempotencyKey(),
                        e.isEmergency()
                );

        agg.setStatus(e.getStatus());
        agg.setTokenId(e.getIssuedTokenId());

        return agg;
    }

    private TokenRequestEntity toEntity(TokenRequestAggregate a) {
        TokenRequestEntity e = new TokenRequestEntity();
        e.setRequestId(a.getRequestId());
        e.setIdempotencyKey(a.getIdempotencyKey());
        e.setPatientId(a.getPatientId());
        e.setDoctorId(a.getDoctorId());
        e.setEmergency(a.isEmergency());
        e.setSlotId(a.getSlotId());
        e.setQueueType(a.getQueueType());
        e.setPriority(a.getPriority());
        e.setSource(a.getSource());
        e.setStatus(a.getStatus());
        e.setIssuedTokenId(a.getTokenId());
        return e;
    }
}

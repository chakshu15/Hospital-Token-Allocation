package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.application.port.TokenRepository;
import com.example.demo.domain.token.TokenAggregate;
import com.example.demo.infrastructure.persistence.entity.TokenEntity;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
public class JpaTokenRepository implements TokenRepository {

    private final SpringDataTokenJpaRepository jpaRepository;

    public JpaTokenRepository(SpringDataTokenJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    /* =======================
       Save Aggregate
       ======================= */

//    @Override
    @Override
    public void save(TokenAggregate token) {

        TokenEntity entity = new TokenEntity();

        entity.setTokenId(token.getTokenId());
        entity.setRequestId(token.getRequestId());
        entity.setPatientId(token.getPatientId().toString());
        entity.setDoctorId(token.getDoctorId());
        entity.setSlotId(token.getSlotId());
        entity.setQueueType(token.getQueueType());
        entity.setPriority(token.getPriority());
        entity.setSource(token.getSource());
        entity.setState(token.getState());
//        entity.setAllocatedAt(token.getAllocatedAt());



    // allocated_at only when confirmed
        if (token.getState().name().equals("CONFIRMED")) {
            if (entity.getAllocatedAt() == null) {
                entity.setAllocatedAt(LocalDateTime.now());
            }
        } else {
            entity.setAllocatedAt(null);
        }

        jpaRepository.save(entity);
    }

    /* =======================
       Load Aggregate
       ======================= */

    @Override
    public Optional<TokenAggregate> findById(UUID tokenId) {

        return jpaRepository.findById(tokenId)
                .map(entity -> {
                    TokenAggregate token =
                            new TokenAggregate(
                                    entity.getTokenId(),
                                    entity.getRequestId(),
                                    UUID.fromString(entity.getPatientId()),
                                    entity.getDoctorId(),
                                    entity.getSlotId(),
                                    entity.getQueueType(),
                                    entity.getPriority(),
                                    entity.getSource()
                            );

                    // replay state
                    if (entity.getState().name().equals("CONFIRMED")) {
                        token.confirm(false); // emergency flag corrected elsewhere
                    }

                    if (entity.getState().name().equals("CANCELLED")) {
                        token.cancel();
                    }

                    return token;
                });
    }
}

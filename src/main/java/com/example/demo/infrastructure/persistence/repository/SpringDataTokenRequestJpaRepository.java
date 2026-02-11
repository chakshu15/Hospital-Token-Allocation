package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.TokenRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataTokenRequestJpaRepository
        extends JpaRepository<TokenRequestEntity, UUID> {
}

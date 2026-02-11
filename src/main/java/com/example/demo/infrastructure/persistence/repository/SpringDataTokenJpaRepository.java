package com.example.demo.infrastructure.persistence.repository;

import com.example.demo.infrastructure.persistence.entity.TokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataTokenJpaRepository
        extends JpaRepository<TokenEntity, UUID> {
}

package com.example.demo.application.port;

import com.example.demo.domain.enums.QueueType;
import com.example.demo.domain.enums.TokenState;
import com.example.demo.domain.token.TokenAggregate;

import java.util.Optional;
import java.util.UUID;

public interface TokenRepository {

    void save(TokenAggregate token);

    Optional<TokenAggregate> findById(UUID tokenId);


}


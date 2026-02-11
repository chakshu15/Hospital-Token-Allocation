package com.example.demo.application.port;


import com.example.demo.domain.request.TokenRequestAggregate;

import java.util.Optional;
import java.util.UUID;

public interface TokenRequestRepository {

    Optional<TokenRequestAggregate> findById(UUID requestId);

    void save(TokenRequestAggregate request);
}


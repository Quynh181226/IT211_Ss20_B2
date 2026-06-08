package com.example.demo.repository;

import com.example.demo.model.TokenSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TokenSessionRepository extends JpaRepository<TokenSession, Long> {
    Optional<TokenSession> findByRefreshTokenValue(String tokenValue);

    @Query("SELECT ts FROM TokenSession ts WHERE ts.account.id = :accountId AND ts.isRevoked = false")
    List<TokenSession> findAllActiveSessionsByAccountId(Long accountId);
}
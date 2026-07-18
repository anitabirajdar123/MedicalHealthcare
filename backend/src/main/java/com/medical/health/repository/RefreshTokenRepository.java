package com.medical.health.repository;

import com.medical.health.entity.RefreshToken;
import com.medical.health.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByToken(String token);

    void deleteAllByUser(User user);
}

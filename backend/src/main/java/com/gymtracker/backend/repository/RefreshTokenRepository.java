package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken,Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    @Modifying
    @Query("update RefreshToken t set t.revoked = true where t.user.id = :userId and t.revoked =false")
    int revokeAllByUserId(@Param("userId") Long userId);
    //un metodo modifying può restituire int o integer
    //Spring ci mette il numero di righe modificate dall'update
}

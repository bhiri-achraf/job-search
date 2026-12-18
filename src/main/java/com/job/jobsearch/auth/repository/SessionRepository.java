package com.job.jobsearch.auth.repository;

import com.job.jobsearch.auth.entity.RefreshTokenEntity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<RefreshTokenEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from RefreshTokenEntity  s where s.tokenHash  = :hash")
    Optional<RefreshTokenEntity> findAndLockByHash(String hash);
    List<RefreshTokenEntity> findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByIdDesc(Long userId, Instant now);
    Optional<RefreshTokenEntity> findByIdAndUserId(Long id, Long userId);
}

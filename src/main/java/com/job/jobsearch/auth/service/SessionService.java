package com.job.jobsearch.auth.service;

import com.job.jobsearch.auth.dto.SessionResponse;
import com.job.jobsearch.auth.entity.RefreshTokenEntity;
import com.job.jobsearch.auth.repository.SessionRepository;


import com.job.jobsearch.common.exception.NotFoundException;
import com.job.jobsearch.common.exception.UnauthorizedException;
import com.job.jobsearch.user.entity.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SessionService {    // what renew() gives back: the user, and their new refresh token
    public record Renewed(UserEntity user, String refreshToken) {
    }

    private final SessionRepository sessionRepository;
    private final Duration lifetime;
    private final SecureRandom random = new SecureRandom();

    public SessionService(SessionRepository sessionRepository,
                          @Value("${app.refresh-token-days}") long days) {
        this.sessionRepository = sessionRepository;
        this.lifetime = Duration.ofDays(days);
    }

    // login
    @Transactional
    public String open(UserEntity user, String userAgent, String ip) {
        String token = newToken();
        RefreshTokenEntity session = new RefreshTokenEntity();
        session.setUser(user);
        session.setTokenHash(hash(token));

        session.setExpiresAt(Instant.now().plus(lifetime));
        sessionRepository.save(session);
        return token;
    }

    // refresh: the old token stops working, a new one replaces it
    @Transactional
    public Renewed renew(String token) {
        RefreshTokenEntity session = sessionRepository.findAndLockByHash(hash(token))
                .filter(s -> s.getRevokedAt() == null)
                .filter(s -> s.getExpiresAt().isAfter(Instant.now()))
                .filter(s -> s.getUser().isActive())
                .orElseThrow(() -> new UnauthorizedException("Please log in again"));
        String newToken = newToken();
        session.setTokenHash(hash(newToken));
        session.setExpiresAt(Instant.now().plus(lifetime));
        return new Renewed(session.getUser(), newToken);
    }

    // logout
    @Transactional
    public void close(String token) {
        sessionRepository.findAndLockByHash(hash(token)).ifPresent(this::revoke);
    }

    // "my devices"
    public List<SessionResponse> findActive(Long userId) {
        return sessionRepository
                .findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByIdDesc(userId, Instant.now())
                .stream().map(SessionResponse::from).toList();
    }

    @Transactional
    public void closeOne(Long userId, Long id) {
        revoke(sessionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Session not found: " + id)));
    }

    private void revoke(RefreshTokenEntity session) {
        if (session.getRevokedAt() == null) {
            session.setRevokedAt(Instant.now());
        }
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String shorten(String userAgent) {
        return userAgent == null || userAgent.length() <= 500 ? userAgent : userAgent.substring(0, 500);
    }


}

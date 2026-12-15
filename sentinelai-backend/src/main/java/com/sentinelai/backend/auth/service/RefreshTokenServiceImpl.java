package com.sentinelai.backend.auth.service;

import com.sentinelai.backend.auth.model.RefreshToken;
import com.sentinelai.backend.auth.repository.RefreshTokenRepository;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.common.util.TokenHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.security.jwt.refresh-token-expiration-ms}")
    private long refreshTokenExpirationMs;

    @Override
    public String issue(String userId) {
        String rawToken = TokenHasher.generateToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash(TokenHasher.hash(rawToken))
                .userId(userId)
                .expiresAt(Instant.now().plusMillis(refreshTokenExpirationMs))
                .revoked(false)
                .createdAt(Instant.now())
                .build();

        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Override
    public RefreshToken validate(String rawToken) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(TokenHasher.hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (!refreshToken.isUsable(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired or been revoked");
        }
        return refreshToken;
    }

    @Override
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(TokenHasher.hash(rawToken)).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Override
    public void revokeAllForUser(String userId) {
        refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId).forEach(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Override
    public Instant expiryFor(RefreshToken refreshToken) {
        return refreshToken.getExpiresAt();
    }
}

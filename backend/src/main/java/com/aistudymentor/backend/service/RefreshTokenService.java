
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.auth.AuthTokens;
import com.aistudymentor.backend.entity.RefreshToken;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.RefreshTokenRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;
    private static final int EXPIRATION_DAYS = 7;

    private final SecureRandom secureRandom = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    // 1. Создавање нов refresh token
    @Transactional
    public String createRefreshToken(User user) {

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setExpiresAt(
                OffsetDateTime.now(ZoneOffset.UTC)
                        .plusDays(EXPIRATION_DAYS)
        );

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    // 2. Refresh Token Rotation
    @Transactional
    public AuthTokens rotateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Missing refresh token"
            );
        }

        String tokenHash = hashToken(rawToken);

        RefreshToken storedToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid refresh token"
                ));

        if (storedToken.getRevokedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token already revoked"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        if (!storedToken.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token expired"
            );
        }

        User user = storedToken.getUser();

        // Поништување на стариот токен
        storedToken.setRevokedAt(now);
        refreshTokenRepository.save(storedToken);

        // Создавање нов refresh token
        String newRefreshToken = createRefreshToken(user);

        // Создавање нов JWT
        String newAccessToken =
                jwtService.generateAccessToken(user.getId());

        return new AuthTokens(
                newAccessToken,
                newRefreshToken
        );
    }

    // 3. Поништување на refresh token при logout
    @Transactional
    public void revokeRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .ifPresent(token -> {
                    if (token.getRevokedAt() == null) {
                        token.setRevokedAt(
                                OffsetDateTime.now(ZoneOffset.UTC)
                        );
                        refreshTokenRepository.save(token);
                    }
                });
    }

    // 4. SHA-256 хеширање
    public String hashToken(String rawToken) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    e
            );
        }
    }
}

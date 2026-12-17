package com.aistudymentor.backend.dto.auth;

public record AuthTokens(
        String accessToken,
        String refreshToken
) {
}
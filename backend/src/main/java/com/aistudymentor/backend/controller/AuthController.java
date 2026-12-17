
package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.auth.AuthTokens;
import com.aistudymentor.backend.dto.auth.LoginRequest;
import com.aistudymentor.backend.dto.auth.RegisterRequest;
import com.aistudymentor.backend.dto.auth.UserResponse;
import com.aistudymentor.backend.service.AuthService;
import com.aistudymentor.backend.service.RefreshTokenService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.cookies.secure:false}")
    private boolean secureCookies;

    @Value("${app.jwt.access-token-minutes}")
    private long accessMinutes;

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService
    ) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
    }

    // 1. Регистрација
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        UserResponse user = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(user);
    }

    // 2. Најава
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthTokens tokens = authService.login(request);

        return responseWithCookies(tokens, "Login successful");
    }

    // 3. Обновување на токените
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(
            HttpServletRequest request
    ) {
        String refreshToken = extractCookie(
                request,
                "refresh_token"
        );

        AuthTokens tokens =
                refreshTokenService.rotateRefreshToken(refreshToken);

        return responseWithCookies(
                tokens,
                "Token refreshed successfully"
        );
    }

    // 4. Одјава
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request
    ) {
        String refreshToken = extractCookie(
                request,
                "refresh_token"
        );

        refreshTokenService.revokeRefreshToken(refreshToken);

        ResponseCookie clearAccessCookie = ResponseCookie
                .from("access_token", "")
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/api")
                .maxAge(Duration.ZERO)
                .build();

        ResponseCookie clearRefreshCookie = ResponseCookie
                .from("refresh_token", "")
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        clearAccessCookie.toString(),
                        clearRefreshCookie.toString()
                )
                .body(Map.of("message", "Logout successful"));
    }

    // 5. Поставување на HttpOnly cookies
    private ResponseEntity<Map<String, String>> responseWithCookies(
            AuthTokens tokens,
            String message
    ) {
        ResponseCookie accessCookie = ResponseCookie
                .from("access_token", tokens.accessToken())
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/api")
                .maxAge(Duration.ofMinutes(accessMinutes))
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from("refresh_token", tokens.refreshToken())
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(Duration.ofDays(7))
                .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        accessCookie.toString(),
                        refreshCookie.toString()
                )
                .body(Map.of("message", message));
    }

    // 6. Читање cookie
    private String extractCookie(
            HttpServletRequest request,
            String cookieName
    ) {
        if (request.getCookies() == null) {
            return null;
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(cookie -> cookie.getValue())
                .findFirst()
                .orElse(null);
    }
}

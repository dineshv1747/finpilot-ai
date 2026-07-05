package com.finpilot.controller;

import com.finpilot.dto.LoginRequest;
import com.finpilot.dto.RegisterRequest;
import com.finpilot.dto.UserResponse;
import com.finpilot.exception.InvalidRefreshTokenException;
import com.finpilot.security.AuthCookieFactory;
import com.finpilot.service.AuthService;
import com.finpilot.service.AuthService.TokenPair;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieFactory cookieFactory;

    public AuthController(AuthService authService, AuthCookieFactory cookieFactory) {
        this.authService = authService;
        this.cookieFactory = cookieFactory;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        TokenPair tokens = authService.register(request);
        return withAuthCookies(ResponseEntity.status(HttpStatus.CREATED), tokens).body(tokens.user());
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenPair tokens = authService.login(request);
        return withAuthCookies(ResponseEntity.ok(), tokens).body(tokens.user());
    }

    @PostMapping("/refresh")
    public ResponseEntity<UserResponse> refresh(
            @CookieValue(name = AuthCookieFactory.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new InvalidRefreshTokenException();
        }
        TokenPair tokens = authService.refresh(refreshToken);
        return withAuthCookies(ResponseEntity.ok(), tokens).body(tokens.user());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookieFactory.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        if (refreshToken != null) {
            authService.logout(refreshToken);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clearAccessTokenCookie().toString())
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clearRefreshTokenCookie().toString())
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clearCsrfCookie().toString())
                .build();
    }

    private ResponseEntity.BodyBuilder withAuthCookies(ResponseEntity.BodyBuilder builder, TokenPair tokens) {
        return builder
                .header(HttpHeaders.SET_COOKIE, cookieFactory.accessTokenCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookieFactory.refreshTokenCookie(tokens.refreshToken()).toString());
    }
}

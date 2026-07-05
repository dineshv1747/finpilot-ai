package com.finpilot.security;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieFactory {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";
    private static final String AUTH_PATH = "/api/v1/auth";

    private final CookieProperties cookieProperties;
    private final JwtProperties jwtProperties;

    public AuthCookieFactory(CookieProperties cookieProperties, JwtProperties jwtProperties) {
        this.cookieProperties = cookieProperties;
        this.jwtProperties = jwtProperties;
    }

    public ResponseCookie accessTokenCookie(String token) {
        return build(ACCESS_TOKEN_COOKIE, token, "/", Duration.ofMillis(jwtProperties.accessTokenExpirationMs()));
    }

    public ResponseCookie refreshTokenCookie(String token) {
        return build(REFRESH_TOKEN_COOKIE, token, AUTH_PATH, Duration.ofMillis(jwtProperties.refreshTokenExpirationMs()));
    }

    public ResponseCookie clearAccessTokenCookie() {
        return build(ACCESS_TOKEN_COOKIE, "", "/", Duration.ZERO);
    }

    public ResponseCookie clearRefreshTokenCookie() {
        return build(REFRESH_TOKEN_COOKIE, "", AUTH_PATH, Duration.ZERO);
    }

    public ResponseCookie clearCsrfCookie() {
        return ResponseCookie.from(CsrfProtectionFilter.COOKIE_NAME, "")
                .httpOnly(false)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
    }

    private ResponseCookie build(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}

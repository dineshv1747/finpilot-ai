package com.finpilot.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseCookie;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Double-submit-cookie CSRF protection: a non-httpOnly XSRF-TOKEN cookie must
 * be echoed back as an X-XSRF-TOKEN header on state-changing requests.
 *
 * This is deliberately a stable per-client token, not rotated per request.
 * Spring Security's built-in CookieCsrfTokenRepository rotates/clears the
 * token on every request once combined with a stateless per-request JWT
 * filter (each request re-establishes Authentication from scratch, which
 * Spring's session-fixation defenses treat as "a new login", invalidating
 * the token) - leaving the client with no usable token immediately after
 * using one. This explicit filter avoids that surprise.
 */
public class CsrfProtectionFilter extends OncePerRequestFilter {

    public static final String COOKIE_NAME = "XSRF-TOKEN";
    public static final String HEADER_NAME = "X-XSRF-TOKEN";

    private static final Set<String> SAFE_METHODS = Set.of(
            HttpMethod.GET.name(), HttpMethod.HEAD.name(), HttpMethod.OPTIONS.name(), HttpMethod.TRACE.name());
    private static final Set<String> IGNORED_PATHS = Set.of(
            "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh");

    private final CookieProperties cookieProperties;

    public CsrfProtectionFilter(CookieProperties cookieProperties) {
        this.cookieProperties = cookieProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String cookieToken = readCookie(request);

        if (cookieToken == null) {
            cookieToken = UUID.randomUUID().toString();
            response.addHeader(HttpHeaders.SET_COOKIE, buildCookie(cookieToken).toString());
        }

        if (!SAFE_METHODS.contains(request.getMethod()) && !IGNORED_PATHS.contains(request.getRequestURI())) {
            String headerToken = request.getHeader(HEADER_NAME);
            if (headerToken == null || !headerToken.equals(cookieToken)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Missing or invalid CSRF token");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie buildCookie(String value) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(false)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path("/")
                .build();
    }
}

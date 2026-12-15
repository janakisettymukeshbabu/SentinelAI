package com.sentinelai.backend.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.common.response.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

/**
 * Filter that applies rate limiting to sensitive authentication and expensive investigation endpoints.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final int AUTH_MAX_REQUESTS_PER_MINUTE = 15;
    private static final int IOC_MAX_REQUESTS_PER_MINUTE = 25;

    private final RateLimitingService rateLimitingService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();
        String method = request.getMethod();
        String clientIp = resolveClientIp(request);

        boolean isAuthEndpoint = uri.equals("/api/v1/auth/login")
                || uri.equals("/api/v1/auth/employee/login")
                || uri.equals("/api/v1/auth/solver/login")
                || uri.equals("/api/v1/auth/firebase")
                || uri.equals("/api/v1/auth/forgot-password")
                || uri.equals("/api/v1/auth/reset-password");

        boolean isIocEndpoint = uri.startsWith("/api/v1/ioc/investigations") && "POST".equalsIgnoreCase(method);

        if (isAuthEndpoint) {
            String key = "auth:" + clientIp + ":" + uri;
            if (!rateLimitingService.tryAcquire(key, AUTH_MAX_REQUESTS_PER_MINUTE)) {
                writeRateLimitExceeded(response);
                return;
            }
        } else if (isIocEndpoint) {
            String key = "ioc:" + clientIp;
            if (!rateLimitingService.tryAcquire(key, IOC_MAX_REQUESTS_PER_MINUTE)) {
                writeRateLimitExceeded(response);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private void writeRateLimitExceeded(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", "60");

        ApiResponse<Void> apiResponse = new ApiResponse<>(null, "Rate limit exceeded. Please try again later.", false, null);

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }
}

package com.securevault.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS = 100;
    private static final long WINDOW_MILLIS = 60_000;

    private final ConcurrentHashMap<String, RequestWindow> requestCounts =
            new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId = authentication.getName();
        long currentTime = Instant.now().toEpochMilli();

        RequestWindow window = requestCounts.compute(userId, (key, existing) -> {

            if (existing == null ||
                    currentTime - existing.windowStart >= WINDOW_MILLIS) {

                return new RequestWindow(currentTime, 1);
            }

            existing.count++;
            return existing;
        });

        response.setHeader("X-RateLimit-Limit", String.valueOf(MAX_REQUESTS));
        response.setHeader(
                "X-RateLimit-Remaining",
                String.valueOf(Math.max(0, MAX_REQUESTS - window.count))
        );

        if (window.count > MAX_REQUESTS) {

            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\","
                            + "\"message\":\"Rate limit exceeded. Maximum 100 requests per minute.\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }

    private static class RequestWindow {

        private final long windowStart;
        private int count;

        private RequestWindow(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
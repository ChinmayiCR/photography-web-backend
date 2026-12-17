package com.photographyweb.web.User;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EndpointRateLimitInterceptor implements HandlerInterceptor {

    private record BucketConfig(double capacity, double refillRatePerSecond) {}

    // Configure each endpoint independently: (capacity, refillRatePerSecond)
    private final Map<String, BucketConfig> endpointConfigs = Map.of(
        "/user/images/imageId", new BucketConfig(10000, 10000),   // burst 10, +1 token/sec
        "/user/images", new BucketConfig(10000, 10000)    // burst 30, +5 tokens/sec
    );

    // Key: "<path>:<clientIp>" -> TokenBucket
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String path = request.getRequestURI();
        BucketConfig config = endpointConfigs.get(path);

        if (config == null) {
            return true; // not one of the two rate-limited endpoints
        }

        String clientKey = path + ":" + resolveClientIp(request);
        TokenBucket bucket = buckets.computeIfAbsent(
            clientKey,
            k -> new TokenBucket(config.capacity(), config.refillRatePerSecond())
        );

        if (bucket.allowRequest()) {
            return true;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"Too many requests. Please try again later.\"}");
        return false;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
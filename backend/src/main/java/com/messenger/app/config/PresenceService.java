package com.messenger.app.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Profile("!test")
@RequiredArgsConstructor
public class PresenceService {

    private static final String ONLINE_PREFIX = "online:";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    public void markOnline(String userId) {
        try {
            redisTemplate.opsForValue().set(ONLINE_PREFIX + userId, "1", TTL);
        } catch (Exception ignored) {
            // Redis is optional for MVP
        }
    }

    public boolean isOnline(String userId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(ONLINE_PREFIX + userId));
        } catch (Exception e) {
            return false;
        }
    }
}

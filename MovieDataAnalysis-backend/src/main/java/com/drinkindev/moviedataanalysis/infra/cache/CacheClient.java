package com.drinkindev.moviedataanalysis.infra.cache;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CacheClient {

    private final RedisTemplate<String, Object> redisTemplate;

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        try {
            return (T) redisTemplate.opsForValue().get(key);
        } catch (RuntimeException exception) {
            log.warn("Redis cache read failed, key={}", key, exception);
            deleteQuietly(key);
            return null;
        }
    }

    public void put(String key, Object value, Duration ttl) {
        try {
            if (ttl == null) {
                redisTemplate.opsForValue().set(key, value);
                return;
            }
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (RuntimeException exception) {
            log.warn("Redis cache write failed, key={}", key, exception);
        }
    }

    public boolean putIfAbsent(String key, Object value, Duration ttl) {
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, value, ttl);
        return Boolean.TRUE.equals(success);
    }

    public Long increment(String key, Duration ttl) {
        Long value = redisTemplate.opsForValue().increment(key);
        if (ttl != null) {
            redisTemplate.expire(key, ttl);
        }
        return value;
    }

    public void delete(String key) {
        redisTemplate.delete(key);
    }

    private void deleteQuietly(String key) {
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException exception) {
            log.warn("Redis cache cleanup failed, key={}", key, exception);
        }
    }

    public void deleteAll(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        redisTemplate.delete(keys);
    }

    public Collection<String> keys(String pattern) {
        Collection<String> keys = redisTemplate.keys(pattern);
        return keys == null ? Collections.emptyList() : keys;
    }
}

package com.drinkindev.moviedataanalysis.infra.cache;

import java.time.Duration;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DistributedLockService {

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            end
            return 0
            """,
            Long.class
    );

    private final RedisTemplate<String, Object> redisTemplate;

    public boolean tryLock(String key, String lockValue, Duration ttl) {
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, lockValue, ttl);
        return Boolean.TRUE.equals(success);
    }

    public boolean unlock(String key, String lockValue) {
        Long result = redisTemplate.execute(UNLOCK_SCRIPT, Collections.singletonList(key), lockValue);
        return result != null && result > 0;
    }
}

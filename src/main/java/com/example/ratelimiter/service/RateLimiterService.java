package com.example.ratelimiter.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class RateLimiterService {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> script;

    // token-bucket Lua script: ARGV = [capacity, refill_per_second, now_seconds, requested]
    private static final String LUA_SCRIPT =
            "local key = KEYS[1]\n" +
            "local capacity = tonumber(ARGV[1])\n" +
            "local refill = tonumber(ARGV[2])\n" +
            "local now = tonumber(ARGV[3])\n" +
            "local requested = tonumber(ARGV[4])\n" +
            "local tokens_key = key .. ':tokens'\n" +
            "local ts_key = key .. ':ts'\n" +
            "local tokens = tonumber(redis.call('get', tokens_key))\n" +
            "if tokens == nil then tokens = capacity end\n" +
            "local last_ts = tonumber(redis.call('get', ts_key))\n" +
            "if last_ts == nil then last_ts = now end\n" +
            "local delta = math.max(0, now - last_ts)\n" +
            "local refill_tokens = delta * refill\n" +
            "tokens = math.min(capacity, tokens + refill_tokens)\n" +
            "if tokens < requested then\n" +
            "  redis.call('set', tokens_key, tostring(tokens))\n" +
            "  redis.call('set', ts_key, tostring(now))\n" +
            "  redis.call('expire', tokens_key, 3600)\n" +
            "  redis.call('expire', ts_key, 3600)\n" +
            "  return 0\n" +
            "else\n" +
            "  tokens = tokens - requested\n" +
            "  redis.call('set', tokens_key, tostring(tokens))\n" +
            "  redis.call('set', ts_key, tostring(now))\n" +
            "  redis.call('expire', tokens_key, 3600)\n" +
            "  redis.call('expire', ts_key, 3600)\n" +
            "  return 1\n" +
            "end";

    public RateLimiterService(StringRedisTemplate redis) {
        this.redis = redis;
        this.script = new DefaultRedisScript<>();
        this.script.setScriptText(LUA_SCRIPT);
        this.script.setResultType(Long.class);
    }

    public boolean tryConsume(String apiKey, long capacity, double refillPerSecond) {
        String key = "ratelimit:" + apiKey;
        List<String> keys = Collections.singletonList(key);
        long nowSec = System.currentTimeMillis() / 1000L;
        Long result = redis.execute(script, keys,
                String.valueOf(capacity),
                String.valueOf(refillPerSecond),
                String.valueOf(nowSec),
                "1");
        return result != null && result == 1L;
    }
}

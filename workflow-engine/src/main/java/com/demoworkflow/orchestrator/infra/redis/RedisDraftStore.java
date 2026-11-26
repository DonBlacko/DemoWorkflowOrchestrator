package com.demoworkflow.orchestrator.infra.redis;

import com.demoworkflow.orchestrator.application.DraftStore;
import com.demoworkflow.orchestrator.domain.Draft;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Repository
public class RedisDraftStore implements DraftStore {

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public RedisDraftStore(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    /**
     * Draft key. The key TTL is the retention: after 12 hours without a write, Redis deletes it.
     */
    static String key(String productId, String customerId) {
        return "sale:" + productId + ":" + customerId;
    }

    @Override
    public Optional<Draft> find(String productId, String customerId) {
        var key = key(productId, customerId);
        var json = redis.opsForValue().get(key);
        if (json == null) {
            return Optional.empty();
        }
        var ttlSeconds = redis.getExpire(key, TimeUnit.SECONDS);
        var expiresAt = ttlSeconds != null && ttlSeconds > 0
                ? Instant.now().plusSeconds(ttlSeconds)
                : null;
        return Optional.of(read(json).toDraft(expiresAt));
    }

    @Override
    public void save(Draft draft, Duration ttl) {
        redis.opsForValue().set(key(draft.productId(), draft.customerId()), write(draft), ttl);
    }

    @Override
    public void delete(String productId, String customerId) {
        redis.delete(key(productId, customerId));
    }

    private StoredDraft read(String json) {
        try {
            return mapper.readValue(json, StoredDraft.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("The draft stored in Redis cannot be read", exception);
        }
    }

    private String write(Draft draft) {
        try {
            return mapper.writeValueAsString(StoredDraft.from(draft));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("The draft could not be serialized", exception);
        }
    }
}

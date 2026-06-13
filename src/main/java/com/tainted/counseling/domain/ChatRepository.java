package com.tainted.counseling.domain;

import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import java.time.Duration;

/**
 * ChatSession을 Redis에 리액티브로 저장/조회.
 * 키: "counseling:session:{sessionId}", TTL: 24시간.
 */
@Repository
public class ChatRepository {

    private static final String KEY_PREFIX = "counseling:session:";
    private static final Duration TTL = Duration.ofHours(24);

    private final ReactiveRedisTemplate<String, ChatSession> template;

    public ChatRepository(ReactiveRedisTemplate<String, ChatSession> template) {
        this.template = template;
    }

    public Mono<ChatSession> save(ChatSession session) {
        String key = KEY_PREFIX + session.getId();
        return template.opsForValue()
                .set(key, session, TTL)
                .thenReturn(session);
    }

    public Mono<ChatSession> findById(String sessionId) {
        return template.opsForValue().get(KEY_PREFIX + sessionId);
    }
}

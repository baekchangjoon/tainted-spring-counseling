package com.tainted.counseling.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import com.tainted.counseling.domain.ChatSession;

@Configuration
public class RedisConfig {

    @Bean
    public ReactiveRedisTemplate<String, ChatSession> chatSessionRedisTemplate(
            ReactiveRedisConnectionFactory factory) {
        Jackson2JsonRedisSerializer<ChatSession> valueSerializer =
                new Jackson2JsonRedisSerializer<>(ChatSession.class);
        RedisSerializationContext<String, ChatSession> context =
                RedisSerializationContext.<String, ChatSession>newSerializationContext(
                        new StringRedisSerializer())
                        .value(valueSerializer)
                        .build();
        return new ReactiveRedisTemplate<>(factory, context);
    }
}

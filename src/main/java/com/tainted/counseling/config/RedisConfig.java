package com.tainted.counseling.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
        ObjectMapper redisObjectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        Jackson2JsonRedisSerializer<ChatSession> valueSerializer =
                new Jackson2JsonRedisSerializer<>(redisObjectMapper, ChatSession.class);
        RedisSerializationContext<String, ChatSession> context =
                RedisSerializationContext.<String, ChatSession>newSerializationContext(
                        new StringRedisSerializer())
                        .value(valueSerializer)
                        .build();
        return new ReactiveRedisTemplate<>(factory, context);
    }
}

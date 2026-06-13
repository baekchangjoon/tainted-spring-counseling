package com.tainted.counseling.domain;

import java.time.Instant;

/**
 * 단일 채팅 메시지. role: "user" 또는 "model".
 */
public record ChatMessage(String role, String content, Instant createdAt) {

    public static ChatMessage user(String content, Instant createdAt) {
        return new ChatMessage("user", content, createdAt);
    }

    public static ChatMessage model(String content, Instant createdAt) {
        return new ChatMessage("model", content, createdAt);
    }
}

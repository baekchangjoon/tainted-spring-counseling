package com.tainted.counseling.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 1:1 상담 세션. Redis(논리 DB 2)에 JSON 직렬화 저장.
 */
public class ChatSession {

    private String id;
    private String userId;
    private String personaKey;
    private Instant createdAt;
    private List<ChatMessage> messages;

    /** Jackson 역직렬화용 기본 생성자 */
    public ChatSession() {
        this.messages = new ArrayList<>();
    }

    public ChatSession(String id, String userId, String personaKey, Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.personaKey = personaKey;
        this.createdAt = createdAt;
        this.messages = new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getPersonaKey() { return personaKey; }
    public void setPersonaKey(String personaKey) { this.personaKey = personaKey; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public List<ChatMessage> getMessages() { return messages; }
    public void setMessages(List<ChatMessage> messages) { this.messages = messages; }

    public void addMessage(ChatMessage message) {
        this.messages.add(message);
    }
}

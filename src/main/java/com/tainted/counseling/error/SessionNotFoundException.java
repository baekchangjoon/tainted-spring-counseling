package com.tainted.counseling.error;

public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(String sessionId) {
        super("상담 세션을 찾을 수 없습니다: " + sessionId);
    }
}

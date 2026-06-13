package com.tainted.counseling.client;

/**
 * community-service 클라이언트 추상화.
 * POST {community}/internal/posts/{postId}/comments 를 호출해 AI 댓글 등록.
 * 통합 테스트에서 캡처 stub으로 교체 가능.
 */
public interface CommunityClient {
    /**
     * 지정한 게시글에 AI 댓글을 등록한다.
     *
     * @param postId  대상 게시글 ID
     * @param role    페르소나 키 (empathic | analytical | sincere | hopeful)
     * @param content 댓글 본문
     */
    void addAiComment(String postId, String role, String content);
}

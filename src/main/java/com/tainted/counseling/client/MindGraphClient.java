package com.tainted.counseling.client;

/**
 * mindgraph-service 클라이언트 추상화.
 * GET {mindgraph}/internal/graphs/user/{userId} 를 호출해 그래프 컨텍스트 문자열 반환.
 * 통합 테스트에서 stub 빈으로 교체 가능.
 */
public interface MindGraphClient {
    /**
     * 사용자의 최신 마음 그래프 컨텍스트를 텍스트로 반환.
     * 조회 실패 또는 데이터 없음이면 빈 문자열을 반환한다(상담은 계속 진행).
     */
    String graphContextFor(String userId);
}

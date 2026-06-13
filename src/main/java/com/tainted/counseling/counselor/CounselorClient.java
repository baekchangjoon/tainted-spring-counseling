package com.tainted.counseling.counselor;

/**
 * AI 상담사 클라이언트 추상화.
 * 실제 LLM 또는 결정론적 mock으로 교체 가능.
 */
public interface CounselorClient {
    /**
     * 페르소나 키, 마음 그래프 컨텍스트, 사용자 메시지를 받아 상담사 응답 반환.
     * 같은 입력 → 항상 같은 출력(결정론 필수).
     *
     * @param personaKey   "empathic" | "analytical" | "sincere" | "hopeful"
     * @param graphContext mindgraph에서 조회한 텍스트 컨텍스트 (없으면 빈 문자열)
     * @param userMessage  사용자가 보낸 메시지
     * @return 상담사 응답 문자열 (페르소나 접두어 포함)
     */
    String reply(String personaKey, String graphContext, String userMessage);
}

package com.tainted.counseling.counselor;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

/**
 * 결정론적 상담사 mock 구현체.
 * 페르소나별 접두어 + 안정적 해시(hashCode)로 캔드 응답 풀에서 본문 선택.
 * 외부 네트워크 호출 없음.
 */
@Component
public class DeterministicCounselorClient implements CounselorClient {

    private static final Map<String, String> PERSONA_PREFIX = Map.of(
            "empathic",   "[수현]",
            "analytical", "[성우]",
            "sincere",    "[진수]",
            "hopeful",    "[다혜]"
    );

    private static final List<String> BODIES = List.of(
            "지금 많이 힘드시겠어요. 조금 더 이야기해 주실 수 있나요?",
            "상황을 정리해 보면, 주된 원인은 외부 압박으로 보입니다.",
            "솔직히 말씀드리면, 이 감정은 충분히 자연스러운 반응입니다.",
            "앞으로 나아질 수 있어요. 작은 한 걸음부터 시작해 보세요.",
            "말씀해 주셔서 고맙습니다. 당신의 감정은 소중합니다.",
            "함께라면 분명 좋은 방법을 찾을 수 있을 거예요."
    );

    @Override
    public String reply(String personaKey, String graphContext, String userMessage) {
        String prefix = PERSONA_PREFIX.getOrDefault(personaKey, "[상담사]");
        // stable hash: 입력 조합을 문자열로 이어붙인 뒤 hashCode → 절댓값 → 풀 인덱스
        int hash = Math.abs((personaKey + "|" + graphContext + "|" + userMessage).hashCode());
        String body = BODIES.get(hash % BODIES.size());
        return prefix + " " + body;
    }
}

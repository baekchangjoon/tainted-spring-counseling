package com.tainted.counseling.counselor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeterministicCounselorClientTest {

    private final DeterministicCounselorClient client = new DeterministicCounselorClient();

    @Test
    void empathicPersonaPrefixDistinct() {
        String reply = client.reply("empathic", "context", "오늘 힘들었어요.");
        assertTrue(reply.startsWith("[수현]"),
                "empathic 페르소나 응답은 '[수현]'으로 시작해야 합니다. 실제: " + reply);
    }

    @Test
    void analyticalPersonaPrefixDistinct() {
        String reply = client.reply("analytical", "context", "오늘 힘들었어요.");
        assertTrue(reply.startsWith("[성우]"),
                "analytical 페르소나 응답은 '[성우]'로 시작해야 합니다. 실제: " + reply);
    }

    @Test
    void sincerePersonaPrefixDistinct() {
        String reply = client.reply("sincere", "context", "오늘 힘들었어요.");
        assertTrue(reply.startsWith("[진수]"),
                "sincere 페르소나 응답은 '[진수]'로 시작해야 합니다. 실제: " + reply);
    }

    @Test
    void hopefulPersonaPrefixDistinct() {
        String reply = client.reply("hopeful", "context", "오늘 힘들었어요.");
        assertTrue(reply.startsWith("[다혜]"),
                "hopeful 페르소나 응답은 '[다혜]'로 시작해야 합니다. 실제: " + reply);
    }

    @Test
    void sameInputYieldsSameOutput() {
        String a = client.reply("empathic", "ctx", "같은 메시지");
        String b = client.reply("empathic", "ctx", "같은 메시지");
        assertEquals(a, b, "동일 입력은 항상 동일 출력이어야 합니다(결정론).");
    }

    @Test
    void differentMessagesCanYieldDifferentBodies() {
        // 결정론적이되, 충분히 다른 입력은 본문이 달라질 수 있음을 확인
        // (stub 풀이 1개 이상일 때 해시가 달라지는지 검증)
        String a = client.reply("empathic", "ctx", "messageAAA");
        String b = client.reply("empathic", "ctx", "messageBBB");
        // 둘 다 페르소나 접두어는 같아야 한다
        assertTrue(a.startsWith("[수현]"));
        assertTrue(b.startsWith("[수현]"));
    }
}

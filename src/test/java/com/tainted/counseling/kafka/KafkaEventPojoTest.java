package com.tainted.counseling.kafka;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kafka 이벤트 POJO(PostCreatedEvent, GraphUpdatedEvent)의 접근자 검증.
 * Jackson 역직렬화에 쓰이는 getter/setter 계약을 round-trip으로 확인한다.
 */
class KafkaEventPojoTest {

    @Test
    void postCreatedEvent_gettersReturnSetValues() {
        PostCreatedEvent e = new PostCreatedEvent();
        e.setEventId("ev-1");
        e.setPostId("post-1");
        e.setUserId("user-1");
        e.setCategory("mental");
        e.setMoodEmoji("😢");
        e.setOccurredAt("2026-06-20T00:00:00Z");

        assertThat(e.getEventId()).isEqualTo("ev-1");
        assertThat(e.getPostId()).isEqualTo("post-1");
        assertThat(e.getUserId()).isEqualTo("user-1");
        assertThat(e.getCategory()).isEqualTo("mental");
        assertThat(e.getMoodEmoji()).isEqualTo("😢");
        assertThat(e.getOccurredAt()).isEqualTo("2026-06-20T00:00:00Z");
    }

    @Test
    void postCreatedEvent_defaultsAreNull() {
        PostCreatedEvent e = new PostCreatedEvent();
        assertThat(e.getPostId()).isNull();
        assertThat(e.getUserId()).isNull();
    }

    @Test
    void graphUpdatedEvent_gettersReturnSetValues() {
        GraphUpdatedEvent e = new GraphUpdatedEvent();
        e.setEventId("ev-2");
        e.setUserId("user-2");
        e.setDiaryId("diary-9");
        e.setNodeCount(7);
        e.setOccurredAt("2026-06-20T01:00:00Z");

        assertThat(e.getEventId()).isEqualTo("ev-2");
        assertThat(e.getUserId()).isEqualTo("user-2");
        assertThat(e.getDiaryId()).isEqualTo("diary-9");
        assertThat(e.getNodeCount()).isEqualTo(7);
        assertThat(e.getOccurredAt()).isEqualTo("2026-06-20T01:00:00Z");
    }

    @Test
    void graphUpdatedEvent_nodeCountDefaultsToZero() {
        GraphUpdatedEvent e = new GraphUpdatedEvent();
        assertThat(e.getNodeCount()).isZero();
        assertThat(e.getUserId()).isNull();
    }
}

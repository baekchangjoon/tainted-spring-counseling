package com.tainted.counseling.kafka;

import com.tainted.counseling.service.CounselingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

/**
 * CounselingKafkaConsumer 단위 테스트.
 * 리스너의 null-guard 분기와 서비스 위임을 검증한다(Kafka 인프라 없이).
 */
class CounselingKafkaConsumerTest {

    private CounselingService service;
    private CounselingKafkaConsumer consumer;

    @BeforeEach
    void setUp() {
        service = mock(CounselingService.class);
        consumer = new CounselingKafkaConsumer(service);
    }

    @Test
    void onPostCreated_delegatesWhenPostIdAndUserIdPresent() {
        PostCreatedEvent event = new PostCreatedEvent();
        event.setPostId("post-1");
        event.setUserId("user-1");

        consumer.onPostCreated(event);

        verify(service).handlePostCreated("post-1", "user-1");
    }

    @Test
    void onPostCreated_skipsWhenPostIdNull() {
        PostCreatedEvent event = new PostCreatedEvent();
        event.setUserId("user-1");

        consumer.onPostCreated(event);

        verifyNoInteractions(service);
    }

    @Test
    void onPostCreated_skipsWhenUserIdNull() {
        PostCreatedEvent event = new PostCreatedEvent();
        event.setPostId("post-1");

        consumer.onPostCreated(event);

        verifyNoInteractions(service);
    }

    @Test
    void onGraphUpdated_delegatesWhenUserIdPresent() {
        GraphUpdatedEvent event = new GraphUpdatedEvent();
        event.setUserId("user-2");

        consumer.onGraphUpdated(event);

        verify(service).handleGraphUpdated("user-2");
    }

    @Test
    void onGraphUpdated_skipsWhenUserIdNull() {
        GraphUpdatedEvent event = new GraphUpdatedEvent();

        consumer.onGraphUpdated(event);

        verifyNoInteractions(service);
    }
}

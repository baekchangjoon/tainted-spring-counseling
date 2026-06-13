package com.tainted.counseling.kafka;

import com.tainted.counseling.service.CounselingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CounselingKafkaConsumer {

    private final CounselingService counselingService;

    public CounselingKafkaConsumer(CounselingService counselingService) {
        this.counselingService = counselingService;
    }

    @KafkaListener(topics = "post.created", containerFactory = "kafkaListenerContainerFactory")
    public void onPostCreated(PostCreatedEvent event) {
        if (event.getPostId() == null || event.getUserId() == null) return;
        counselingService.handlePostCreated(event.getPostId(), event.getUserId());
    }

    @KafkaListener(topics = "graph.updated", containerFactory = "kafkaListenerContainerFactory")
    public void onGraphUpdated(GraphUpdatedEvent event) {
        if (event.getUserId() == null) return;
        counselingService.handleGraphUpdated(event.getUserId());
    }
}

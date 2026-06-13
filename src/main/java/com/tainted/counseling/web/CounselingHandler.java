package com.tainted.counseling.web;

import com.tainted.counseling.service.CounselingService;
import com.tainted.counseling.web.dto.CreateSessionRequest;
import com.tainted.counseling.web.dto.SendMessageRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
public class CounselingHandler {

    private final CounselingService counselingService;

    public CounselingHandler(CounselingService counselingService) {
        this.counselingService = counselingService;
    }

    public Mono<ServerResponse> createSession(ServerRequest request) {
        return request.bodyToMono(CreateSessionRequest.class)
                .flatMap(counselingService::createSession)
                .flatMap(resp -> ServerResponse.ok().bodyValue(resp));
    }

    public Mono<ServerResponse> sendMessage(ServerRequest request) {
        String sessionId = request.pathVariable("id");
        return request.bodyToMono(SendMessageRequest.class)
                .flatMap(body -> counselingService.sendMessage(sessionId, body))
                .flatMap(resp -> ServerResponse.ok().bodyValue(resp));
    }
}

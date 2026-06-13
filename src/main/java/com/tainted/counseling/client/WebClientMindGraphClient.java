package com.tainted.counseling.client;

import org.springframework.web.reactive.function.client.WebClient;

public class WebClientMindGraphClient implements MindGraphClient {

    private final WebClient webClient;

    public WebClientMindGraphClient(WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public String graphContextFor(String userId) {
        try {
            String body = webClient.get()
                    .uri("/internal/graphs/user/{userId}", userId)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return body != null ? body : "";
        } catch (Exception e) {
            // mindgraph 가 없거나 장애 시 빈 컨텍스트로 상담 계속 진행
            return "";
        }
    }
}

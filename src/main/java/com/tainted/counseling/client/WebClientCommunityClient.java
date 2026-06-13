package com.tainted.counseling.client;

import org.springframework.web.reactive.function.client.WebClient;
import java.util.Map;

public class WebClientCommunityClient implements CommunityClient {

    private final WebClient webClient;

    public WebClientCommunityClient(WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public void addAiComment(String postId, String role, String content) {
        webClient.post()
                .uri("/internal/posts/{postId}/comments", postId)
                .bodyValue(Map.of("role", role, "content", content))
                .retrieve()
                .toBodilessEntity()
                .block();
    }
}

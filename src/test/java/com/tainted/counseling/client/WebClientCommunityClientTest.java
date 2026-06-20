package com.tainted.counseling.client;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * WebClientCommunityClient 단위 테스트.
 * 실제 HTTP 왕복을 MockWebServer로 검증한다(요청 메서드/경로/본문 + block 동작).
 */
class WebClientCommunityClientTest {

    private MockWebServer server;
    private WebClientCommunityClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        WebClient wc = WebClient.builder()
                .baseUrl(server.url("/").toString())
                .build();
        client = new WebClientCommunityClient(wc);
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void addAiComment_postsToCorrectUriWithRoleAndContentBody() throws InterruptedException {
        server.enqueue(new MockResponse().setResponseCode(200));

        client.addAiComment("post-77", "empathic", "공감 댓글입니다");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getMethod()).isEqualTo("POST");
        assertThat(req.getPath()).isEqualTo("/internal/posts/post-77/comments");
        String body = req.getBody().readUtf8();
        assertThat(body).contains("\"role\":\"empathic\"");
        assertThat(body).contains("\"content\":\"공감 댓글입니다\"");
    }

    @Test
    void addAiComment_acceptsCreatedResponse() throws InterruptedException {
        server.enqueue(new MockResponse().setResponseCode(201));

        client.addAiComment("p1", "hopeful", "내용");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getPath()).isEqualTo("/internal/posts/p1/comments");
    }

    @Test
    void addAiComment_propagatesServerErrorAsException() {
        server.enqueue(new MockResponse().setResponseCode(500));

        try {
            client.addAiComment("p-err", "sincere", "내용");
            org.junit.jupiter.api.Assertions.fail("5xx 응답은 예외로 전파되어야 한다");
        } catch (RuntimeException expected) {
            assertThat(expected).isNotNull();
        }
    }
}

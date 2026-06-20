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
 * WebClientMindGraphClient 단위 테스트.
 * 정상 본문 / 빈 본문 / 장애(예외) 시 빈 문자열 폴백을 MockWebServer로 검증한다.
 */
class WebClientMindGraphClientTest {

    private MockWebServer server;
    private WebClientMindGraphClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        WebClient wc = WebClient.builder()
                .baseUrl(server.url("/").toString())
                .build();
        client = new WebClientMindGraphClient(wc);
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void graphContextFor_returnsBodyOnSuccessAndCallsCorrectUri() throws InterruptedException {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("최근 우울 노드 3개"));

        String ctx = client.graphContextFor("user-9");

        assertThat(ctx).isEqualTo("최근 우울 노드 3개");
        RecordedRequest req = server.takeRequest();
        assertThat(req.getMethod()).isEqualTo("GET");
        assertThat(req.getPath()).isEqualTo("/internal/graphs/user/user-9");
    }

    @Test
    void graphContextFor_returnsEmptyStringWhenBodyIsNull() {
        // 본문 없는 200 → bodyToMono(String) 가 null → 빈 문자열 반환
        server.enqueue(new MockResponse().setResponseCode(200));

        String ctx = client.graphContextFor("user-empty");

        assertThat(ctx).isEmpty();
    }

    @Test
    void graphContextFor_returnsEmptyStringWhenServerFails() {
        // 5xx → WebClientResponseException → catch 블록 → 빈 문자열 폴백
        server.enqueue(new MockResponse().setResponseCode(503));

        String ctx = client.graphContextFor("user-down");

        assertThat(ctx).isEmpty();
    }

    @Test
    void graphContextFor_returnsEmptyStringWhenConnectionFails() throws IOException {
        // 서버를 내려 연결 자체를 실패시켜도 빈 문자열로 폴백되어야 한다
        server.shutdown();

        String ctx = client.graphContextFor("user-x");

        assertThat(ctx).isEmpty();
    }
}

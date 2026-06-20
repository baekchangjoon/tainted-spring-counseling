package com.tainted.counseling.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GlobalErrorWebExceptionHandler 단위 테스트.
 * SessionNotFoundException → 404, 그 외 → 500, problem+json 본문/헤더를 검증한다.
 */
class GlobalErrorWebExceptionHandlerTest {

    private final GlobalErrorWebExceptionHandler handler = new GlobalErrorWebExceptionHandler();
    private final ObjectMapper mapper = new ObjectMapper();

    private MockServerWebExchange exchange() {
        return MockServerWebExchange.from(MockServerHttpRequest.get("/internal/x").build());
    }

    @Test
    void sessionNotFound_yields404ProblemJson() {
        MockServerWebExchange exchange = exchange();
        SessionNotFoundException ex = new SessionNotFoundException("sess-1");

        StepVerifier.create(handler.handle(exchange, ex)).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exchange.getResponse().getHeaders().getContentType())
                .isEqualTo(MediaType.parseMediaType("application/problem+json"));

        JsonNode body = readBody(exchange);
        assertThat(body.get("title").asText()).isEqualTo("Session not found");
        assertThat(body.get("status").asInt()).isEqualTo(404);
        assertThat(body.get("detail").asText()).contains("sess-1");
    }

    @Test
    void genericException_yields500InternalError() {
        MockServerWebExchange exchange = exchange();
        RuntimeException ex = new IllegalStateException("boom");

        StepVerifier.create(handler.handle(exchange, ex)).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        JsonNode body = readBody(exchange);
        assertThat(body.get("title").asText()).isEqualTo("Internal error");
        assertThat(body.get("status").asInt()).isEqualTo(500);
        assertThat(body.get("detail").asText()).isEqualTo("boom");
    }

    @Test
    void nullMessageException_stillSerializes500() {
        MockServerWebExchange exchange = exchange();
        RuntimeException ex = new RuntimeException();

        StepVerifier.create(handler.handle(exchange, ex)).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        JsonNode body = readBody(exchange);
        assertThat(body.get("title").asText()).isEqualTo("Internal error");
    }

    private JsonNode readBody(MockServerWebExchange exchange) {
        StringBuilder sb = new StringBuilder();
        exchange.getResponse().getBodyAsString()
                .doOnNext(sb::append)
                .block();
        try {
            return mapper.readTree(sb.toString());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

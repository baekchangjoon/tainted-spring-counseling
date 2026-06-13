package com.tainted.counseling;

import com.tainted.counseling.client.CommunityClient;
import com.tainted.counseling.client.MindGraphClient;
import com.tainted.counseling.client.stub.StubCommunityClient;
import com.tainted.counseling.client.stub.StubMindGraphClient;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.main.allow-bean-definition-overriding=true")
@Testcontainers
class CounselingIntegrationTest {

    @Container
    static GenericContainer<?> redis =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.data.redis.host", redis::getHost);
        r.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        r.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @TestConfiguration
    static class StubConfig {
        @Bean @Primary
        public MindGraphClient mindGraphClient() { return new StubMindGraphClient(); }

        @Bean @Primary
        public CommunityClient communityClient() { return new StubCommunityClient(); }
    }

    @Autowired
    CommunityClient communityClient;

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        ((StubCommunityClient) communityClient).reset();
    }

    /** (a) 세션 생성 → 200 + sessionId 반환 */
    @Test
    void createSession_returns200WithSessionId() {
        given().contentType(ContentType.JSON)
                .body("{\"userId\":\"user-1\",\"personaKey\":\"empathic\"}")
                .when().post("/internal/counseling/sessions")
                .then().statusCode(200)
                .body("sessionId", not(emptyOrNullString()));
    }

    /** (b) 메시지 전송 → 페르소나 접두어 포함, 동일 입력 동일 응답 */
    @Test
    void sendMessage_empathic_replyContainsPrefixAndIsDeterministic() {
        String sessionId = given().contentType(ContentType.JSON)
                .body("{\"userId\":\"user-2\",\"personaKey\":\"empathic\"}")
                .when().post("/internal/counseling/sessions")
                .then().statusCode(200)
                .extract().path("sessionId");

        String body = "{\"personaKey\":\"empathic\",\"userId\":\"user-2\",\"message\":\"힘들어요\"}";

        String reply1 = given().contentType(ContentType.JSON).body(body)
                .when().post("/internal/counseling/sessions/" + sessionId + "/messages")
                .then().statusCode(200)
                .body("reply", containsString("[수현]"))
                .extract().path("reply");

        // 새 세션으로 같은 메시지 → 같은 응답(결정론)
        String sessionId2 = given().contentType(ContentType.JSON)
                .body("{\"userId\":\"user-3\",\"personaKey\":\"empathic\"}")
                .when().post("/internal/counseling/sessions")
                .then().statusCode(200)
                .extract().path("sessionId");

        String reply2 = given().contentType(ContentType.JSON).body(body)
                .when().post("/internal/counseling/sessions/" + sessionId2 + "/messages")
                .then().statusCode(200)
                .extract().path("reply");

        assertEquals(reply1, reply2, "동일 페르소나 + 동일 메시지 → 동일 응답(결정론)");
    }

    /** (c) post.created Kafka 메시지 → StubCommunityClient에 addAiComment 호출 캡처 */
    @Test
    void postCreatedKafka_triggersAddAiComment() throws Exception {
        String postId = "post-abc-123";
        String userId = "user-kafka-1";
        String event = String.format(
                "{\"eventId\":\"ev-1\",\"postId\":\"%s\",\"userId\":\"%s\"," +
                "\"category\":\"mental\",\"moodEmoji\":\"😢\",\"occurredAt\":\"2026-06-13T00:00:00Z\"}",
                postId, userId);

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName()))) {
            producer.send(new ProducerRecord<>("post.created", postId, event)).get();
        }

        // Kafka 소비 대기 (최대 10초)
        StubCommunityClient stub = (StubCommunityClient) communityClient;
        long deadline = System.currentTimeMillis() + 10_000;
        while (stub.getCalls().isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(200);
        }

        assertFalse(stub.getCalls().isEmpty(),
                "post.created 소비 후 addAiComment가 호출되어야 합니다.");
        StubCommunityClient.CapturedCall call = stub.getCalls().get(0);
        assertEquals(postId, call.postId(),
                "addAiComment는 올바른 postId로 호출되어야 합니다.");
        assertNotNull(call.role(), "role(페르소나 키)이 null이면 안 됩니다.");
        assertNotNull(call.content(), "댓글 본문이 null이면 안 됩니다.");
    }
}

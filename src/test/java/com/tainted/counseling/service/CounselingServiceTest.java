package com.tainted.counseling.service;

import com.tainted.counseling.client.CommunityClient;
import com.tainted.counseling.client.MindGraphClient;
import com.tainted.counseling.counselor.CounselorClient;
import com.tainted.counseling.domain.ChatRepository;
import com.tainted.counseling.domain.ChatSession;
import com.tainted.counseling.error.SessionNotFoundException;
import com.tainted.counseling.id.IdGenerator;
import com.tainted.counseling.web.dto.CreateSessionRequest;
import com.tainted.counseling.web.dto.CreateSessionResponse;
import com.tainted.counseling.web.dto.SendMessageRequest;
import com.tainted.counseling.web.dto.SendMessageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * CounselingService 순수 단위 테스트 (Mockito).
 * Redis/Kafka/HTTP 없이 협력자를 모두 모킹해 비즈니스 로직만 검증한다.
 */
class CounselingServiceTest {

    private ChatRepository chatRepository;
    private CounselorClient counselorClient;
    private MindGraphClient mindGraphClient;
    private CommunityClient communityClient;
    private IdGenerator idGenerator;
    private Clock clock;
    private CounselingService service;

    @BeforeEach
    void setUp() {
        chatRepository = mock(ChatRepository.class);
        counselorClient = mock(CounselorClient.class);
        mindGraphClient = mock(MindGraphClient.class);
        communityClient = mock(CommunityClient.class);
        idGenerator = mock(IdGenerator.class);
        clock = Clock.fixed(Instant.parse("2026-06-20T00:00:00Z"), ZoneOffset.UTC);
        service = new CounselingService(chatRepository, counselorClient,
                mindGraphClient, communityClient, idGenerator, clock);
    }

    @Test
    void createSession_generatesIdAndSavesSession() {
        when(idGenerator.newId()).thenReturn("sess-100");
        when(chatRepository.save(any(ChatSession.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createSession(new CreateSessionRequest("user-1", "empathic")))
                .assertNext((CreateSessionResponse resp) ->
                        assertThat(resp.sessionId()).isEqualTo("sess-100"))
                .verifyComplete();

        ArgumentCaptor<ChatSession> captor = ArgumentCaptor.forClass(ChatSession.class);
        verify(chatRepository).save(captor.capture());
        ChatSession saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo("sess-100");
        assertThat(saved.getUserId()).isEqualTo("user-1");
        assertThat(saved.getPersonaKey()).isEqualTo("empathic");
        assertThat(saved.getCreatedAt()).isEqualTo(Instant.parse("2026-06-20T00:00:00Z"));
    }

    @Test
    void sendMessage_appendsUserAndModelMessagesAndReturnsReply() {
        ChatSession existing = new ChatSession("sess-200", "user-2", "hopeful",
                Instant.parse("2026-06-19T00:00:00Z"));
        when(chatRepository.findById("sess-200")).thenReturn(Mono.just(existing));
        when(mindGraphClient.graphContextFor("user-2")).thenReturn("그래프 컨텍스트");
        when(counselorClient.reply("hopeful", "그래프 컨텍스트", "안녕하세요"))
                .thenReturn("[다혜] 응답");
        when(chatRepository.save(any(ChatSession.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.sendMessage("sess-200",
                        new SendMessageRequest("hopeful", "user-2", "안녕하세요")))
                .assertNext((SendMessageResponse resp) ->
                        assertThat(resp.reply()).isEqualTo("[다혜] 응답"))
                .verifyComplete();

        // user + model 두 메시지가 추가되어야 한다
        assertThat(existing.getMessages()).hasSize(2);
        assertThat(existing.getMessages().get(0).role()).isEqualTo("user");
        assertThat(existing.getMessages().get(0).content()).isEqualTo("안녕하세요");
        assertThat(existing.getMessages().get(1).role()).isEqualTo("model");
        assertThat(existing.getMessages().get(1).content()).isEqualTo("[다혜] 응답");
        verify(counselorClient).reply("hopeful", "그래프 컨텍스트", "안녕하세요");
    }

    @Test
    void sendMessage_emitsSessionNotFoundWhenMissing() {
        when(chatRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(service.sendMessage("nope",
                        new SendMessageRequest("empathic", "user-x", "메시지")))
                .expectError(SessionNotFoundException.class)
                .verify();

        verify(counselorClient, never()).reply(any(), any(), any());
        verify(chatRepository, never()).save(any());
    }

    @Test
    void handlePostCreated_picksDeterministicPersonaAndAddsComment() {
        when(mindGraphClient.graphContextFor("user-k")).thenReturn("ctx");
        when(counselorClient.reply(anyString(), eq("ctx"), anyString()))
                .thenReturn("[성우] 댓글");

        service.handlePostCreated("post-xyz", "user-k");

        // postId 해시 기반 페르소나는 결정론적 — 같은 postId면 같은 persona
        String[] personas = {"empathic", "analytical", "sincere", "hopeful"};
        int idx = Math.abs("post-xyz".hashCode()) % personas.length;
        String expectedPersona = personas[idx];

        ArgumentCaptor<String> roleCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> contentCaptor = ArgumentCaptor.forClass(String.class);
        verify(communityClient).addAiComment(eq("post-xyz"), roleCaptor.capture(), contentCaptor.capture());
        assertThat(roleCaptor.getValue()).isEqualTo(expectedPersona);
        assertThat(contentCaptor.getValue()).isEqualTo("[성우] 댓글");
        verify(counselorClient).reply(eq(expectedPersona), eq("ctx"),
                eq("게시글 post-xyz에 공감 댓글을 작성합니다."));
    }

    @Test
    void handlePostCreated_isDeterministicForSamePostId() {
        when(mindGraphClient.graphContextFor(anyString())).thenReturn("");
        when(counselorClient.reply(anyString(), anyString(), anyString())).thenReturn("reply");

        service.handlePostCreated("same-post", "u1");
        service.handlePostCreated("same-post", "u2");

        ArgumentCaptor<String> roles = ArgumentCaptor.forClass(String.class);
        verify(communityClient, times(2)).addAiComment(eq("same-post"), roles.capture(), anyString());
        assertThat(roles.getAllValues().get(0)).isEqualTo(roles.getAllValues().get(1));
    }

    @Test
    void handleGraphUpdated_warmsMindGraphContext() {
        when(mindGraphClient.graphContextFor("user-g")).thenReturn("warm");

        service.handleGraphUpdated("user-g");

        verify(mindGraphClient).graphContextFor("user-g");
        verifyNoInteractions(communityClient, counselorClient, chatRepository);
    }
}

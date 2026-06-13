package com.tainted.counseling.service;

import com.tainted.counseling.client.CommunityClient;
import com.tainted.counseling.client.MindGraphClient;
import com.tainted.counseling.counselor.CounselorClient;
import com.tainted.counseling.domain.ChatMessage;
import com.tainted.counseling.domain.ChatRepository;
import com.tainted.counseling.domain.ChatSession;
import com.tainted.counseling.error.SessionNotFoundException;
import com.tainted.counseling.id.IdGenerator;
import com.tainted.counseling.web.dto.CreateSessionRequest;
import com.tainted.counseling.web.dto.CreateSessionResponse;
import com.tainted.counseling.web.dto.SendMessageRequest;
import com.tainted.counseling.web.dto.SendMessageResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import java.time.Clock;
import java.time.Instant;

@Service
public class CounselingService {

    private final ChatRepository chatRepository;
    private final CounselorClient counselorClient;
    private final MindGraphClient mindGraphClient;
    private final CommunityClient communityClient;
    private final IdGenerator idGenerator;
    private final Clock clock;

    public CounselingService(ChatRepository chatRepository,
                             CounselorClient counselorClient,
                             MindGraphClient mindGraphClient,
                             CommunityClient communityClient,
                             IdGenerator idGenerator,
                             Clock clock) {
        this.chatRepository = chatRepository;
        this.counselorClient = counselorClient;
        this.mindGraphClient = mindGraphClient;
        this.communityClient = communityClient;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    public Mono<CreateSessionResponse> createSession(CreateSessionRequest request) {
        String sessionId = idGenerator.newId();
        ChatSession session = new ChatSession(
                sessionId, request.userId(), request.personaKey(), Instant.now(clock));
        return chatRepository.save(session)
                .map(s -> new CreateSessionResponse(s.getId()));
    }

    public Mono<SendMessageResponse> sendMessage(String sessionId, SendMessageRequest request) {
        return chatRepository.findById(sessionId)
                .switchIfEmpty(Mono.error(new SessionNotFoundException(sessionId)))
                .flatMap(session -> {
                    String graphContext = mindGraphClient.graphContextFor(request.userId());
                    String replyText = counselorClient.reply(
                            request.personaKey(), graphContext, request.message());
                    session.addMessage(ChatMessage.user(request.message(), Instant.now(clock)));
                    session.addMessage(ChatMessage.model(replyText, Instant.now(clock)));
                    return chatRepository.save(session)
                            .thenReturn(new SendMessageResponse(replyText));
                });
    }

    /** post.created 이벤트 처리: 결정론적 페르소나 선택 → AI 댓글 등록 */
    public void handlePostCreated(String postId, String userId) {
        // postId의 안정적 해시로 페르소나 결정 (같은 postId → 항상 같은 페르소나)
        String[] personas = {"empathic", "analytical", "sincere", "hopeful"};
        int idx = Math.abs(postId.hashCode()) % personas.length;
        String personaKey = personas[idx];
        String graphContext = mindGraphClient.graphContextFor(userId);
        String content = counselorClient.reply(personaKey, graphContext,
                "게시글 " + postId + "에 공감 댓글을 작성합니다.");
        communityClient.addAiComment(postId, personaKey, content);
    }

    /** graph.updated 이벤트 처리: Redis 캐시에 최신 컨텍스트 갱신 (mindgraph 재조회) */
    public void handleGraphUpdated(String userId) {
        // 명시적으로 mindgraph를 다시 조회해 캐시를 warm하는 효과만 노린다
        // (실제 저장은 mindGraphClient 구현체가 block으로 가져오며,
        //  추후 캐시 레이어가 붙으면 여기서 Redis write를 추가할 수 있다)
        mindGraphClient.graphContextFor(userId);
    }
}

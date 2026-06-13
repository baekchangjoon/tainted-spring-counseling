package com.tainted.counseling.client.stub;

import com.tainted.counseling.client.CommunityClient;
import java.util.ArrayList;
import java.util.List;

/**
 * community 없이 통합 테스트 가능.
 * addAiComment 호출을 캡처해 테스트에서 검증 가능.
 */
public class StubCommunityClient implements CommunityClient {

    public record CapturedCall(String postId, String role, String content) {}

    private final List<CapturedCall> calls = new ArrayList<>();

    @Override
    public void addAiComment(String postId, String role, String content) {
        calls.add(new CapturedCall(postId, role, content));
    }

    public List<CapturedCall> getCalls() {
        return calls;
    }

    public void reset() {
        calls.clear();
    }
}

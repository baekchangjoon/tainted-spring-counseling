package com.tainted.counseling.client.stub;

import com.tainted.counseling.client.MindGraphClient;

/** mindgraph 없이 통합 테스트 가능. 항상 빈 컨텍스트 반환. */
public class StubMindGraphClient implements MindGraphClient {
    @Override
    public String graphContextFor(String userId) {
        return "";
    }
}

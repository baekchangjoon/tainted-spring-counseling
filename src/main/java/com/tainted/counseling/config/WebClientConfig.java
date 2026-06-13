package com.tainted.counseling.config;

import com.tainted.counseling.client.CommunityClient;
import com.tainted.counseling.client.MindGraphClient;
import com.tainted.counseling.client.WebClientCommunityClient;
import com.tainted.counseling.client.WebClientMindGraphClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public MindGraphClient mindGraphClient(
            WebClient.Builder builder,
            @Value("${services.mindgraph.url}") String mindgraphUrl) {
        WebClient wc = builder.baseUrl(mindgraphUrl).build();
        return new WebClientMindGraphClient(wc);
    }

    @Bean
    public CommunityClient communityClient(
            WebClient.Builder builder,
            @Value("${services.community.url}") String communityUrl) {
        WebClient wc = builder.baseUrl(communityUrl).build();
        return new WebClientCommunityClient(wc);
    }
}

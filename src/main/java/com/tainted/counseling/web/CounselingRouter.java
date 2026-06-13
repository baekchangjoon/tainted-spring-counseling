package com.tainted.counseling.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.*;

@Configuration
public class CounselingRouter {

    @Bean
    public RouterFunction<ServerResponse> counselingRoutes(CounselingHandler handler) {
        return RouterFunctions.route()
                .POST("/internal/counseling/sessions", handler::createSession)
                .POST("/internal/counseling/sessions/{id}/messages", handler::sendMessage)
                .build();
    }
}

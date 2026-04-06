package com.aetherkb.gateway.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * FallbackController 单元测试
 */
class FallbackControllerTest {

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        FallbackController fallbackController = new FallbackController();
        // 使用默认配置，Spring Boot 会自动配置编解码器
        webTestClient = WebTestClient.bindToController(fallbackController).build();
    }

    @Test
    void testUserFallback_ShouldReturn503WithUserMessage() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/user")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(503)
                .jsonPath("$.message").isEqualTo("User service temporarily unavailable")
                .jsonPath("$.data").doesNotExist();
    }

    @Test
    void testGenericFallback_WithUserService_ShouldReturn503() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/user")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(503)
                .jsonPath("$.timestamp").exists()
                .jsonPath("$.requestId").doesNotExist();
    }

    @Test
    void testFallback_WithKnowledgeService_ShouldReturn503() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/knowledge")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(503)
                .jsonPath("$.message").value(msg -> 
                    msg.toString().contains("Service unavailable: knowledge"));
    }

    @Test
    void testFallback_WithTaskService_ShouldReturn503() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/task")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(503)
                .jsonPath("$.message").value(msg -> 
                    msg.toString().contains("Service unavailable: task"));
    }

    @Test
    void testFallback_WithAnyServiceName_ShouldReturn503() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/chat")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(503)
                .jsonPath("$.message").value(msg -> 
                    msg.toString().contains("Service unavailable: chat"));
    }

    @Test
    void testFallback_ResponseFormat_ShouldMatchResultStructure() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/test")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isNumber()
                .jsonPath("$.message").exists()
                .jsonPath("$.timestamp").isNumber()
                .jsonPath("$.data").doesNotExist();
    }

    @Test
    void testUserFallback_MessageContent_ShouldBeSpecific() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/user")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectBody()
                .jsonPath("$.message").isEqualTo("User service temporarily unavailable");
    }

    @Test
    void testFallback_ShouldNotHaveDataField() {
        // When & Then
        webTestClient.get()
                .uri("/fallback/any")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectBody()
                .jsonPath("$.data").doesNotExist();
    }
}

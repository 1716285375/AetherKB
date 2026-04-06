package com.aetherkb.gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AuthFilter 集成测试
 * 使用 Testcontainers 启动真实的 Redis 容器进行测试
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class AuthFilterIntegrationTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379)
            .withReuse(true);

    @DynamicPropertySource
    static void configureRedisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        reactiveRedisTemplate.delete(reactiveRedisTemplate.keys("*"))
                .as(StepVerifier::create)
                .verifyComplete();
    }

    @Test
    void testRedisConnection_Success() {
        // Given
        String key = "test:key";
        String value = "test-value";

        // When
        var setResult = reactiveRedisTemplate.opsForValue().set(key, value);
        var getResult = reactiveRedisTemplate.opsForValue().get(key);

        // Then
        setResult.as(StepVerifier::create)
                .expectNext(true)
                .verifyComplete();

        getResult.as(StepVerifier::create)
                .expectNext(value)
                .verifyComplete();
    }

    @Test
    void testBlacklistToken_OperationSuccess() {
        // Given
        String token = "test-token-123";
        String blacklistKey = "blacklist:" + token;

        // When - 将令牌加入黑名单
        var setResult = reactiveRedisTemplate.opsForValue().set(blacklistKey, "true");
        
        // Then - 验证是否在黑名单中
        var hasKeyResult = reactiveRedisTemplate.hasKey(blacklistKey);

        setResult.as(StepVerifier::create)
                .expectNext(true)
                .verifyComplete();

        hasKeyResult.as(StepVerifier::create)
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void testNonExistentBlacklistToken() {
        // Given
        String nonExistentToken = "non-existent-token";
        String blacklistKey = "blacklist:" + nonExistentToken;

        // When
        var hasKeyResult = reactiveRedisTemplate.hasKey(blacklistKey);

        // Then
        hasKeyResult.as(StepVerifier::create)
                .expectNext(false)
                .verifyComplete();
    }
}

package com.aetherkb.gateway.filter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * RequestIdFilter 单元测试
 */
@ExtendWith(MockitoExtension.class)
class RequestIdFilterTest {

    @Mock
    private GatewayFilterChain chain;

    @InjectMocks
    private RequestIdFilter requestIdFilter;

    @Test
    void testFilter_ShouldAddRequestIdHeader() {
        // Given
        ServerHttpRequest mockRequest = mock(ServerHttpRequest.class);
        ServerHttpRequest mutatedRequest = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder mutator = mock(ServerHttpRequest.Builder.class);
        
        when(mockRequest.mutate()).thenReturn(mutator);
        when(mutator.header(eq("X-Request-Id"), anyString())).thenReturn(mutator);
        when(mutator.build()).thenReturn(mutatedRequest);
        
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getRequest()).thenReturn(mockRequest);
        
        ServerWebExchange.Builder exchangeMutator = mock(ServerWebExchange.Builder.class);
        when(exchange.mutate()).thenReturn(exchangeMutator);
        when(exchangeMutator.request(mutatedRequest)).thenReturn(exchangeMutator);
        when(exchangeMutator.build()).thenReturn(exchange);
        
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        // When
        StepVerifier.create(requestIdFilter.filter(exchange, chain))
                .verifyComplete();

        // Then - 验证添加了请求头
        verify(mutator).header(eq("X-Request-Id"), anyString());
    }

    @Test
    void testFilter_RequestIdShouldBeValidUUID() {
        // Given
        ServerHttpRequest mockRequest = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder mutator = mock(ServerHttpRequest.Builder.class);
        
        when(mockRequest.mutate()).thenReturn(mutator);
        when(mutator.header(eq("X-Request-Id"), anyString())).thenAnswer(invocation -> {
            String requestId = invocation.getArgument(1);
            // 验证是否是有效的 UUID
            assertDoesNotThrow(() -> UUID.fromString(requestId));
            return mutator;
        });
        when(mutator.build()).thenReturn(mockRequest);
        
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getRequest()).thenReturn(mockRequest);
        ServerWebExchange.Builder exchangeMutator = mock(ServerWebExchange.Builder.class);
        when(exchange.mutate()).thenReturn(exchangeMutator);
        when(exchangeMutator.request(mockRequest)).thenReturn(exchangeMutator);
        when(exchangeMutator.build()).thenReturn(exchange);
        
        when(chain.filter(any())).thenReturn(Mono.empty());

        // When & Then
        StepVerifier.create(requestIdFilter.filter(exchange, chain))
                .verifyComplete();
    }

    @Test
    void testFilter_EachRequestShouldHaveUniqueRequestId() {
        // Given
        String[] requestIds = new String[3];
        
        for (int i = 0; i < 3; i++) {
            final int index = i;
            ServerHttpRequest mockRequest = mock(ServerHttpRequest.class);
            ServerHttpRequest.Builder mutator = mock(ServerHttpRequest.Builder.class);
            
            when(mockRequest.mutate()).thenReturn(mutator);
            when(mutator.header(eq("X-Request-Id"), anyString())).thenAnswer(invocation -> {
                requestIds[index] = invocation.getArgument(1);
                return mutator;
            });
            when(mutator.build()).thenReturn(mockRequest);
            
            ServerWebExchange exchange = mock(ServerWebExchange.class);
            when(exchange.getRequest()).thenReturn(mockRequest);
            ServerWebExchange.Builder exchangeMutator = mock(ServerWebExchange.Builder.class);
            when(exchange.mutate()).thenReturn(exchangeMutator);
            when(exchangeMutator.request(mockRequest)).thenReturn(exchangeMutator);
            when(exchangeMutator.build()).thenReturn(exchange);
            
            when(chain.filter(any())).thenReturn(Mono.empty());

            // When
            StepVerifier.create(requestIdFilter.filter(exchange, chain))
                    .verifyComplete();
        }

        // Then - 验证每个请求 ID 都是唯一的
        assertNotNull(requestIds[0]);
        assertNotNull(requestIds[1]);
        assertNotNull(requestIds[2]);
        assertNotEquals(requestIds[0], requestIds[1]);
        assertNotEquals(requestIds[1], requestIds[2]);
        assertNotEquals(requestIds[0], requestIds[2]);
    }

    @Test
    void testFilter_ShouldCallChainFilter() {
        // Given
        ServerHttpRequest mockRequest = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder mutator = mock(ServerHttpRequest.Builder.class);
        
        when(mockRequest.mutate()).thenReturn(mutator);
        when(mutator.header(any(), any())).thenReturn(mutator);
        when(mutator.build()).thenReturn(mockRequest);
        
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getRequest()).thenReturn(mockRequest);
        ServerWebExchange.Builder exchangeMutator = mock(ServerWebExchange.Builder.class);
        when(exchange.mutate()).thenReturn(exchangeMutator);
        when(exchangeMutator.request(mockRequest)).thenReturn(exchangeMutator);
        when(exchangeMutator.build()).thenReturn(exchange);
        
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        // When
        StepVerifier.create(requestIdFilter.filter(exchange, chain))
                .verifyComplete();

        // Then - 验证调用了 chain.filter
        verify(chain, times(1)).filter(any());
    }

    @Test
    void testGetOrder_ShouldReturnHighestPrecedence() {
        // When
        int order = requestIdFilter.getOrder();

        // Then - 验证优先级为最高
        assertEquals(Ordered.HIGHEST_PRECEDENCE, order);
    }

    @Test
    void testFilter_RequestIdFormat() {
        // Given
        final boolean[] isValidFormat = {true};
        
        ServerHttpRequest mockRequest = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder mutator = mock(ServerHttpRequest.Builder.class);
        
        when(mockRequest.mutate()).thenReturn(mutator);
        when(mutator.header(eq("X-Request-Id"), anyString())).thenAnswer(invocation -> {
            String requestId = invocation.getArgument(1);
            // 验证格式：应该是 UUID 格式（包含连字符）
            if (!requestId.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
                isValidFormat[0] = false;
            }
            return mutator;
        });
        when(mutator.build()).thenReturn(mockRequest);
        
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getRequest()).thenReturn(mockRequest);
        ServerWebExchange.Builder exchangeMutator = mock(ServerWebExchange.Builder.class);
        when(exchange.mutate()).thenReturn(exchangeMutator);
        when(exchangeMutator.request(mockRequest)).thenReturn(exchangeMutator);
        when(exchangeMutator.build()).thenReturn(exchange);
        
        when(chain.filter(any())).thenReturn(Mono.empty());

        // When
        StepVerifier.create(requestIdFilter.filter(exchange, chain))
                .verifyComplete();

        // Then
        assertTrue(isValidFormat[0], "Request ID should be in valid UUID format");
    }
}

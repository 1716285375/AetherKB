# 13-WebSocket实时推送

## 1. 概述

WebSocket 实时推送用于向客户端推送任务进度、聊天消息等实时信息。本项目使用 Spring WebSocket + STOMP 协议实现。

## 2. 应用场景

- **文档处理进度**：文档解析、向量化的实时进度
- **聊天消息**：AI 回答的流式推送
- **任务状态**：异步任务状态变更通知
- **系统通知**：全局广播消息

## 3. 项目配置

### 3.1 添加依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

### 3.2 WebSocket 配置

```java
// chat-service/src/main/java/com/aetherkb/chat/config/WebSocketConfig.java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 启用简单的内存消息代理
        config.enableSimpleBroker("/topic", "/queue");
        // 设置应用前缀
        config.setApplicationDestinationPrefixes("/app");
        // 设置用户前缀
        config.setUserDestinationPrefix("/user");
    }
    
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册端点
        registry.addEndpoint("/ws/chat")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
    
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        // 添加拦截器进行认证
        registration.interceptors(new AuthChannelInterceptor());
    }
}
```

### 3.3 认证拦截器

```java
// chat-service/src/main/java/com/aetherkb/chat/websocket/AuthChannelInterceptor.java
@Component
public class AuthChannelInterceptor implements ChannelInterceptor {
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = accessor.getFirstNativeHeader("Authorization");
            
            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
                
                try {
                    Claims claims = jwtUtil.parseToken(token);
                    Long userId = Long.valueOf(claims.getSubject());
                    
                    // 设置用户认证信息
                    accessor.setUser(new StompPrincipal(String.valueOf(userId)));
                    accessor.getSessionAttributes().put("userId", userId);
                    
                } catch (Exception e) {
                    throw new MessagingException("Invalid token");
                }
            } else {
                throw new MessagingException("Missing or invalid token");
            }
        }
        
        return message;
    }
}
```

## 4. 消息处理器

### 4.1 聊天消息处理器

```java
// chat-service/src/main/java/com/aetherkb/chat/websocket/ChatWebSocketHandler.java
@Controller
@Slf4j
public class ChatWebSocketHandler {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private ChatService chatService;
    
    /**
     * 处理客户端发送的消息
     */
    @MessageMapping("/chat.send")
    public void handleChatMessage(@Payload ChatMessage message, 
                                   Principal principal) {
        Long userId = Long.valueOf(principal.getName());
        log.info("收到用户 {} 的消息: {}", userId, message.getContent());
        
        // 构建请求
        ChatRequest request = ChatRequest.builder()
                .conversationId(message.getConversationId())
                .kbId(message.getKbId())
                .message(message.getContent())
                .build();
        
        // 流式处理并推送
        chatService.chatStream(request, userId)
                .subscribe(chunk -> {
                    // 推送消息片段到客户端
                    messagingTemplate.convertAndSendToUser(
                            principal.getName(),
                            "/queue/chat/" + message.getConversationId(),
                            ChatStreamResponse.builder()
                                    .type("chunk")
                                    .content(chunk)
                                    .build()
                    );
                }, error -> {
                    log.error("聊天处理失败", error);
                    messagingTemplate.convertAndSendToUser(
                            principal.getName(),
                            "/queue/chat/" + message.getConversationId(),
                            ChatStreamResponse.builder()
                                    .type("error")
                                    .content("处理失败: " + error.getMessage())
                                    .build()
                    );
                }, () -> {
                    // 发送完成标记
                    messagingTemplate.convertAndSendToUser(
                            principal.getName(),
                            "/queue/chat/" + message.getConversationId(),
                            ChatStreamResponse.builder()
                                    .type("complete")
                                    .build()
                    );
                });
    }
}
```

### 4.2 任务进度推送

```java
// task-service/src/main/java/com/aetherkb/task/websocket/TaskProgressHandler.java
@Component
@Slf4j
public class TaskProgressHandler {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    /**
     * 推送文档处理进度
     */
    public void sendDocProgress(Long docId, String status, Object data) {
        TaskProgressMessage message = TaskProgressMessage.builder()
                .docId(docId)
                .status(status)
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        
        messagingTemplate.convertAndSend(
                "/topic/doc/" + docId,
                message
        );
        
        log.debug("推送文档进度: docId={}, status={}", docId, status);
    }
    
    /**
     * 推送任务状态变更
     */
    public void sendTaskStatus(Long taskId, String status, String message) {
        TaskStatusMessage statusMessage = TaskStatusMessage.builder()
                .taskId(taskId)
                .status(status)
                .message(message)
                .timestamp(System.currentTimeMillis())
                .build();
        
        messagingTemplate.convertAndSend(
                "/topic/task/" + taskId,
                statusMessage
        );
    }
    
    /**
     * 向特定用户推送消息
     */
    public void sendToUser(Long userId, String destination, Object payload) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(userId),
                destination,
                payload
        );
    }
    
    /**
     * 广播消息
     */
    public void broadcast(String destination, Object payload) {
        messagingTemplate.convertAndSend(destination, payload);
    }
}
```

## 5. 前端连接示例

### 5.1 JavaScript 客户端

```javascript
// 使用 SockJS 和 STOMP 连接
const socket = new SockJS('http://localhost:8084/ws/chat');
const stompClient = Stomp.over(socket);

// 连接
stompClient.connect(
    { 'Authorization': 'Bearer ' + token },
    function(frame) {
        console.log('Connected: ' + frame);
        
        // 订阅个人消息队列
        stompClient.subscribe('/user/queue/chat/' + conversationId, 
            function(message) {
                const response = JSON.parse(message.body);
                handleChatResponse(response);
            }
        );
        
        // 订阅文档进度
        stompClient.subscribe('/topic/doc/' + docId, 
            function(message) {
                const progress = JSON.parse(message.body);
                updateProgress(progress);
            }
        );
    },
    function(error) {
        console.error('Connection error: ', error);
    }
);

// 发送消息
function sendMessage(content) {
    stompClient.send('/app/chat.send', {}, JSON.stringify({
        conversationId: conversationId,
        kbId: kbId,
        content: content
    }));
}

// 处理响应
function handleChatResponse(response) {
    switch(response.type) {
        case 'chunk':
            appendMessage(response.content);
            break;
        case 'error':
            showError(response.content);
            break;
        case 'complete':
            finishMessage();
            break;
    }
}
```

## 6. 心跳检测

```java
// chat-service/src/main/java/com/aetherkb/chat/websocket/HeartbeatHandler.java
@Component
public class HeartbeatHandler {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Scheduled(fixedRate = 30000) // 每30秒发送一次心跳
    public void sendHeartbeat() {
        HeartbeatMessage heartbeat = HeartbeatMessage.builder()
                .timestamp(System.currentTimeMillis())
                .type("heartbeat")
                .build();
        
        messagingTemplate.convertAndSend("/topic/heartbeat", heartbeat);
    }
}
```

## 7. 连接管理

```java
// chat-service/src/main/java/com/aetherkb/chat/websocket/WebSocketEventListener.java
@Component
@Slf4j
public class WebSocketEventListener {
    
    @Autowired
    private UserSessionService sessionService;
    
    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Long userId = (Long) accessor.getSessionAttributes().get("userId");
        String sessionId = accessor.getSessionId();
        
        sessionService.registerSession(userId, sessionId);
        log.info("用户 {} 连接 WebSocket, sessionId: {}", userId, sessionId);
    }
    
    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        
        sessionService.removeSession(sessionId);
        log.info("WebSocket 连接断开, sessionId: {}", sessionId);
    }
}
```

## 8. 下一步

阅读 [14-测试监控与部署.md](14-测试监控与部署.md) 了解项目测试、监控和部署方案。

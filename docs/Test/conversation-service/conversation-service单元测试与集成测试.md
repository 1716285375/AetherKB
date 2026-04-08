# conversation-service 单元测试与集成测试

## 1. 测试设计原则

### 1.1 AAA 模式

所有测试遵循 Arrange-Act-Assert 模式：

```java
@Test
@DisplayName("创建会话 - 成功")
void testCreateConversation_Success() {
    // Arrange - 准备测试数据
    Long userId = 1L;
    CreateConversationRequest request = new CreateConversationRequest();
    request.setTitle("测试会话");
    
    when(conversationMapper.insert(any())).thenReturn(1);
    
    // Act - 执行被测试的操作
    Long conversationId = conversationService.createConversation(userId, request);
    
    // Assert - 验证结果
    assertNotNull(conversationId);
    verify(conversationMapper).insert(any());
}
```

### 1.2 单一职责

每个测试方法只测试一个场景：

```java
// 正确：每个方法测试一个场景
@Test
void testCreate_Success() { }

@Test
void testCreate_InvalidTitle() { }

@Test
void testCreate_NullUserId() { }

// 错误：一个方法测试多个场景
@Test
void testCreate() {
    // 测试成功场景
    // 测试失败场景
    // 测试边界场景
}
```

## 2. 单元测试

### 2.1 Service 层单元测试

**ConversationService 测试要点：**

```java
@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {
    
    @Mock
    private ConversationMapper conversationMapper;
    
    @InjectMocks
    private ConversationServiceImpl conversationService;
    
    // 测试点：
    // 1. 创建会话 - 正常流程
    // 2. 创建会话 - 参数校验
    // 3. 查询列表 - 空列表
    // 4. 删除会话 - 权限校验
    // 5. 验证所有权 - 存在/不存在
}
```

**关键测试场景：**

| 测试场景 | 输入 | 预期输出 |
|---------|------|---------|
| 创建会话成功 | 有效 userId 和 title | 返回 conversationId |
| 删除会话无权限 | 非所有者 userId | 抛出 BusinessException |
| 查询不存在的会话 | 无效的 conversationId | 返回 null 或异常 |

### 2.2 MessageService 单元测试

**测试要点：**

```java
@ExtendWith(MockitoExtension.class)
class MessageServiceTest {
    
    @Mock
    private MessageMapper messageMapper;
    
    @Mock
    private IConversationService conversationService;
    
    @Mock
    private IContextService contextService;
    
    @InjectMocks
    private MessageServiceImpl messageService;
    
    // 测试点：
    // 1. 保存消息 - sequence_no 自动计算
    // 2. 保存消息 - 更新会话元数据
    // 3. 保存消息 - 刷新缓存
    // 4. 查询消息 - 权限校验
    // 5. 获取上下文 - 委托给 ContextService
}
```

### 2.3 ContextService 单元测试

**Redis 缓存测试：**

```java
@ExtendWith(MockitoExtension.class)
class ContextServiceTest {
    
    @Mock
    private MessageMapper messageMapper;
    
    @Mock
    private StringRedisTemplate redisTemplate;
    
    @Mock
    private ValueOperations<String, String> valueOperations;
    
    @InjectMocks
    private ContextServiceImpl contextService;
    
    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }
    
    // 测试点：
    // 1. 缓存命中 - 直接返回
    // 2. 缓存未命中 - 查库并回填
    // 3. 缓存序列化失败 - 降级处理
    // 4. 刷新缓存 - 删除 key
}
```

## 3. 集成测试

### 3.1 使用 Testcontainers

**基础配置：**

```java
@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@Transactional
abstract class BaseIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("test_aetherkb")
            .withUsername("test")
            .withPassword("test");
    
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
            .withExposedPorts(6379);
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }
}
```

### 3.2 Service 层集成测试

**完整业务流程测试：**

```java
class ConversationServiceIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private IConversationService conversationService;
    
    @Autowired
    private ConversationMapper conversationMapper;
    
    @Test
    @DisplayName("创建会话 - 集成测试")
    void testCreateConversation_Integration() {
        // Given
        Long userId = 1L;
        CreateConversationRequest request = new CreateConversationRequest();
        request.setKbId(100L);
        request.setTitle("集成测试会话");
        
        // When
        Long conversationId = conversationService.createConversation(userId, request);
        
        // Then
        assertNotNull(conversationId);
        
        Conversation saved = conversationMapper.selectById(conversationId);
        assertNotNull(saved);
        assertEquals(userId, saved.getUserId());
        assertEquals("集成测试会话", saved.getTitle());
    }
    
    @Test
    @DisplayName("多轮对话流程 - 集成测试")
    void testMultiTurnConversation_Integration() {
        // 1. 创建会话
        Long convId = createTestConversation();
        
        // 2. 保存用户消息
        saveTestMessage(convId, "user", "问题1");
        
        // 3. 保存助手回复
        saveTestMessage(convId, "assistant", "回答1");
        
        // 4. 验证会话元数据更新
        Conversation conv = conversationMapper.selectById(convId);
        assertEquals(2, conv.getMessageCount());
        assertEquals("回答1", conv.getLastMessage());
    }
}
```

### 3.3 Controller 层集成测试

**使用 MockMvc：**

```java
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConversationControllerIntegrationTest extends BaseIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Test
    @DisplayName("创建会话 API - 成功")
    void testCreateConversation_Success() throws Exception {
        CreateConversationRequest request = new CreateConversationRequest();
        request.setTitle("API 测试会话");
        
        mockMvc.perform(post("/api/conversation/create")
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isNumber());
    }
    
    @Test
    @DisplayName("查询会话列表 API - 成功")
    void testListConversations_Success() throws Exception {
        mockMvc.perform(get("/api/conversation/list")
                .header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }
}
```

## 4. Mapper 测试

### 4.1 自定义 SQL 测试

```java
@DataJpaTest
@Import(TestConfig.class)
class ConversationMapperTest extends BaseIntegrationTest {
    
    @Autowired
    private ConversationMapper conversationMapper;
    
    @Test
    @DisplayName("更新最后消息 - 测试")
    void testUpdateLastMessage() {
        // Given
        Conversation conv = new Conversation();
        conv.setUserId(1L);
        conv.setTitle("测试");
        conversationMapper.insert(conv);
        
        // When
        conversationMapper.updateLastMessage(conv.getId(), "新消息");
        
        // Then
        Conversation updated = conversationMapper.selectById(conv.getId());
        assertEquals("新消息", updated.getLastMessage());
    }
    
    @Test
    @DisplayName("增加消息计数 - 测试")
    void testIncreaseMessageCount() {
        // Given
        Conversation conv = new Conversation();
        conv.setUserId(1L);
        conv.setMessageCount(0);
        conversationMapper.insert(conv);
        
        // When
        conversationMapper.increaseMessageCount(conv.getId());
        conversationMapper.increaseMessageCount(conv.getId());
        
        // Then
        Conversation updated = conversationMapper.selectById(conv.getId());
        assertEquals(2, updated.getMessageCount());
    }
}
```

## 5. 端到端测试

### 5.1 完整业务流程

```java
@SpringBootTest
@Transactional
class EndToEndTest extends BaseIntegrationTest {
    
    @Autowired
    private IConversationService conversationService;
    
    @Autowired
    private IMessageService messageService;
    
    @Test
    @DisplayName("完整对话流程 - 端到端测试")
    void testCompleteConversationFlow() {
        Long userId = 1L;
        
        // 1. 创建会话
        CreateConversationRequest createReq = new CreateConversationRequest();
        createReq.setKbId(100L);
        createReq.setTitle("Java 学习会话");
        Long convId = conversationService.createConversation(userId, createReq);
        
        // 2. 多轮对话
        for (int i = 1; i <= 3; i++) {
            // 用户消息
            SaveMessageRequest userMsg = new SaveMessageRequest();
            userMsg.setConversationId(convId);
            userMsg.setRole("user");
            userMsg.setContent("问题" + i);
            messageService.saveMessage(userId, userMsg);
            
            // 助手回复
            SaveMessageRequest assistantMsg = new SaveMessageRequest();
            assistantMsg.setConversationId(convId);
            assistantMsg.setRole("assistant");
            assistantMsg.setContent("回答" + i);
            messageService.saveMessage(userId, assistantMsg);
        }
        
        // 3. 验证结果
        List<ConversationVO> conversations = conversationService.listConversations(userId);
        assertEquals(1, conversations.size());
        assertEquals(6, conversations.get(0).getMessageCount());
        
        // 4. 验证上下文
        List<ContextVO> contexts = messageService.getRecentContext(userId, convId, 10);
        assertEquals(6, contexts.size());
        assertEquals("问题1", contexts.get(0).getContent());
        assertEquals("回答3", contexts.get(5).getContent());
    }
}
```

## 6. 性能测试

### 6.1 并发测试

```java
@SpringBootTest
@Transactional
class PerformanceTest extends BaseIntegrationTest {
    
    @Autowired
    private IMessageService messageService;
    
    @Test
    @DisplayName("并发保存消息 - 性能测试")
    void testConcurrentMessageSave() throws InterruptedException {
        Long userId = 1L;
        Long convId = createTestConversation();
        
        int threadCount = 10;
        int messagesPerThread = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        
        long start = System.currentTimeMillis();
        
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < messagesPerThread; j++) {
                        SaveMessageRequest req = new SaveMessageRequest();
                        req.setConversationId(convId);
                        req.setRole("user");
                        req.setContent("线程" + threadId + "-消息" + j);
                        messageService.saveMessage(userId, req);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await(30, TimeUnit.SECONDS);
        long duration = System.currentTimeMillis() - start;
        
        System.out.println("总耗时: " + duration + "ms");
        assertTrue(duration < 10000, "应该在 10 秒内完成");
    }
}
```

## 7. 异常测试

### 7.1 业务异常测试

```java
@Test
@DisplayName("删除会话 - 无权访问")
void testDeleteConversation_Forbidden() {
    // Given
    Long ownerId = 1L;
    Long otherUserId = 999L;
    Long convId = conversationService.createConversation(ownerId, createRequest("测试"));
    
    // When & Then
    assertThrows(BusinessException.class, () -> {
        conversationService.deleteConversation(otherUserId, convId);
    });
}
```

### 7.2 参数校验测试

```java
@Test
@DisplayName("保存消息 - 内容为空")
void testSaveMessage_EmptyContent() {
    SaveMessageRequest request = new SaveMessageRequest();
    request.setConversationId(1L);
    request.setRole("user");
    request.setContent(""); // 空内容
    
    assertThrows(MethodArgumentNotValidException.class, () -> {
        // 触发验证
    });
}
```

## 8. 测试最佳实践

### 8.1 测试数据隔离

```java
// 推荐：每个测试方法独立
@Test
void test1() {
    // 创建自己的测试数据
}

@Test
void test2() {
    // 创建自己的测试数据，不依赖 test1
}

// 避免：测试之间有依赖
@Test
void testStep1() { /* ... */ }

@Test  
void testStep2() { // 依赖 testStep1 的数据
    /* ... */
}
```

### 8.2 清晰的断言信息

```java
// 推荐：提供清晰的断言信息
assertEquals(expected, actual, "消息数量应该为 2");

// 使用 AssertJ（更流畅）
assertThat(actual)
    .as("消息数量")
    .isEqualTo(expected);

// 避免：没有说明的断言
assertEquals(expected, actual);
```

### 8.3 合理的超时设置

```java
@Test
@Timeout(value = 5, unit = TimeUnit.SECONDS)
void testShouldCompleteQuickly() {
    // 测试应该在 5 秒内完成
}
```

## 9. 常见问题

### Q1: Mockito 无法 Mock 静态方法？

**A**: 使用 Mockito 5.x 的 mockStatic：

```java
try (MockedStatic<Utils> mocked = mockStatic(Utils.class)) {
    mocked.when(() -> Utils.staticMethod()).thenReturn("mocked");
    // 测试代码
}
```

### Q2: Testcontainers 启动很慢？

**A**: 使用静态容器（@Container static），容器会在类级别复用：

```java
@Container
static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
```

### Q3: 如何测试 Redis 缓存逻辑？

**A**: 使用 GenericContainer + StringRedisTemplate：

```java
@Container
static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
        .withExposedPorts(6379);
```

## 10. 相关文档

- [测试策略与环境](conversation-service测试策略与环境.md)
- [测试用例示例](conversation-service测试用例示例.md)
- [测试执行与报告](conversation-service测试执行与报告.md)

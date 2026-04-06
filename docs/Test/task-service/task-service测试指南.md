# task-service 模块测试指南

## 1. 测试策略

task-service 模块负责 AI 任务的调度和处理，包括向量化任务消费、Elasticsearch 集成和任务管理。由于其涉及多个外部依赖（Kafka、Elasticsearch、MySQL），需要采用分层的测试策略来确保代码质量。

### 1.1 测试层次

- **单元测试**：测试各个组件的独立功能，使用 Mock 隔离外部依赖
- **集成测试**：测试组件之间的协作，使用 Testcontainers 模拟真实环境
- **端到端测试**：测试完整的任务处理流程

### 1.2 测试覆盖范围

- **配置类**：KafkaConfig、ElasticsearchConfig
- **实体类**：AsyncTask、VectorDocument、VectorizeTaskMessage
- **服务类**：ElasticsearchService、TaskService、EmbeddingService
- **消费者**：VectorizeConsumer
- **控制器**：TaskController
- **Mapper 接口**：AsyncTaskMapper、KnowledgeChunkMapper

## 2. 测试框架推荐

- **JUnit 5**：单元测试框架
- **Mockito**：模拟测试
- **AssertJ**：断言库
- **Spring Boot Test**：集成测试
- **Testcontainers**：容器化测试环境
  - MySQL Container
  - Kafka Container
  - Elasticsearch Container

## 3. 单元测试设计

### 3.1 服务类测试

#### ElasticsearchService 测试

**测试要点**：
- 测试 save() 方法是否正确保存文档并生成 ID
- 测试 batchSave() 方法是否批量保存文档
- 测试 deleteByChunkId() 方法是否根据条件删除文档
- 测试 deleteByDocId() 方法是否根据条件删除文档

**测试用例示例**：
```java
@ExtendWith(MockitoExtension.class)
class ElasticsearchServiceTest {
    
    @Mock
    private ElasticsearchOperations elasticsearchOperations;
    
    @InjectMocks
    private ElasticsearchServiceImpl elasticsearchService;
    
    @Test
    void testSaveWithGeneratedId() {
        VectorDocument document = new VectorDocument();
        document.setChunkId(1L);
        document.setContent("test content");
        
        when(elasticsearchOperations.save(any(VectorDocument.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        
        String id = elasticsearchService.save(document);
        
        assertNotNull(id);
        assertEquals(id, document.getId());
        verify(elasticsearchOperations).save(document);
    }
    
    @Test
    void testBatchSave() {
        List<VectorDocument> documents = Arrays.asList(
            createDocument(1L),
            createDocument(2L)
        );
        
        elasticsearchService.batchSave(documents);
        
        verify(elasticsearchOperations).save(documents);
        assertTrue(documents.stream().allMatch(d -> d.getId() != null));
    }
    
    @Test
    void testDeleteByChunkId() {
        Long chunkId = 1L;
        
        elasticsearchService.deleteByChunkId(chunkId);
        
        // 验证查询和删除逻辑被调用
        verify(elasticsearchOperations).search(any(NativeQuery.class), 
            eq(VectorDocument.class));
    }
}
```

#### TaskService 测试

**测试要点**：
- 测试 listTasks() 方法是否正确分页查询
- 测试 getTaskDetail() 方法是否返回正确的任务详情
- 测试 retryTask() 方法是否正确重置任务状态
- 测试 completeTask() 方法是否正确更新任务状态
- 测试 failTask() 方法是否正确记录错误信息

**测试用例示例**：
```java
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    
    @Mock
    private AsyncTaskMapper taskMapper;
    
    @InjectMocks
    private TaskServiceImpl taskService;
    
    @Test
    void testListTasksWithFilters() {
        Page<AsyncTask> page = new Page<>(1, 10);
        when(taskMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
            .thenReturn(page);
        
        Page<AsyncTask> result = taskService.listTasks("VECTORIZE", "PENDING", 1, 10);
        
        assertNotNull(result);
        verify(taskMapper).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
    }
    
    @Test
    void testRetryTask() {
        Long taskId = 1L;
        AsyncTask task = new AsyncTask();
        task.setId(taskId);
        task.setStatus("FAILED");
        
        when(taskMapper.selectById(taskId)).thenReturn(task);
        
        taskService.retryTask(taskId);
        
        assertEquals("PENDING", task.getStatus());
        assertNull(task.getErrorMessage());
        verify(taskMapper).updateById(task);
    }
    
    @Test
    void testCompleteTask() {
        Long taskId = 1L;
        AsyncTask task = new AsyncTask();
        task.setId(taskId);
        task.setStatus("PROCESSING");
        
        when(taskMapper.selectById(taskId)).thenReturn(task);
        
        taskService.completeTask(taskId);
        
        assertEquals("COMPLETED", task.getStatus());
        assertNotNull(task.getCompleteTime());
        verify(taskMapper).updateById(task);
    }
}
```

### 3.2 消费者测试

#### VectorizeConsumer 测试

**测试要点**：
- 测试消息反序列化是否正确
- 测试幂等性检查是否生效
- 测试向量化流程是否正确执行
- 测试 ES 入库逻辑是否正确
- 测试异常处理和 ACK 机制

**测试用例示例**：
```java
@ExtendWith(MockitoExtension.class)
class VectorizeConsumerTest {
    
    @Mock
    private ObjectMapper objectMapper;
    
    @Mock
    private EmbeddingService embeddingService;
    
    @Mock
    private ElasticsearchService elasticsearchService;
    
    @Mock
    private KnowledgeChunkMapper knowledgeChunkMapper;
    
    @Mock
    private AsyncTaskMapper taskMapper;
    
    @InjectMocks
    private VectorizeConsumer consumer;
    
    @Test
    void testHandleVectorizeTaskSuccess() throws Exception {
        String message = "{\"chunkId\":1,\"content\":\"test\"}";
        VectorizeTaskMessage taskMessage = createTaskMessage();
        List<Float> vector = Arrays.asList(0.1f, 0.2f);
        
        when(objectMapper.readValue(message, VectorizeTaskMessage.class))
            .thenReturn(taskMessage);
        when(embeddingService.getEmbedding("test")).thenReturn(vector);
        when(elasticsearchService.save(any(VectorDocument.class))).thenReturn("es-doc-id");
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        consumer.handleVectorizeTask(message, acknowledgment);
        
        verify(acknowledgment).acknowledge();
        verify(elasticsearchService).save(any(VectorDocument.class));
        verify(knowledgeChunkMapper).updateVectorId(eq(1L), eq("es-doc-id"));
    }
    
    @Test
    void testHandleVectorizeTaskIdempotent() throws Exception {
        String message = "{\"chunkId\":1,\"content\":\"test\"}";
        VectorizeTaskMessage taskMessage = createTaskMessage();
        
        when(objectMapper.readValue(message, VectorizeTaskMessage.class))
            .thenReturn(taskMessage);
        when(knowledgeChunkMapper.selectById(1L))
            .thenReturn(createChunkWithVectorId());
        
        Acknowledgment acknowledgment = mock(Acknowledgment.class);
        
        consumer.handleVectorizeTask(message, acknowledgment);
        
        verify(acknowledgment).acknowledge();
        verify(embeddingService, never()).getEmbedding(anyString());
    }
}
```

### 3.3 控制器测试

#### TaskController 测试

**测试要点**：
- 测试 listTasks() 接口是否正确返回分页数据
- 测试 getTaskDetail() 接口是否正确返回任务详情
- 测试 retryTask() 接口是否正确触发重试
- 测试参数校验是否生效

**测试用例示例**：
```java
@WebMvcTest(TaskController.class)
class TaskControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private TaskService taskService;
    
    @Test
    void testListTasks() throws Exception {
        Page<AsyncTask> page = new Page<>(1, 10);
        when(taskService.listTasks(any(), any(), anyInt(), anyInt())).thenReturn(page);
        
        mockMvc.perform(get("/api/tasks")
                .param("taskType", "VECTORIZE")
                .param("status", "PENDING")
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }
    
    @Test
    void testRetryTask() throws Exception {
        doNothing().when(taskService).retryTask(1L);
        
        mockMvc.perform(post("/api/tasks/1/retry"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }
}
```

## 4. 集成测试设计

### 4.1 Elasticsearch 集成测试

**测试要点**：
- 测试与 Elasticsearch 的真实交互
- 测试文档保存和查询功能
- 测试删除功能

**测试配置**：
```java
@SpringBootTest
@Testcontainers
class ElasticsearchServiceIntegrationTest {
    
    @Container
    static ElasticsearchContainer elasticsearch = new ElasticsearchContainer(
        DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.11.0")
    );
    
    @Autowired
    private ElasticsearchService elasticsearchService;
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.elasticsearch.uris", 
            () -> List.of(elasticsearch.getHttpHostAddress()));
    }
    
    @Test
    void testSaveAndSearch() {
        VectorDocument document = new VectorDocument();
        document.setChunkId(1L);
        document.setContent("test content");
        document.setVector(Arrays.asList(0.1f, 0.2f));
        
        String id = elasticsearchService.save(document);
        assertNotNull(id);
        
        // 验证可以通过查询找到
        elasticsearchService.deleteByChunkId(1L);
    }
}
```

### 4.2 Kafka 集成测试

**测试要点**：
- 测试消息发送和接收
- 测试消费者处理逻辑
- 测试手动 ACK 机制

**测试配置**：
```java
@SpringBootTest
@Testcontainers
class VectorizeConsumerIntegrationTest {
    
    @Container
    static KafkaContainer kafka = new KafkaContainer(
        DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
    );
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }
    
    @Test
    void testConsumeVectorizeMessage() throws InterruptedException {
        String message = "{\"chunkId\":1,\"kbId\":1,\"docId\":1,\"content\":\"test\"}";
        
        kafkaTemplate.send("vectorize_task", message);
        
        // 等待消费完成
        Thread.sleep(2000);
        
        // 验证任务已处理
        // 具体验证逻辑取决于业务实现
    }
}
```

### 4.3 数据库集成测试

**测试要点**：
- 测试 MyBatis-Plus Mapper 操作
- 测试事务管理
- 测试数据持久化

**测试配置**：
```java
@SpringBootTest
@Testcontainers
class TaskServiceIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("aetherkb_test")
        .withUsername("test")
        .withPassword("test");
    
    @Autowired
    private TaskService taskService;
    
    @Autowired
    private AsyncTaskMapper taskMapper;
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }
    
    @Test
    void testCreateAndQueryTask() {
        AsyncTask task = new AsyncTask();
        task.setTaskType("VECTORIZE");
        task.setStatus("PENDING");
        task.setChunkId(1L);
        
        taskMapper.insert(task);
        
        AsyncTask found = taskService.getTaskDetail(task.getId());
        assertNotNull(found);
        assertEquals("PENDING", found.getStatus());
    }
}
```

## 5. 测试执行

### 5.1 运行所有测试

```bash
mvn clean test
```

### 5.2 运行特定测试类

```bash
mvn test -Dtest=ElasticsearchServiceTest
```

### 5.3 运行集成测试

```bash
mvn verify -P integration-test
```

### 5.4 生成测试报告

```bash
mvn surefire-report:report
```

## 6. 测试最佳实践

### 6.1 测试命名规范

- 测试方法名应清晰描述测试场景
- 格式：`test[MethodName][Scenario][ExpectedResult]`
- 示例：`testSaveWithGeneratedId`、`testRetryTaskWhenFailed`

### 6.2 测试数据准备

- 使用工厂方法或 Builder 模式创建测试数据
- 避免硬编码测试数据
- 每个测试独立准备数据，避免相互影响

### 6.3 Mock 使用原则

- 只 Mock 外部依赖，不 Mock 被测对象
- 明确指定 Mock 的行为
- 验证关键方法的调用

### 6.4 断言规范

- 使用 AssertJ 提供流畅的断言语法
- 每个测试至少包含一个断言
- 断言信息要清晰明了

### 6.5 测试隔离

- 每个测试方法应该独立运行
- 使用 `@BeforeEach` 和 `@AfterEach` 清理测试环境
- 避免测试之间的状态依赖

## 7. 常见问题

### 7.1 Testcontainers 启动失败

**问题**：Docker 未启动或权限不足

**解决方案**：
- 确保 Docker Desktop 正在运行
- 检查 Docker 权限设置
- Windows 用户检查 WSL 2 配置

### 7.2 Elasticsearch 连接超时

**问题**：测试环境中 Elasticsearch 启动较慢

**解决方案**：
- 增加等待时间：`waitingFor(Wait.forHttp("/").forPort(9200))`
- 使用 `@Container` 静态字段共享容器实例

### 7.3 Kafka 消息消费延迟

**问题**：异步消费导致测试断言过早执行

**解决方案**：
- 使用 `CountDownLatch` 等待消费完成
- 增加适当的睡眠时间
- 使用轮询机制检查消费状态

## 8. 测试覆盖率目标

- **行覆盖率**：不低于 80%
- **分支覆盖率**：不低于 70%
- **方法覆盖率**：不低于 85%
- **核心业务逻辑**：100% 覆盖

## 9. 持续集成

### 9.1 CI 配置

在 `.github/workflows` 中添加测试步骤：

```yaml
- name: Run Tests
  run: mvn clean test
  
- name: Upload Test Results
  uses: actions/upload-artifact@v3
  with:
    name: test-results
    path: target/surefire-reports
```

### 9.2 质量门禁

- 所有测试必须通过才能合并代码
- 测试覆盖率不得低于设定阈值
- 禁止提交被忽略的测试

## 10. 参考资料

- JUnit 5 官方文档
- Mockito 官方文档
- Testcontainers 官方文档
- Spring Boot Testing 指南
- AssertJ 断言库文档

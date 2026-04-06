# Knowledge Service 单元测试与集成测试

## 1. 测试架构

### 1.1 测试分层

```
knowledge-service/src/test/java/
├── com/aetherkb/knowledgeservice/
│   ├── controller/          # Controller 层测试
│   │   ├── KnowledgeBaseControllerTest.java
│   │   └── DocumentControllerTest.java
│   ├── service/             # Service 层测试
│   │   ├── KnowledgeBaseServiceTest.java
│   │   └── DocumentServiceTest.java
│   ├── util/                # 工具类测试
│   │   ├── FileTypeUtilsTest.java
│   │   └── ChunkUtilsTest.java
│   ├── mq/                  # 消息队列测试
│   │   └── DocumentParseConsumerTest.java
│   └── KnowledgeServiceIntegrationTest.java  # 集成测试
```

### 1.2 测试注解说明

- @SpringBootTest：加载完整 Spring 上下文
- @WebMvcTest：仅加载 Web 层
- @MockBean：模拟 Bean
- @Testcontainers：启用 Testcontainers
- @Transactional：事务回滚

## 2. 单元测试设计

### 2.1 工具类测试

#### FileTypeUtilsTest

测试文件类型验证功能：

```java
class FileTypeUtilsTest {

    @Test
    void testIsAllowedType_PDF() {
        assertTrue(FileTypeUtils.isAllowedType("document.pdf"));
    }

    @Test
    void testIsAllowedType_DOCX() {
        assertTrue(FileTypeUtils.isAllowedType("document.docx"));
    }

    @Test
    void testIsAllowedType_Unsupported() {
        assertFalse(FileTypeUtils.isAllowedType("document.exe"));
    }

    @Test
    void testGenerateUniqueFileName() {
        String uniqueName = FileTypeUtils.generateUniqueFileName("test.pdf");
        assertTrue(uniqueName.endsWith(".pdf"));
        assertNotEquals("test.pdf", uniqueName);
    }
}
```

#### ChunkUtilsTest

测试文本切片功能：

```java
class ChunkUtilsTest {

    @Test
    void testSplitText_Normal() {
        String text = "这是第一段。这是第二段。这是第三段。";
        List<String> chunks = ChunkUtils.splitText(text, 10, 2);
        
        assertNotNull(chunks);
        assertFalse(chunks.isEmpty());
    }

    @Test
    void testSplitText_Empty() {
        List<String> chunks = ChunkUtils.splitText("");
        assertTrue(chunks.isEmpty());
    }

    @Test
    void testSplitText_BoundaryAtPeriod() {
        String text = "第一句。第二句。第三句。";
        List<String> chunks = ChunkUtils.splitText(text, 8, 2);
        
        // 应该在句号处切割
        for (String chunk : chunks) {
            assertFalse(chunk.isEmpty());
        }
    }
}
```

### 2.2 Service 层测试

#### KnowledgeBaseServiceTest

测试知识库管理逻辑：

```java
@ExtendWith(MockitoExtension.class)
class KnowledgeBaseServiceTest {

    @Mock
    private KnowledgeBaseMapper knowledgeBaseMapper;

    @InjectMocks
    private KnowledgeBaseServiceImpl knowledgeBaseService;

    @Test
    void testCreateKnowledgeBase_Success() {
        CreateKBRequest request = new CreateKBRequest();
        request.setName("测试知识库");
        request.setDescription("测试描述");
        request.setVisibility(1);

        Long userId = 1L;

        when(knowledgeBaseMapper.insert(any(KnowledgeBase.class)))
            .thenAnswer(invocation -> {
                KnowledgeBase kb = invocation.getArgument(0);
                kb.setId(1L);
                return 1;
            });

        Long kbId = knowledgeBaseService.createKnowledgeBase(request, userId);

        assertNotNull(kbId);
        verify(knowledgeBaseMapper, times(1)).insert(any(KnowledgeBase.class));
    }

    @Test
    void testDeleteKnowledgeBase_NotOwner() {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setId(1L);
        kb.setOwnerId(2L);

        when(knowledgeBaseMapper.selectById(1L)).thenReturn(kb);

        assertThrows(BusinessException.class, () -> {
            knowledgeBaseService.deleteKnowledgeBase(1L, 1L);
        });
    }
}
```

## 3. 集成测试设计

### 3.1 数据库集成测试

使用 Testcontainers 启动 MySQL：

```java
@SpringBootTest
@Testcontainers
@Sql(scripts = "/schema.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class KnowledgeServiceIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("aetherkb_test")
            .withUsername("root")
            .withPassword("root123");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private KnowledgeBaseMapper knowledgeBaseMapper;

    @Test
    @Transactional
    void testCreateAndQueryKnowledgeBase() {
        // 创建知识库
        CreateKBRequest request = new CreateKBRequest();
        request.setName("测试知识库");
        request.setVisibility(1);

        Long kbId = knowledgeBaseService.createKnowledgeBase(request, 1L);

        // 查询验证
        KnowledgeBase kb = knowledgeBaseMapper.selectById(kbId);
        assertNotNull(kb);
        assertEquals("测试知识库", kb.getName());
        assertEquals(1, kb.getVisibility());
    }
}
```

### 3.2 MinIO 集成测试

使用 Testcontainers 启动 MinIO：

```java
@SpringBootTest
@Testcontainers
class MinioIntegrationTest {

    @Container
    static GenericContainer<?> minio = new GenericContainer<>("minio/minio:latest")
            .withCommand("server /data")
            .withExposedPorts(9000)
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin");

    @DynamicPropertySource
    static void configureMinio(DynamicPropertyRegistry registry) {
        String endpoint = "http://" + minio.getHost() + ":" + minio.getMappedPort(9000);
        registry.add("minio.endpoint", () -> endpoint);
    }

    @Autowired
    private MinioClient minioClient;

    @Test
    void testUploadAndDownloadFile() throws Exception {
        String bucketName = "test-bucket";
        String objectName = "test-file.txt";
        String content = "Hello, World!";

        // 创建 Bucket
        minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());

        // 上传文件
        try (InputStream stream = new ByteArrayInputStream(content.getBytes())) {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(stream, content.length(), -1)
                    .build()
            );
        }

        // 下载验证
        try (InputStream stream = minioClient.getObject(
                GetObjectArgs.builder().bucket(bucketName).object(objectName).build())) {
            String downloaded = new String(stream.readAllBytes());
            assertEquals(content, downloaded);
        }
    }
}
```

### 3.3 RabbitMQ 集成测试

测试消息发送和消费：

```java
@SpringBootTest
@Testcontainers
class RabbitMQIntegrationTest {

    @Container
    static GenericContainer<?> rabbitmq = new GenericContainer<>("rabbitmq:3-management")
            .withExposedPorts(5672, 15672);

    @DynamicPropertySource
    static void configureRabbitMQ(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitmq::getHost);
        registry.add("spring.rabbitmq.port", () -> rabbitmq.getMappedPort(5672));
    }

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Test
    void testSendAndReceiveMessage() {
        String message = "test-message";
        
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.DOC_EXCHANGE,
            RabbitMQConfig.DOC_PARSE_ROUTING_KEY,
            message
        );

        String received = (String) rabbitTemplate.receiveAndConvert(
            RabbitMQConfig.DOC_PARSE_QUEUE, 5000
        );

        assertEquals(message, received);
    }
}
```

### 3.4 Controller 集成测试

使用 MockMvc 测试 REST API：

```java
@WebMvcTest(KnowledgeBaseController.class)
class KnowledgeBaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KnowledgeBaseService knowledgeBaseService;

    @Test
    void testCreateKnowledgeBase() throws Exception {
        CreateKBRequest request = new CreateKBRequest();
        request.setName("测试知识库");

        when(knowledgeBaseService.createKnowledgeBase(any(), eq(1L)))
            .thenReturn(1L);

        mockMvc.perform(post("/api/knowledge/base/create")
                .header("X-User-Id", 1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(1));
    }

    @Test
    void testListKnowledgeBases() throws Exception {
        List<KnowledgeBaseVO> list = Arrays.asList(
            createMockVO(1L, "知识库1"),
            createMockVO(2L, "知识库2")
        );

        when(knowledgeBaseService.listKnowledgeBases(eq(1L), anyBoolean()))
            .thenReturn(list);

        mockMvc.perform(get("/api/knowledge/base/list")
                .header("X-User-Id", 1)
                .param("publicOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
```

## 4. 异步流程测试

### 4.1 文档解析流程测试

测试完整的异步处理流程：

```java
@SpringBootTest
@Testcontainers
class DocumentParseFlowTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("aetherkb_test")
            .withUsername("root")
            .withPassword("root123");

    @Container
    static GenericContainer<?> minio = new GenericContainer<>("minio/minio:latest")
            .withCommand("server /data")
            .withExposedPorts(9000)
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin");

    @Container
    static GenericContainer<?> rabbitmq = new GenericContainer<>("rabbitmq:3-management")
            .withExposedPorts(5672);

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        
        String minioEndpoint = "http://" + minio.getHost() + ":" + minio.getMappedPort(9000);
        registry.add("minio.endpoint", () -> minioEndpoint);
        
        registry.add("spring.rabbitmq.host", rabbitmq::getHost);
        registry.add("spring.rabbitmq.port", () -> rabbitmq.getMappedPort(5672));
    }

    @Autowired
    private DocumentService documentService;

    @Autowired
    private DocumentMapper documentMapper;

    @Test
    void testDocumentUploadAndParse() throws Exception {
        // 1. 创建知识库
        Long kbId = createTestKnowledgeBase();

        // 2. 上传文档
        MockMultipartFile file = new MockMultipartFile(
            "file", "test.txt", "text/plain", "测试内容".getBytes()
        );

        Long docId = documentService.uploadDocument(kbId, file, 1L);

        // 3. 验证初始状态
        Document doc = documentMapper.selectById(docId);
        assertEquals("PENDING", doc.getStatus());

        // 4. 等待异步解析完成（最多等待 10 秒）
        Awaitility.await()
            .atMost(10, TimeUnit.SECONDS)
            .pollInterval(500, TimeUnit.MILLISECONDS)
            .until(() -> {
                Document d = documentMapper.selectById(docId);
                return "COMPLETED".equals(d.getStatus()) || "FAILED".equals(d.getStatus());
            });

        // 5. 验证最终状态
        Document finalDoc = documentMapper.selectById(docId);
        assertEquals("COMPLETED", finalDoc.getStatus());
        assertTrue(finalDoc.getChunkCount() > 0);
    }
}
```

## 5. 异常场景测试

### 5.1 权限校验测试

```java
@Test
void testAccessDenied_ForPrivateKnowledgeBase() {
    // 用户 A 创建私有知识库
    Long kbId = knowledgeBaseService.createKnowledgeBase(
        createRequest("私有库", 0), 1L
    );

    // 用户 B 尝试访问
    assertThrows(BusinessException.class, () -> {
        knowledgeBaseService.getKnowledgeBaseDetail(kbId, 2L);
    });
}
```

### 5.2 文件类型验证测试

```java
@Test
void testUploadUnsupportedFileType() {
    MockMultipartFile file = new MockMultipartFile(
        "file", "test.exe", "application/octet-stream", "data".getBytes()
    );

    assertThrows(BusinessException.class, () -> {
        documentService.uploadDocument(1L, file, 1L);
    });
}
```

### 5.3 并发测试

```java
@Test
void testConcurrentDocumentUpload() throws Exception {
    Long kbId = createTestKnowledgeBase();
    
    int threadCount = 10;
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    CountDownLatch latch = new CountDownLatch(threadCount);

    for (int i = 0; i < threadCount; i++) {
        final int index = i;
        executor.submit(() -> {
            try {
                MockMultipartFile file = new MockMultipartFile(
                    "file", "test" + index + ".txt", 
                    "text/plain", ("内容" + index).getBytes()
                );
                documentService.uploadDocument(kbId, file, 1L);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                latch.countDown();
            }
        });
    }

    latch.await(30, TimeUnit.SECONDS);
    executor.shutdown();

    // 验证所有文档都已上传
    List<DocumentVO> docs = documentService.listDocuments(kbId, 1L);
    assertEquals(threadCount, docs.size());
}
```

## 6. 性能测试

### 6.1 批量上传测试

```java
@Test
void testBatchUploadPerformance() {
    Long kbId = createTestKnowledgeBase();
    
    long startTime = System.currentTimeMillis();
    
    for (int i = 0; i < 100; i++) {
        MockMultipartFile file = new MockMultipartFile(
            "file", "doc" + i + ".txt",
            "text/plain", ("文档内容" + i).getBytes()
        );
        documentService.uploadDocument(kbId, file, 1L);
    }
    
    long endTime = System.currentTimeMillis();
    long duration = endTime - startTime;
    
    System.out.println("批量上传 100 个文档耗时: " + duration + "ms");
    assertTrue(duration < 30000, "批量上传应在 30 秒内完成");
}
```

## 7. 测试最佳实践

### 7.1 命名规范

- 测试类名：被测试类名 + Test
- 测试方法名：test + 方法名 + _ + 场景
- 例如：testCreateKnowledgeBase_Success

### 7.2 AAA 模式

每个测试方法遵循 Arrange-Act-Assert 模式：

```java
@Test
void testExample() {
    // Arrange - 准备测试数据
    CreateKBRequest request = new CreateKBRequest();
    request.setName("测试");

    // Act - 执行被测方法
    Long kbId = knowledgeBaseService.createKnowledgeBase(request, 1L);

    // Assert - 验证结果
    assertNotNull(kbId);
}
```

### 7.3 测试隔离

- 每个测试方法独立运行
- 使用 @Transactional 自动回滚
- 避免测试间的数据依赖

### 7.4 断言明确

- 使用具体的断言消息
- 验证关键业务逻辑
- 不要过度断言

## 8. 测试覆盖率分析

使用 JaCoCo 生成覆盖率报告：

```bash
mvn clean test jacoco:report -pl knowledge-service
```

查看报告：

```
knowledge-service/target/site/jacoco/index.html
```

目标覆盖率：

- 行覆盖率：大于等于 80%
- 分支覆盖率：大于等于 70%
- 方法覆盖率：大于等于 85%

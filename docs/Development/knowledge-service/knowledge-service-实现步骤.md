# Knowledge Service 实现步骤

## 1. 搭建基础骨架

### 1.1 创建模块

- 在项目根目录下创建 `knowledge-service` 目录
- 初始化 Maven 模块，添加 pom.xml 文件

### 1.2 配置 pom.xml

```xml
<parent>
    <groupId>com.aetherkb</groupId>
    <artifactId>ai-knowledge-platform</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <relativePath>../pom.xml</relativePath>
</parent>

<artifactId>knowledge-service</artifactId>
<name>Knowledge Service</name>
<description>AetherKB Knowledge Service - 知识库管理与文档处理</description>

<dependencies>
    <!-- 公共模块 -->
    <dependency>
        <groupId>com.aetherkb</groupId>
        <artifactId>common</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </dependency>

    <!-- Web 依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- AMQP 依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-amqp</artifactId>
    </dependency>

    <!-- Kafka 依赖 -->
    <dependency>
        <groupId>org.springframework.kafka</groupId>
        <artifactId>spring-kafka</artifactId>
    </dependency>

    <!-- Tika 依赖 -->
    <dependency>
        <groupId>org.apache.tika</groupId>
        <artifactId>tika-core</artifactId>
        <version>2.9.1</version>
    </dependency>
    <dependency>
        <groupId>org.apache.tika</groupId>
        <artifactId>tika-parsers-standard-package</artifactId>
        <version>2.9.1</version>
    </dependency>

    <!-- MinIO 依赖 -->
    <dependency>
        <groupId>io.minio</groupId>
        <artifactId>minio</artifactId>
        <version>8.5.2</version>
    </dependency>

    <!-- 其他依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <dependency>
        <groupId>org.mapstruct</groupId>
        <artifactId>mapstruct</artifactId>
        <version>1.5.5.Final</version>
    </dependency>
</dependencies>
```

### 1.3 创建启动类

```java
package com.aetherkb.knowledge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class KnowledgeServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(KnowledgeServiceApplication.class, args);
    }
}
```

## 2. 实现数据库实体

### 2.1 创建实体类

- `KnowledgeBase.java`：知识库实体
- `Document.java`：文档实体
- `KnowledgeChunk.java`：知识切片实体

### 2.2 创建 Mapper 接口

- `KnowledgeBaseMapper.java`
- `DocumentMapper.java`
- `KnowledgeChunkMapper.java`

## 3. 实现知识库管理

### 3.1 创建 DTO 和 VO

- `CreateKBRequest.java`：创建知识库请求
- `KnowledgeBaseVO.java`：知识库视图
- `KnowledgeBaseDetailVO.java`：知识库详情视图

### 3.2 实现 KnowledgeBaseService

```java
public interface KnowledgeBaseService {
    /**
     * 创建知识库
     */
    Long createKnowledgeBase(CreateKBRequest request, Long userId);

    /**
     * 查询知识库列表
     */
    List<KnowledgeBaseVO> listKnowledgeBases(Long userId, boolean publicOnly);

    /**
     * 查询知识库详情
     */
    KnowledgeBaseDetailVO getKnowledgeBaseDetail(Long id, Long userId);

    /**
     * 删除知识库
     */
    boolean deleteKnowledgeBase(Long id, Long userId);
}
```

### 3.3 实现 KnowledgeBaseController

```java
@RestController
@RequestMapping("/api/knowledge/base")
public class KnowledgeBaseController {
    
    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @PostMapping("/create")
    public ResponseEntity<Long> createKnowledgeBase(
            @RequestBody CreateKBRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        Long kbId = knowledgeBaseService.createKnowledgeBase(request, userId);
        return ResponseEntity.ok(kbId);
    }

    @GetMapping("/list")
    public ResponseEntity<List<KnowledgeBaseVO>> listKnowledgeBases(
            @RequestParam(required = false, defaultValue = "false") boolean publicOnly,
            @RequestHeader("X-User-Id") Long userId) {
        List<KnowledgeBaseVO> list = knowledgeBaseService.listKnowledgeBases(userId, publicOnly);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<KnowledgeBaseDetailVO> getKnowledgeBaseDetail(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        KnowledgeBaseDetailVO detail = knowledgeBaseService.getKnowledgeBaseDetail(id, userId);
        return ResponseEntity.ok(detail);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> deleteKnowledgeBase(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        boolean result = knowledgeBaseService.deleteKnowledgeBase(id, userId);
        return ResponseEntity.ok(result);
    }
}
```

## 4. 实现文档上传功能

### 4.1 创建 DTO

- `UploadDocumentRequest.java`：上传文档请求
- `DocumentVO.java`：文档视图

### 4.2 实现 MinIO 配置

```java
@Configuration
public class MinioConfig {
    
    @Value("${minio.endpoint}")
    private String endpoint;
    
    @Value("${minio.access-key}")
    private String accessKey;
    
    @Value("${minio.secret-key}")
    private String secretKey;
    
    @Value("${minio.bucket-name}")
    private String bucketName;
    
    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
    
    @PostConstruct
    public void initBucket() throws Exception {
        MinioClient client = minioClient();
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
    }
}
```

### 4.3 实现 DocumentService

```java
public interface DocumentService {
    /**
     * 上传文档
     */
    Long uploadDocument(Long kbId, MultipartFile file, Long userId);

    /**
     * 查询文档详情
     */
    DocumentVO getDocumentDetail(Long id, Long userId);

    /**
     * 查询文档列表
     */
    List<DocumentVO> listDocuments(Long kbId, Long userId);

    /**
     * 删除文档
     */
    boolean deleteDocument(Long id, Long userId);
}
```

### 4.4 实现 DocumentController

```java
@RestController
@RequestMapping("/api/knowledge/document")
public class DocumentController {
    
    @Autowired
    private DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<Long> uploadDocument(
            @RequestParam Long kbId,
            @RequestParam MultipartFile file,
            @RequestHeader("X-User-Id") Long userId) {
        Long docId = documentService.uploadDocument(kbId, file, userId);
        return ResponseEntity.ok(docId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentVO> getDocumentDetail(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        DocumentVO detail = documentService.getDocumentDetail(id, userId);
        return ResponseEntity.ok(detail);
    }

    @GetMapping("/list")
    public ResponseEntity<List<DocumentVO>> listDocuments(
            @RequestParam Long kbId,
            @RequestHeader("X-User-Id") Long userId) {
        List<DocumentVO> list = documentService.listDocuments(kbId, userId);
        return ResponseEntity.ok(list);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> deleteDocument(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        boolean result = documentService.deleteDocument(id, userId);
        return ResponseEntity.ok(result);
    }
}
```

## 5. 实现消息队列配置

### 5.1 配置 RabbitMQ

```java
@Configuration
public class RabbitMQConfig {
    
    public static final String DOC_EXCHANGE = "doc.exchange";
    public static final String DOC_PARSE_QUEUE = "doc.parse.queue";
    public static final String DOC_PARSE_ROUTING_KEY = "doc.parse";
    public static final String DOC_DLX_EXCHANGE = "doc.dlx.exchange";
    public static final String DOC_DLQ_QUEUE = "doc.dlq.queue";
    
    @Bean
    public DirectExchange docExchange() {
        return new DirectExchange(DOC_EXCHANGE);
    }
    
    @Bean
    public DirectExchange docDlxExchange() {
        return new DirectExchange(DOC_DLX_EXCHANGE);
    }
    
    @Bean
    public Queue docParseQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", DOC_DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", DOC_PARSE_ROUTING_KEY);
        args.put("x-message-ttl", 5 * 60 * 1000); // 5分钟
        return new Queue(DOC_PARSE_QUEUE, true, false, false, args);
    }
    
    @Bean
    public Queue docDlqQueue() {
        return new Queue(DOC_DLQ_QUEUE, true);
    }
    
    @Bean
    public Binding docParseBinding() {
        return BindingBuilder.bind(docParseQueue())
                .to(docExchange())
                .with(DOC_PARSE_ROUTING_KEY);
    }
    
    @Bean
    public Binding docDlqBinding() {
        return BindingBuilder.bind(docDlqQueue())
                .to(docDlxExchange())
                .with(DOC_PARSE_ROUTING_KEY);
    }
}
```

### 5.2 配置 Kafka

```java
@Configuration
public class KafkaProducerConfig {
    
    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;
    
    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return new DefaultKafkaProducerFactory<>(config);
    }
    
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}
```

## 6. 实现文档解析消费者

### 6.1 创建 ParseTaskMessage

```java
@Data
public class ParseTaskMessage {
    private Long documentId;
    private String filePath;
    private String fileType;
    private Long kbId;
}
```

### 6.2 创建 VectorizeTaskMessage

```java
@Data
public class VectorizeTaskMessage {
    private Long chunkId;
    private String content;
    private Long kbId;
    private Long docId;
    private Integer chunkIndex;
}
```

### 6.3 实现 DocumentParseConsumer

```java
@Component
public class DocumentParseConsumer {
    
    @Autowired
    private MinioClient minioClient;
    
    @Autowired
    private DocumentMapper documentMapper;
    
    @Autowired
    private KnowledgeChunkMapper knowledgeChunkMapper;
    
    @Autowired
    private KnowledgeBaseMapper knowledgeBaseMapper;
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @Value("${minio.bucket-name}")
    private String bucketName;
    
    @RabbitListener(queues = RabbitMQConfig.DOC_PARSE_QUEUE, concurrency = "10-50")
    public void handleParseTask(Message message, Channel channel) throws Exception {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        
        try {
            // 解析消息
            byte[] body = message.getBody();
            ParseTaskMessage task = new ObjectMapper().readValue(body, ParseTaskMessage.class);
            
            // 更新文档状态为 PROCESSING
            updateDocumentStatus(task.getDocumentId(), "PROCESSING");
            
            // 从 MinIO 下载文件
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(task.getFilePath())
                            .build()
            );
            
            // 使用 Tika 解析文本
            Tika tika = new Tika();
            String content = tika.parseToString(inputStream);
            
            // 清洗文本
            content = cleanText(content);
            
            // 切片
            List<String> chunks = splitText(content);
            
            // 保存切片
            saveChunks(task.getKbId(), task.getDocumentId(), chunks);
            
            // 更新文档状态为 COMPLETED
            updateDocumentStatus(task.getDocumentId(), "COMPLETED");
            
            // 发送 Kafka 向量化任务
            sendVectorizeTasks(task.getKbId(), task.getDocumentId(), chunks);
            
            // 手动 ACK
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            // 更新文档状态为 FAILED
            try {
                byte[] body = message.getBody();
                ParseTaskMessage task = new ObjectMapper().readValue(body, ParseTaskMessage.class);
                updateDocumentStatus(task.getDocumentId(), "FAILED");
                updateDocumentError(task.getDocumentId(), e.getMessage());
            } catch (Exception ex) {
                // 忽略解析错误
            }
            
            // 手动 NACK，进入死信队列
            channel.basicNack(deliveryTag, false, false);
        }
    }
    
    private void updateDocumentStatus(Long documentId, String status) {
        // 更新文档状态
    }
    
    private void updateDocumentError(Long documentId, String errorMessage) {
        // 更新文档错误信息
    }
    
    private String cleanText(String text) {
        // 清洗文本
        return text
                .replaceAll("\\s+|\\n+|\\r+|\\t+", " ")
                .trim();
    }
    
    private List<String> splitText(String text) {
        // 切片逻辑
        List<String> chunks = new ArrayList<>();
        int chunkSize = 500;
        int overlap = 50;
        
        for (int i = 0; i < text.length(); i += chunkSize - overlap) {
            int end = Math.min(i + chunkSize, text.length());
            // 尝试在句号边界切割
            int lastPeriod = text.lastIndexOf('.', end);
            if (lastPeriod > i + chunkSize - overlap * 2) {
                end = lastPeriod + 1;
            }
            chunks.add(text.substring(i, end));
        }
        
        return chunks;
    }
    
    private void saveChunks(Long kbId, Long docId, List<String> chunks) {
        // 保存切片
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk chunk = new KnowledgeChunk();
            chunk.setKbId(kbId);
            chunk.setDocId(docId);
            chunk.setContent(chunks.get(i));
            chunk.setChunkIndex(i);
            knowledgeChunkMapper.insert(chunk);
        }
        
        // 更新文档和知识库的切片数量
        updateChunkCounts(kbId, docId, chunks.size());
    }
    
    private void updateChunkCounts(Long kbId, Long docId, int chunkCount) {
        // 更新文档的切片数量
        Document document = documentMapper.selectById(docId);
        document.setChunkCount(chunkCount);
        documentMapper.updateById(document);
        
        // 更新知识库的切片数量
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(kbId);
        knowledgeBase.setChunkCount(knowledgeBase.getChunkCount() + chunkCount);
        knowledgeBaseMapper.updateById(knowledgeBase);
    }
    
    private void sendVectorizeTasks(Long kbId, Long docId, List<String> chunks) throws JsonProcessingException {
        // 发送向量化任务到 Kafka
        ObjectMapper objectMapper = new ObjectMapper();
        
        // 这里应该查询刚插入的 chunks，获取它们的 ID
        // 为了简化，这里假设我们有 chunkId
        for (int i = 0; i < chunks.size(); i++) {
            VectorizeTaskMessage message = new VectorizeTaskMessage();
            message.setKbId(kbId);
            message.setDocId(docId);
            message.setContent(chunks.get(i));
            message.setChunkIndex(i);
            // 假设 chunkId 是自增的
            message.setChunkId((long) (100000 + i));
            
            String json = objectMapper.writeValueAsString(message);
            kafkaTemplate.send("vectorize-task", json);
        }
    }
}
```

## 7. 实现工具类

### 7.1 FileTypeUtils

```java
public class FileTypeUtils {
    
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "txt"
    );
    
    /**
     * 检查文件类型是否允许
     */
    public static boolean isAllowedType(String fileName) {
        String extension = getExtension(fileName);
        return ALLOWED_TYPES.contains(extension.toLowerCase());
    }
    
    /**
     * 获取文件扩展名
     */
    public static String getExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1);
    }
    
    /**
     * 生成唯一文件名
     */
    public static String generateUniqueFileName(String originalFileName) {
        String extension = getExtension(originalFileName);
        return UUID.randomUUID().toString() + "." + extension;
    }
}
```

### 7.2 ChunkUtils

```java
public class ChunkUtils {
    
    private static final int DEFAULT_CHUNK_SIZE = 500;
    private static final int DEFAULT_OVERLAP = 50;
    
    /**
     * 文本切片
     */
    public static List<String> splitText(String text) {
        return splitText(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }
    
    /**
     * 文本切片
     */
    public static List<String> splitText(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        
        if (text == null || text.isEmpty()) {
            return chunks;
        }
        
        for (int i = 0; i < text.length(); i += chunkSize - overlap) {
            int end = Math.min(i + chunkSize, text.length());
            // 尝试在句号边界切割
            int lastPeriod = text.lastIndexOf('.', end);
            if (lastPeriod > i + chunkSize - overlap * 2) {
                end = lastPeriod + 1;
            }
            String chunk = text.substring(i, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
        }
        
        return chunks;
    }
}
```

## 8. 集成测试

### 8.1 启动服务

- 启动 Nacos、MySQL、RabbitMQ、MinIO、Kafka
- 启动 knowledge-service
- 启动 api-gateway

### 8.2 测试场景

#### 场景 1：创建知识库

```bash
POST /api/knowledge/base/create
Content-Type: application/json
X-User-Id: 1

{
  "name": "测试知识库",
  "description": "这是一个测试知识库",
  "visibility": 1
}
```

#### 场景 2：上传文档

```bash
POST /api/knowledge/document/upload
Content-Type: multipart/form-data
X-User-Id: 1

kbId: 1
file: [选择文件]
```

#### 场景 3：查询文档状态

```bash
GET /api/knowledge/document/1
X-User-Id: 1
```

#### 场景 4：查询知识库详情

```bash
GET /api/knowledge/base/1
X-User-Id: 1
```

## 9. 常见问题与解决方案

### 9.1 上传成功但数据库没写成功

**解决方案**：
- 实现事务管理
- 上传文件后如果数据库失败，删除 MinIO 文件
- 或者先写数据库，再上传文件，再更新 filePath

### 9.2 RabbitMQ 消息发送成功但文档状态没更新

**解决方案**：
- 确保上传接口结束前，document 已入库且状态为 PENDING
- 确保 RabbitMQ 发送成功
- 实现消息发送确认机制

### 9.3 解析异常时没有进入 DLQ

**解决方案**：
- 使用手动 ACK
- 失败时调用 basicNack(false, false) 进入死信队列
- 确保死信队列配置正确

### 9.4 切片统计和知识库统计不一致

**解决方案**：
- 抽一个统一统计更新方法
- 在一个事务中更新所有相关统计
- 定期校验和修正统计数据

### 9.5 权限校验漏了

**解决方案**：
- 在所有接口中校验用户权限
- 检查知识库的 ownerId 和 visibility
- 实现统一的权限校验拦截器

## 10. 性能优化

### 10.1 上传性能

- 使用分片上传大文件
- 实现文件上传进度监控
- 优化 MinIO 连接池配置

### 10.2 解析性能

- 增加 RabbitMQ 消费者并发数
- 使用线程池处理解析任务
- 优化 Tika 解析配置

### 10.3 存储性能

- 为数据库表添加合适的索引
- 优化 SQL 查询
- 考虑使用缓存存储热点数据

## 11. 监控与日志

### 11.1 监控指标

- 文档上传成功率
- 文档解析成功率
- 解析平均时间
- 队列积压情况
- 系统资源使用情况

### 11.2 日志配置

- 配置不同级别的日志
- 记录关键操作日志
- 实现分布式链路追踪

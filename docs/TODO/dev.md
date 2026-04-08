`conversation-service` 完成之后，**后面不再是继续堆新的核心业务模块**，而是进入项目的 **系统收口阶段**。最优先的事情是：

> **把 chat-service 里临时的本地会话逻辑彻底切到 conversation-service，上线真正的服务边界；然后做网关接入、全链路联调、测试补齐、监控与部署。**

这是因为 `conversation-service` 的定位本来就是从 `chat-service` 中剥离出来，专门负责会话和消息管理；而 `chat-service` 只负责 RAG 检索、Prompt 构建和答案生成。文档里也明确写了：`chat-service` 通过调用 `conversation-service` 获取上下文、保存消息，二者配合完成完整对话链路。

下面我直接给你一份 **conversation-service 完成后的详细开发文档**。

---

# 一、下一阶段总目标

你现在要做的不是“再开发一个新服务”，而是完成下面 5 件事：

1. **chat-service 与 conversation-service 解耦集成**
2. **api-gateway 接入 conversation-service 路由与统一鉴权**
3. **全链路联调：上传文档 → 向量化 → 问答 → 会话落库**
4. **测试体系补齐：单测 / 集成 / 端到端 / 压测**
5. **部署与观测：Docker / K8s / Actuator / 日志 / 监控**

这些方向在 `conversation-service` 的配置与集成、测试指南、架构设计里都已经给出清晰路径了。

---

# 二、第一优先级：改造 chat-service，正式接入 conversation-service

这是你当前最该做的事。

## 2.1 目标

把 `chat-service` 中原来本地处理会话的部分，替换成通过 Feign 调用 `conversation-service`。`conversation-service` 文档已经给出了完整的 Feign 集成方案，包括：

* `@EnableFeignClients`
* `ConversationClient`
* `createConversation`
* `getContext`
* `saveMessage`

并且明确展示了 `chat-service` 中如何调用这些接口。

## 2.2 你要做的改造

### 第一步：在 chat-service 启用 Feign

启动类加：

```java
@EnableFeignClients
```

这是 conversation-service 集成文档中已经明确给出的步骤。

### 第二步：新增 ConversationClient

在 `chat-service` 中定义 Feign 接口：

* `POST /api/conversation/create`
* `GET /api/conversation/{id}/context`
* `POST /api/conversation/{id}/message`

这些接口的签名和字段结构，conversation-service 文档里已经给了标准示例。

### 第三步：抽象 ConversationManager

不要让 `chat-service` 业务代码直接到处调 Feign。
建议在 `chat-service` 中抽一层：

```java
public interface ConversationManager {
    Long getOrCreateConversation(...);
    List<ContextVO> getContext(...);
    void saveUserMessage(...);
    void saveAssistantMessage(...);
}
```

然后做一个 `RemoteConversationManager`，内部调用 `ConversationClient`。
这样做的好处是：以后你要做 fallback、本地降级、批量优化，改动面会很小。这个方向和此前 `chat-service` 文档中“逐步把会话逻辑剥离出去”的演进策略是一致的。

### 第四步：改写 ChatService 主流程

新的 `chat-service` 主流程应该变成：

```text
用户提问
-> 如果 conversationId 为空，则远程创建会话
-> 远程获取最近上下文
-> 执行 Retrieval + Prompt + LLM
-> 远程保存 user 消息
-> 远程保存 assistant 消息
-> 返回答案与 citations
```

这个流程和 `conversation-service` 的职责边界完全一致，也符合模块概述中定义的职责分工。

---

# 三、第二优先级：接入 API Gateway

`conversation-service` 完成后，必须把它挂到网关，不然整个系统入口还是割裂的。

## 3.1 增加网关路由

在 `api-gateway` 中新增：

```yaml
- id: conversation-service
  uri: lb://conversation-service
  predicates:
    - Path=/api/conversation/**
```

conversation-service 的配置与集成文档已经明确给出这条路由配置，还建议加限流过滤器。

## 3.2 保持统一鉴权方式

你的网关已经实现了统一认证，所以这里要继续沿用：

* 网关解析 JWT
* 透传 `X-User-Id`
* `conversation-service` 从 header 中拿 userId

这一点非常重要，因为 `conversation-service` 的权限核心就是“**所有查询都必须基于 userId 做所有权校验**”。开发坑点文档也把“越权访问”列为高风险问题，要求 Controller 和 Service 双层校验。

## 3.3 验证接口路径

通过 gateway 访问：

* `POST /api/conversation/create`
* `GET /api/conversation/list`
* `GET /api/conversation/{id}/messages`
* `POST /api/conversation/{id}/message`
* `DELETE /api/conversation/{id}`

conversation-service 已经定义了这些 REST 接口。

---

# 四、第三优先级：做全链路联调

这是你项目真正从“模块完成”走向“系统完成”的关键。

## 4.1 全链路目标

你要验证这条完整链路：

```text
用户上传文档
-> knowledge-service 解析切片
-> task-service 向量化并写 ES
-> chat-service 检索并生成答案
-> conversation-service 保存消息与上下文
```

conversation-service 的系统上下文图已经明确标出：
客户端 → Gateway → ChatService / ConversationService；而 ChatService 再调用 ConversationService，ConversationService 落 MySQL 和 Redis。

## 4.2 联调顺序建议

### 阶段 1：conversation-service 自测

先单独验证：

* 创建会话
* 保存消息
* 查询历史
* 查询上下文
* 删除会话

### 阶段 2：chat-service + conversation-service 联调

验证：

* 首次提问时自动创建 conversation
* user 消息成功保存
* assistant 消息成功保存
* 多轮提问能正确取上下文

### 阶段 3：全项目联调

验证：

* 新上传文档能被问到
* 回答能带 citations
* 消息历史能落库
* 第二轮问题能用到第一轮上下文

---

# 五、第四优先级：测试体系补齐

你现在已经不是“功能开发阶段”，而是“收口阶段”，测试必须补齐。

## 5.1 conversation-service 自己的测试

conversation-service 的测试指南已经给了很完整的方案，覆盖：

* 单元测试：ConversationService / MessageService / ContextService
* 集成测试：MySQL + Redis + Testcontainers
* Controller 测试
* 端到端测试
* 并发性能测试

并且给出了覆盖率目标：行覆盖率 >= 80%，分支覆盖率 >= 70%。

### 建议你最先补的测试

1. 创建会话成功
2. 保存消息后会话元数据同步更新
3. 获取上下文时 Redis 命中 / miss 两个分支
4. 越权访问会被拒绝
5. 删除会话后状态为逻辑删除

这些也是开发坑点文档最强调的地方：消息保存与会话更新一致性、权限校验、缓存一致性、逻辑删除。

## 5.2 chat-service 的回归测试

你前面上传的 chat-service 测试文档已经非常完整，覆盖：

* RetrievalService
* LlmService
* ChatService
* ChatController
* 流式接口
* 多轮对话集成测试
* Testcontainers 环境
* 覆盖率目标

conversation-service 接入后，你要把原本依赖本地会话逻辑的测试，改造成依赖远程 `conversation-service` 或 Mock `ConversationClient` 的版本。

## 5.3 全链路 E2E 测试

你后面必须至少补 3 个端到端用例：

### 用例 1：首次问答

* 上传文档
* 提问
* 返回 answer + citations
* 自动创建会话
* 保存两条消息

### 用例 2：多轮问答

* 第 2 轮带 `conversationId`
* 能正确读取历史上下文
* 返回内容具有上下文连贯性

### 用例 3：无检索结果

* 返回“根据当前知识库内容无法确定”
* citations 为空
* 仍然能保存 user / assistant 消息

---

# 六、第五优先级：性能与一致性优化

功能跑通后，这一步是最值得拉开工程差距的。

## 6.1 先修一致性问题

conversation-service 的开发坑点文档已经列出几个关键雷区：

### 1. 消息保存与会话更新不一致

保存 message 后，必须同步更新：

* `conversation.lastMessage`
* `conversation.messageCount`
* `conversation.updateTime`

而且要放进同一事务。

### 2. sequence_no 冲突

并发写消息时，多个请求可能拿到同一个最大序号。
文档建议两种做法：

* `(conversation_id, sequence_no)` 唯一约束 + 重试
* 高并发场景用分布式锁

推荐你先上第一种。

### 3. Redis 与 MySQL 不一致

建议用 **Cache-Aside** 风格：

* 先写 MySQL
* 再删 / 刷 Redis
* 读时 miss 再回源填充

不要反过来先写缓存。

## 6.2 再做性能优化

### 1. 会话列表性能

会话表里保留冗余字段：

* `message_count`
* `last_message`

这样避免 N+1 查询。文档明确推荐用冗余字段而不是每次 JOIN 统计。

### 2. 上下文缓存

把最近 10~20 条消息放 Redis，key 类似：

```text
conversation:context:{conversationId}
```

TTL 建议 30 分钟左右，这在架构设计和配置文档里已经定义了。

### 3. 查询分页

消息历史不要默认一次全查，后期要支持：

* 页码分页
* 游标分页
* 最近 N 条快速读取

---

# 七、第六优先级：可观测性与部署

这一步常被忽略，但对真实项目非常重要。

## 7.1 Actuator 健康检查

conversation-service 配置文档已经给出：

* `/actuator/health`
* `/actuator/info`
* `/actuator/metrics`
* `/actuator/prometheus`

而且建议额外做 Redis 健康检查。

## 7.2 日志规范

conversation-service 最佳实践文档已经建议：

* INFO：关键流程
* WARN：业务警告
* ERROR：系统异常
* DEBUG：细节调试

重点操作都要打日志：

* 创建会话
* 保存消息
* 获取上下文
* 删除会话
* 权限校验失败

这样后期排查非常顺。

## 7.3 Docker / K8s

conversation-service 配置与集成文档已经给出完整示例：

* Dockerfile
* docker-compose
* Kubernetes deployment/service
* 环境变量
* JVM 参数
* 资源限制

这说明你完成 conversation-service 后，下一步就该把它真正接入整个系统部署链。

---

# 八、你现在的最优执行顺序

## 第 1 阶段：chat-service 集成改造

1. 开启 Feign
2. 增加 ConversationClient
3. 抽 ConversationManager
4. 切到远程会话管理

## 第 2 阶段：网关接入

1. 配 `/api/conversation/**` 路由
2. 保持 `X-User-Id` 透传
3. 做接口联调

## 第 3 阶段：全链路联调

1. 上传文档
2. 发起问答
3. 生成答案
4. 保存消息
5. 查询会话历史

## 第 4 阶段：测试补齐

1. conversation-service 单测 / 集测
2. chat-service 回归测试
3. 端到端测试

## 第 5 阶段：性能与部署

1. Redis 缓存调优
2. sequence_no 一致性
3. 日志 / Actuator / Prometheus
4. Docker / K8s 部署

---

# 九、一句话结论

**conversation-service 完成之后，下一步不是再开发新核心服务，而是进入“系统收口阶段”：先把 chat-service 正式切到 conversation-service，再做 gateway 接入、全链路联调、测试补齐、性能优化和部署。**

你现在最适合继续做的第一件事，就是：

**把 chat-service 的本地会话逻辑替换成 Feign 调用 conversation-service。**

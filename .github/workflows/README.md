# GitHub Actions CI/CD 配置指南

## 📋 已配置的工作流

### 1. **CI 主工作流** (`ci.yml`)
**触发条件**:
- Push 到 `main` 或 `develop` 分支
- Pull Request 到 `main` 或 `develop` 分支

**执行内容**:
- ✅ **Build Job**: Maven 编译 + 单元测试
- ✅ **Code Quality Job**: Checkstyle, PMD, SpotBugs, JaCoCo 覆盖率
- ✅ **Package Job**: 打包 JAR（仅 main 分支）

**输出**:
- 测试结果报告
- 代码覆盖率报告
- JAR 包文件

---

### 2. **Common模块测试** (`common-module-tests.yml`)
**触发条件**:
- `common/**` 目录下的文件变更

**执行内容**:
- 构建 common模块
- 运行所有测试
- 生成 JaCoCo 覆盖率报告

**输出**:
- 测试报告
- 覆盖率报告（可部署到 GitHub Pages）

---

### 3. **Docker 构建和推送** (`docker-build.yml`)
**触发条件**:
- Push 到 `main` 分支
- 创建版本标签（如 `v1.0.0`）
- 手动触发

**执行内容**:
- 为每个微服务构建 Docker 镜像
- 推送到 GitHub Container Registry (GHCR)

**镜像命名**:
```
ghcr.io/{owner}/{repo}/{service}:{tag}
```

**支持的标签**:
- 分支名
- PR 号
- 语义化版本（v1.0.0, v1.0）
- Git SHA

---

### 4. **代码质量和安全扫描** (`code-quality.yml`)
**触发条件**:
- Push 到 `main` 或 `develop`
- Pull Request 到 `main`
- 定时任务（每周一凌晨 2 点）

**执行内容**:
- **Checkstyle**: 代码风格检查
- **PMD**: 静态代码分析
- **SpotBugs**: Bug 检测
- **OWASP Dependency Check**: 依赖漏洞扫描
- **SonarQube**: 综合代码质量分析

---

## 🔧 配置 Secrets

在 GitHub 仓库设置中添加以下 Secrets：

### 必需配置
```bash
Settings -> Secrets and variables -> Actions -> New repository secret
```

| Secret Name | 描述 | 示例值 |
|-------------|------|--------|
| `SONAR_TOKEN` | SonarQube 访问令牌 | `sqp_xxx...` |
| `SONAR_HOST_URL` | SonarQube 服务器地址 | `https://sonarcloud.io` |

### 可选配置
| Secret Name | 描述 | 用途 |
|-------------|------|------|
| `DOCKER_USERNAME` | Docker Hub 用户名 | Docker 镜像推送 |
| `DOCKER_PASSWORD` | Docker Hub 密码 | Docker 镜像推送 |

---

## 📊 查看工作流结果

### 1. GitHub Actions 页面
访问：`https://github.com/{owner}/{repo}/actions`

### 2. 查看测试报告
- 点击工作流运行记录
- 下载 `test-results` 或 `common-test-results` artifact
- 解压查看 XML/TXT 报告

### 3. 查看覆盖率报告
- 下载 `jacoco-report` artifact
- 打开 `index.html` 文件

### 4. 查看代码质量报告
- 下载对应的 quality report artifact
- Checkstyle: XML 格式
- PMD: XML 格式
- SpotBugs: XML 格式
- OWASP: HTML/XML 格式

---

## 🚀 使用示例

### 触发 CI 流程
```bash
# 提交代码到 develop 分支
git add .
git commit -m "feat: add new feature"
git push origin develop
```

### 触发 Docker 构建
```bash
# 创建版本标签
git tag v1.0.0
git push origin v1.0.0
```

### 手动触发工作流
1. 进入 Actions 页面
2. 选择对应的工作流
3. 点击 "Run workflow"
4. 选择分支并确认

---

## 📁 项目根目录结构

```
AetherKB/
├── .github/
│   └── workflows/
│       ├── ci.yml                      # 主 CI 工作流
│       ├── common-module-tests.yml     # Common模块测试
│       ├── docker-build.yml            # Docker 构建推送
│       └── code-quality.yml            # 代码质量扫描
├── common/
├── user-service/
├── knowledge-service/
├── ...其他微服务
└── pom.xml
```

---

## ⚙️ 自定义配置

### 修改 Java 版本
编辑所有 `.github/workflows/*.yml` 文件：
```yaml
env:
  JAVA_VERSION: '25'  # 修改为你需要的版本
```

### 添加新的微服务
在 `docker-build.yml` 的 matrix 中添加服务名：
```yaml
strategy:
  matrix:
    service: [api-gateway, user-service, ..., new-service]
```

### 配置 SonarQube
在 `pom.xml` 中添加：
```xml
<properties>
    <sonar.projectKey>your-project-key</sonar.projectKey>
    <sonar.organization>your-org</sonar.organization>
    <sonar.host.url>https://sonarcloud.io</sonar.host.url>
</properties>
```

---

## 🔍 故障排查

### 工作流失败
1. 点击失败的 job 查看详细日志
2. 检查错误信息
3. 本地复现问题
4. 修复后重新推送代码

### Maven 依赖下载失败
```yaml
# 增加重试机制或使用国内镜像
- name: Set up Maven
  run: |
    mkdir -p ~/.m2
    cat > ~/.m2/settings.xml << EOF
    <settings>
      <mirrors>
        <mirror>
          <id>aliyun-maven</id>
          <mirrorOf>central</mirrorOf>
          <name>Aliyun Maven</name>
          <url>https://maven.aliyun.com/repository/public</url>
        </mirror>
      </mirrors>
    </settings>
    EOF
```

### Docker 构建失败
- 检查 Dockerfile 是否存在
- 检查 Dockerfile 路径是否正确
- 确认有权限推送镜像

---

## 📈 最佳实践

### 1. 缓存优化
```yaml
- name: Cache Maven packages
  uses: actions/cache@v4
  with:
    path: ~/.m2
    key: ${{ runner.os }}-m2-${{ hashFiles('**/pom.xml') }}
```

### 2. 并行执行
```yaml
jobs:
  build:
    runs-on: ubuntu-latest
    strategy:
      matrix:
        module: [common, user-service, knowledge-service]
```

### 3. 条件执行
```yaml
if: github.event_name == 'push' && github.ref == 'refs/heads/main'
```

### 4. Artifact 管理
```yaml
- name: Upload artifacts
  uses: actions/upload-artifact@v4
  with:
    name: my-artifact
    path: target/*.jar
    retention-days: 30  # 保留 30 天
```

---

## 🎯 下一步计划

1. **集成通知机制**: Slack/邮件通知
2. **自动部署**: 集成 K8s 部署流程
3. **性能测试**: 添加 JMeter 性能测试
4. **安全扫描**: 集成 SAST/DAST 工具
5. **文档自动化**: 自动生成和部署 API 文档

---

## 📚 参考资源

- [GitHub Actions 官方文档](https://docs.github.com/en/actions)
- [Maven GitHub Actions](https://github.com/actions/setup-java)
- [Docker GitHub Actions](https://github.com/docker/build-push-action)
- [SonarQube Scanner](https://github.com/marketplace/actions/sonarqube-scan)

---

**更新时间**: 2026-04-01  
**维护者**: AetherKB Team

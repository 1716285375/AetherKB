# IntelliJ IDEA 配置 JDK 21 指南

## 📋 前置要求

确保已安装 **JDK 21**：

```powershell
# 检查是否已安装 JDK 21
java -version

# 预期输出：
# openjdk version "21.x.x"
```

如果没有安装，请下载：
- **Azul Zulu JDK 21**: https://www.azul.com/downloads/#zulu
- **Oracle JDK 21**: https://www.oracle.com/java/technologies/downloads/#java21
- **Amazon Corretto 21**: https://aws.amazon.com/corretto/

---

## 🔧 配置步骤

### 方法一：通过 Project Structure 配置（推荐）

#### 1. 打开项目设置

```
File → Project Structure (Ctrl+Alt+Shift+S)
```

#### 2. 添加 JDK 21 SDK

在左侧选择 **SDKs**：

1. 点击 **+** 按钮
2. 选择 **Add JDK**
3. 浏览到 JDK 21 安装目录
   
   **常见安装路径**：
   - Windows: `C:\Program Files\Java\jdk-21`
   - macOS: `/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`
   - Linux: `/usr/lib/jvm/java-21-openjdk`

4. 点击 **OK**

#### 3. 设置项目 SDK

在左侧选择 **Project**：

1. **SDK**: 选择刚添加的 JDK 21
2. **Language level**: 选择 `21 - Sealed types, always-strict floating-point semantics`
3. 点击 **Apply**

#### 4. 设置模块 SDK

在左侧选择 **Modules**：

1. 选中所有模块（或逐个选择）
2. **Module SDK**: 选择 `Project SDK (21)`
3. 点击 **Apply**

#### 5. 验证配置

点击 **OK** 保存设置。

---

### 方法二：通过 Maven 自动导入

如果 POM 文件已正确配置，IDEA 可以自动识别：

1. 打开右侧 **Maven** 工具窗口
2. 点击 **Reload All Maven Projects** (🔄 图标)
3. IDEA 会自动下载并配置 JDK 21

---

### 方法三：修改 .idea 配置文件（高级）

如果需要手动编辑配置：

#### 1. 编辑 `.idea/misc.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project version="4">
  <component name="ProjectRootManager" version="2" languageLevel="JDK_21" default="true" project-jdk-name="21" project-jdk-type="JavaSDK">
    <output url="file://$PROJECT_DIR$/out" />
  </component>
</project>
```

#### 2. 编辑 `.idea/modules.xml`

确保每个模块都使用正确的 SDK：

```xml
<module fileurl="file://$PROJECT_DIR$/conversation-service/conversation-service.iml" filepath="$PROJECT_DIR$/conversation-service/conversation-service.iml">
  <component name="NewModuleRootManager" LANGUAGE_LEVEL="JDK_21">
    <!-- ... -->
  </component>
</module>
```

#### 3. 重新加载项目

```
File → Invalidate Caches / Restart → Invalidate and Restart
```

---

## ✅ 验证配置

### 1. 检查项目 SDK

```
File → Project Structure → Project
```

确认显示：
- **SDK**: 21
- **Language level**: 21

### 2. 编译测试

在终端执行：

```powershell
mvn clean compile
```

应该看到：

```
[INFO] Compiling XX source files with javac [debug release 21] to target/classes
```

### 3. 运行应用

尝试启动任意服务：

```powershell
cd conversation-service
mvn spring-boot:run
```

如果成功启动，说明配置正确。

---

## ⚠️ 常见问题

### 问题 1：找不到 JDK 21

**错误信息**：
```
Cannot find JDK '21' for module 'xxx'
```

**解决方案**：
1. 确认 JDK 21 已正确安装
2. 检查安装路径是否正确
3. 重新添加 SDK（方法一第2步）

### 问题 2：Language level 不匹配

**错误信息**：
```
Language level '25' is not supported by the selected JDK '21'
```

**解决方案**：
1. File → Project Structure → Project
2. 修改 **Language level** 为 `21`
3. Apply → OK

### 问题 3：Maven 仍然使用旧版本

**症状**：
```
java.lang.UnsupportedClassVersionError: Bad version number in .class file
```

**解决方案**：
1. File → Settings → Build, Execution, Deployment → Build Tools → Maven → Runner
2. 检查 **JRE** 是否设置为 JDK 21
3. 如果不是，改为 JDK 21
4. 重新导入 Maven 项目

### 问题 4：Lombok 插件未启用

**症状**：
```
Cannot resolve method 'getXxx()'
```

**解决方案**：
1. File → Settings → Plugins
2. 搜索 **Lombok**
3. 安装并重启 IDEA
4. File → Settings → Build, Execution, Deployment → Compiler → Annotation Processors
5. 勾选 **Enable annotation processing**

---

## 🎯 最佳实践

### 1. 使用 Toolchains（可选）

在项目根目录创建 `.mvn/jvm.config`：

```
--add-opens java.base/java.lang=ALL-UNNAMED
```

### 2. 配置 Run Configuration

为每个服务创建运行配置：

1. Run → Edit Configurations
2. 点击 **+** → Spring Boot
3. 配置：
   - **Name**: ConversationService
   - **Main class**: com.aetherkb.conversationservice.ConversationServiceApplication
   - **JRE**: 21
   - **VM options**: `-Xms256m -Xmx512m`

### 3. 启用热重载

在 `application.yml` 中添加：

```yaml
spring:
  devtools:
    restart:
      enabled: true
```

添加依赖：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
    <optional>true</optional>
</dependency>
```

---

## 📚 相关文档

- [JDK 21 新特性](https://openjdk.org/projects/jdk/21/)
- [Spring Boot 4.0 兼容性](https://spring.io/projects/spring-boot)
- [IntelliJ IDEA 官方文档](https://www.jetbrains.com/help/idea/)

---

## ✨ 总结

完成以上配置后，您的 IDEA 项目将使用 **JDK 21**，与项目的 Maven 配置保持一致。

**关键检查点**：
- ✅ Project SDK = 21
- ✅ Language level = 21
- ✅ Module SDK = Project SDK (21)
- ✅ Maven JRE = 21
- ✅ Lombok 插件已启用
- ✅ Annotation Processing 已启用

现在您可以愉快地开发和调试 AetherKB 项目了！🎉

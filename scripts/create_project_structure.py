import os
from pathlib import Path

SCRIPT_DIR = os.path.dirname(__file__)
ROOT = Path(SCRIPT_DIR).parent

MODULES = [
    "common", "api-gateway", "user-service", "knowledge-service",
    "conversation-service", "task-service", "chat-service"
]

def create_package_dirs(module_dir: Path, module_name: str):
    """创建标准包结构"""
    base_package = module_dir / "src/main/java/com/aetherkb" / module_name.replace("-", "")
    base_package.mkdir(parents=True, exist_ok=True)
    
    sub_packages = ["controller", "service", "service/impl", "config", "entity", "dto", "mapper"]
    for pkg in sub_packages:
        (base_package / pkg).mkdir(parents=True, exist_ok=True)


def create_project_structure():
    print("Start 开始创建 AetherKB 项目结构...")

    # 1. 父 pom
    create_parent_pom(ROOT / "pom.xml")

    for module in MODULES:
        module_dir = ROOT / module
        module_dir.mkdir(parents=True, exist_ok=True)

        # 创建标准 Maven 目录
        (module_dir / "src/main/java").mkdir(parents=True, exist_ok=True)
        (module_dir / "src/main/resources").mkdir(parents=True, exist_ok=True)
        (module_dir / "src/main/resources/mapper").mkdir(parents=True, exist_ok=True)
        (module_dir / "src/test/java").mkdir(parents=True, exist_ok=True)
        (module_dir / "src/test/resources").mkdir(parents=True, exist_ok=True)

        # 创建包结构
        if module != "common":
            create_package_dirs(module_dir, module)

        # 创建模块 pom
        create_module_pom(module_dir / "pom.xml", module)

    # 2. 配置文件
    create_config_files()

    # 3. 其他工程文件
    create_gitignore()
    create_readme()

    print("Success 项目结构创建完成！")
    print(f"项目根目录: {ROOT}")


def create_parent_pom(pom_path: Path):
    content = '''<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.aetherkb</groupId>
    <artifactId>ai-knowledge-platform</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>AetherKB</name>
    <description>企业级 AI 知识库与智能问答平台</description>

    <properties>
        <java.version>25</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.release>${java.version}</maven.compiler.release>

        <spring-boot.version>4.0.5</spring-boot.version>
        <spring-cloud.version>2025.1.1</spring-cloud.version>
        <spring-cloud-alibaba.version>2025.1.0.0</spring-cloud-alibaba.version>
        <spring-ai.version>1.1.4</spring-ai.version>

        <mybatis-plus.version>3.5.16</mybatis-plus.version>
        <lombok.version>1.18.44</lombok.version>
        <mapstruct.version>1.6.3</mapstruct.version>
        <mysql.version>9.6.0</mysql.version>
    </properties>

    <modules>
        <module>common</module>
        <module>api-gateway</module>
        <module>user-service</module>
        <module>knowledge-service</module>
        <module>conversation-service</module>
        <module>task-service</module>
        <module>chat-service</module>
    </modules>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>com.alibaba.cloud</groupId>
                <artifactId>spring-cloud-alibaba-dependencies</artifactId>
                <version>${spring-cloud-alibaba.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>org.springframework.ai</groupId>
                <artifactId>spring-ai-bom</artifactId>
                <version>${spring-ai.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>com.baomidou</groupId>
                <artifactId>mybatis-plus-spring-boot4-starter</artifactId>
                <version>${mybatis-plus.version}</version>
            </dependency>

            <dependency>
                <groupId>com.mysql</groupId>
                <artifactId>mysql-connector-j</artifactId>
                <version>${mysql.version}</version>
            </dependency>

            <dependency>
                <groupId>org.mapstruct</groupId>
                <artifactId>mapstruct</artifactId>
                <version>${mapstruct.version}</version>
            </dependency>

            <dependency>
                <groupId>org.mapstruct</groupId>
                <artifactId>mapstruct-processor</artifactId>
                <version>${mapstruct.version}</version>
            </dependency>

            <dependency>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>${lombok.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring-boot.version}</version>
                </plugin>

                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.15.0</version>
                    <configuration>
                        <release>${maven.compiler.release}</release>
                        <encoding>UTF-8</encoding>
                        <annotationProcessorPaths>
                            <path>
                                <groupId>org.projectlombok</groupId>
                                <artifactId>lombok</artifactId>
                                <version>${lombok.version}</version>
                            </path>
                            <path>
                                <groupId>org.mapstruct</groupId>
                                <artifactId>mapstruct-processor</artifactId>
                                <version>${mapstruct.version}</version>
                            </path>
                        </annotationProcessorPaths>
                    </configuration>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
'''
    pom_path.write_text(content, encoding='utf-8')
    print(f"Success 创建父 pom.xml")


def create_module_pom(pom_path: Path, module_name: str):
    base_content = '''<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.aetherkb</groupId>
        <artifactId>ai-knowledge-platform</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>''' + module_name + '''</artifactId>
    <name>''' + module_name.replace('-', ' ').title() + '''</name>
    <description>''' + module_name.replace('-', ' ') + '''</description>

    <dependencies>
'''
    
    # 根据模块类型添加不同的依赖
    if module_name == "common":
        dependencies = '''        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
        </dependency>
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
        </dependency>
'''
    else:
        # 其他模块先添加 common 依赖
        dependencies = '''        <!-- 依赖 common 模块 -->
        <dependency>
            <groupId>com.aetherkb</groupId>
            <artifactId>common</artifactId>
            <version>${project.version}</version>
        </dependency>
'''
        
        if module_name == "api-gateway":
            dependencies += '''        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
        </dependency>
        <dependency>
            <groupId>com.alibaba.cloud</groupId>
            <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
'''
        elif module_name == "user-service":
            dependencies += '''        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot4-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
'''
        elif module_name == "knowledge-service":
            dependencies += '''        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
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
'''
        elif module_name == "task-service":
            dependencies += '''        <dependency>
            <groupId>org.springframework.kafka</groupId>
            <artifactId>spring-kafka</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
        </dependency>
'''
        elif module_name == "chat-service":
            dependencies += '''        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-websocket</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai-sdk</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>
'''
        else:
            dependencies += '''        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
'''
    
    end_content = '''    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
'''
    
    content = base_content + dependencies + end_content
    pom_path.write_text(content, encoding='utf-8')
    print(f"✅ 创建 {module_name} pom.xml")


def create_config_files():
    # 创建 docker-compose.yml
    docker_compose = ROOT / "docker-compose.yml"
    content = '''version: '3.8'

services:
  api-gateway:
    build: ./api-gateway
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
    depends_on:
      - nacos
      - redis

  user-service:
    build: ./user-service
    ports:
      - "8081:8081"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
    depends_on:
      - mysql
      - redis
      - nacos

  knowledge-service:
    build: ./knowledge-service
    ports:
      - "8082:8082"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
    depends_on:
      - mysql
      - rabbitmq
      - minio
      - nacos

  chat-service:
    build: ./chat-service
    ports:
      - "8084:8084"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
    depends_on:
      - mysql
      - elasticsearch
      - redis
      - nacos

  # 基础设施
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: aetherkb
    volumes:
      - mysql_data:/var/lib/mysql

  redis:
    image: redis:8.0
    volumes:
      - redis_data:/data

  rabbitmq:
    image: rabbitmq:4.0-management
    environment:
      RABBITMQ_DEFAULT_USER: admin
      RABBITMQ_DEFAULT_PASS: admin123

  elasticsearch:
    image: elasticsearch:9.1.0
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
    volumes:
      - es_data:/usr/share/elasticsearch/data

  nacos:
    image: nacos/nacos-server:v2.4.0
    environment:
      MODE: standalone

volumes:
  mysql_data:
  redis_data:
  es_data:
'''
    docker_compose.write_text(content, encoding='utf-8')
    print("✅ 创建 docker-compose.yml")
    
    # 创建 k8s 目录和文件
    k8s_dir = ROOT / "k8s"
    k8s_dir.mkdir(exist_ok=True)
    
    deployment = k8s_dir / "deployment.yaml"
    deployment.write_text('''apiVersion: apps/v1
kind: Deployment
metadata:
  name: user-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: user-service
  template:
    metadata:
      labels:
        app: user-service
    spec:
      containers:
        - name: user-service
          image: aetherkb/user-service:latest
          ports:
            - containerPort: 8081
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: "k8s"
''', encoding='utf-8')
    
    service = k8s_dir / "service.yaml"
    service.write_text('''apiVersion: v1
kind: Service
metadata:
  name: user-service
spec:
  selector:
    app: user-service
  ports:
    - port: 8081
      targetPort: 8081
  type: ClusterIP
''', encoding='utf-8')
    print("✅ 创建 k8s 配置文件")


def create_gitignore():
    gitignore = ROOT / ".gitignore"
    content = """# Maven
target/
*.jar
!.mvn/wrapper/maven-wrapper.jar

# IDE
.idea/
*.iml
.vscode/

# OS
.DS_Store
Thumbs.db

# Logs
*.log
"""
    gitignore.write_text(content, encoding='utf-8')


def create_readme():
    (ROOT / "README.md").write_text("# AetherKB\n\n企业级 AI 知识库与智能问答平台", encoding='utf-8')


if __name__ == "__main__":
    create_project_structure()
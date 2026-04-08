# AetherKB Kubernetes 部署指南

## 概述

本目录包含 AetherKB 微服务系统的完整 Kubernetes 部署配置。

## 文件说明

| 文件 | 说明 | 必需性 |
|------|------|--------|
| `deployment.yaml` | 所有微服务的 Deployment 配置 | ✅ 必需 |
| `service.yaml` | 所有微服务的 Service 配置 | ✅ 必需 |
| `configmap.yaml` | 应用配置（非敏感信息） | ✅ 必需 |
| `secret.yaml` | 敏感信息（密码、密钥） | ✅ 必需 |
| `ingress.yaml` | Ingress 路由配置 | ⚠️ 可选 |
| `hpa.yaml` | 水平自动扩缩容配置 | ⚠️ 可选 |
| `networkpolicy.yaml` | 网络策略（安全加固） | ⚠️ 可选 |

## 前置要求

### 1. Kubernetes 集群

- **最小版本**: Kubernetes 1.24+
- **推荐**: Kubernetes 1.27+

**本地开发环境选项**:
- Minikube
- Kind (Kubernetes in Docker)
- K3s
- Docker Desktop (内置 K8s)

### 2. 必需组件

```bash
# 检查 kubectl
kubectl version --client

# 检查集群连接
kubectl cluster-info

# 检查 Metrics Server（HPA 需要）
kubectl top nodes
```

### 3. 基础设施服务

建议使用 Helm Chart 或 Operator 部署：

- **MySQL**: MySQL Operator 或 Helm Chart
- **Redis**: Redis Operator 或 Helm Chart
- **Elasticsearch**: ECK (Elastic Cloud on Kubernetes)
- **Nacos**: Nacos Helm Chart
- **Kafka**: Strimzi Kafka Operator
- **Ingress Controller**: Nginx Ingress 或 Traefik

## 快速开始

### 步骤 1: 准备命名空间

```bash
# 创建命名空间
kubectl create namespace aetherkb

# 切换到命名空间
kubectl config set-context --current --namespace=aetherkb
```

### 步骤 2: 创建 Secret

**重要**: 修改 `secret.yaml` 中的敏感信息！

```bash
# 生成 base64 编码
echo -n 'your-db-password' | base64
echo -n 'your-jwt-secret' | base64

# 编辑 secret.yaml，替换为实际值
vim secret.yaml

# 创建 Secret
kubectl apply -f secret.yaml
```

### 步骤 3: 创建 ConfigMap

```bash
kubectl apply -f configmap.yaml
```

### 步骤 4: 部署应用

```bash
# 按顺序部署
kubectl apply -f deployment.yaml
kubectl apply -f service.yaml

# 验证部署
kubectl get deployments
kubectl get pods
kubectl get services
```

### 步骤 5: 配置 Ingress（可选）

```bash
# 安装 Nginx Ingress Controller
kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/main/deploy/static/provider/cloud/deploy.yaml

# 等待 Ingress Controller 就绪
kubectl wait --namespace ingress-nginx \
  --for=condition=ready pod \
  --selector=app.kubernetes.io/component=controller \
  --timeout=90s

# 部署 Ingress 规则
kubectl apply -f ingress.yaml
```

### 步骤 6: 配置 HPA（可选）

```bash
# 确保 Metrics Server 已安装
kubectl top pods

# 部署 HPA
kubectl apply -f hpa.yaml

# 查看 HPA 状态
kubectl get hpa
```

### 步骤 7: 配置网络策略（可选）

```bash
# 确保 CNI 插件支持 NetworkPolicy（如 Calico、Cilium）
kubectl apply -f networkpolicy.yaml
```

## 验证部署

### 1. 检查 Pod 状态

```bash
kubectl get pods -l app=api-gateway
kubectl get pods -l app=chat-service
kubectl get pods -l app=conversation-service
```

预期输出：
```
NAME                             READY   STATUS    RESTARTS   AGE
api-gateway-xxxxx-yyyyy          1/1     Running   0          5m
chat-service-xxxxx-yyyyy         1/1     Running   0          5m
```

### 2. 检查日志

```bash
# 查看特定 Pod 日志
kubectl logs -f deployment/api-gateway
kubectl logs -f deployment/chat-service

# 查看最近 100 行日志
kubectl logs --tail=100 deployment/conversation-service
```

### 3. 测试 API

```bash
# 获取 API Gateway 外部 IP
kubectl get svc api-gateway

# 测试健康检查
curl http://<EXTERNAL-IP>/actuator/health

# 测试创建会话
curl -X POST http://<EXTERNAL-IP>/api/conversation/create \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"kbId": 100, "title": "测试"}'
```

### 4. 检查 HPA

```bash
kubectl get hpa
kubectl describe hpa chat-service-hpa
```

## 常用操作

### 扩缩容

```bash
# 手动扩缩容
kubectl scale deployment chat-service --replicas=5

# 查看当前副本数
kubectl get deployments
```

### 滚动更新

```bash
# 更新镜像
kubectl set image deployment/chat-service \
  chat-service=aetherkb/chat-service:v1.1.0

# 监控更新进度
kubectl rollout status deployment/chat-service

# 回滚
kubectl rollout undo deployment/chat-service
```

### 重启 Pod

```bash
# 重启特定 Deployment
kubectl rollout restart deployment/chat-service

# 删除特定 Pod（会自动重建）
kubectl delete pod <pod-name>
```

### 进入容器调试

```bash
kubectl exec -it <pod-name> -- /bin/sh
```

### 端口转发（本地测试）

```bash
# 转发 API Gateway 到本地
kubectl port-forward svc/api-gateway 8080:80

# 转发 Chat Service 到本地
kubectl port-forward svc/chat-service 8084:8084
```

## 监控与日志

### 1. 资源使用

```bash
# 查看 Pod 资源使用
kubectl top pods

# 查看节点资源使用
kubectl top nodes
```

### 2. 事件查看

```bash
# 查看所有事件
kubectl get events --sort-by='.lastTimestamp'

# 查看特定 Pod 事件
kubectl describe pod <pod-name>
```

### 3. Prometheus 集成

如果使用 Prometheus Operator：

```yaml
# 创建 ServiceMonitor
apiVersion: monitoring.coreos.com/v1
kind: ServiceMonitor
metadata:
  name: aetherkb-monitor
spec:
  selector:
    matchLabels:
      app: api-gateway
  endpoints:
    - port: http
      path: /actuator/prometheus
      interval: 15s
```

## 故障排查

### Pod 无法启动

```bash
# 查看 Pod 详情
kubectl describe pod <pod-name>

# 查看日志
kubectl logs <pod-name> --previous

# 检查事件
kubectl get events --field-selector involvedObject.name=<pod-name>
```

### 常见错误

#### 1. ImagePullBackOff

```bash
# 检查镜像名称和标签
kubectl describe pod <pod-name>

# 验证镜像存在
docker pull aetherkb/chat-service:latest
```

#### 2. CrashLoopBackOff

```bash
# 查看应用日志
kubectl logs <pod-name>

# 检查资源配置
kubectl describe pod <pod-name>
```

#### 3. OOMKilled

```bash
# 增加内存限制
kubectl edit deployment <deployment-name>
# 修改 resources.limits.memory
```

#### 4. Readiness Probe Failed

```bash
# 检查应用启动时间
kubectl logs <pod-name>

# 调整探针参数
kubectl edit deployment <deployment-name>
# 修改 initialDelaySeconds
```

## 生产环境建议

### 1. 安全性

- ✅ 使用 Secret 管理敏感信息
- ✅ 启用 NetworkPolicy 限制网络访问
- ✅ 使用 RBAC 控制权限
- ✅ 定期更新镜像和安全补丁
- ✅ 启用 Pod Security Standards

### 2. 高可用

- ✅ 至少 2 个副本
- ✅ 配置 PDB (Pod Disruption Budget)
- ✅ 使用多可用区部署
- ✅ 配置健康检查和自动恢复

### 3. 性能优化

- ✅ 合理设置资源请求和限制
- ✅ 配置 HPA 自动扩缩容
- ✅ 使用本地缓存减少网络调用
- ✅ 优化 JVM 参数

### 4. 监控告警

- ✅ 集成 Prometheus + Grafana
- ✅ 配置关键指标告警
- ✅ 集中式日志收集（ELK/EFK）
- ✅ 分布式追踪（Jaeger/Zipkin）

### 5. 备份恢复

- ✅ 定期备份数据库
- ✅ 备份 ConfigMap 和 Secret
- ✅ 测试灾难恢复流程
- ✅ 文档化恢复步骤

## CI/CD 集成

### GitHub Actions 示例

```yaml
name: Deploy to Kubernetes

on:
  push:
    branches: [main]

jobs:
  deploy:
    runs-on: ubuntu-latest
    
    steps:
      - uses: actions/checkout@v4
      
      - name: Build and Push Docker Image
        run: |
          docker build -t aetherkb/chat-service:${{ github.sha }} ./chat-service
          docker push aetherkb/chat-service:${{ github.sha }}
      
      - name: Configure kubectl
        uses: azure/k8s-set-context@v3
        with:
          kubeconfig: ${{ secrets.KUBE_CONFIG }}
      
      - name: Deploy to Kubernetes
        run: |
          kubectl set image deployment/chat-service \
            chat-service=aetherkb/chat-service:${{ github.sha }}
          kubectl rollout status deployment/chat-service
```

## 清理资源

```bash
# 删除所有 AetherKB 资源
kubectl delete -f networkpolicy.yaml
kubectl delete -f hpa.yaml
kubectl delete -f ingress.yaml
kubectl delete -f service.yaml
kubectl delete -f deployment.yaml
kubectl delete -f configmap.yaml
kubectl delete -f secret.yaml

# 删除命名空间
kubectl delete namespace aetherkb
```

## 相关文档

- [Docker Compose 部署](../DEPLOYMENT_GUIDE.md)
- [项目 README](../README.md)
- [Kubernetes 官方文档](https://kubernetes.io/docs/)

## 维护者

- 开发团队
- 最后更新：2026-04-07

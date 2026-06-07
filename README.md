# PhotoShare — 图片交易共享平台

基于 Spring Boot 3 + Vue 3 的全栈图片交易与社交平台，支持图片上传/分享/交易、实时聊天、全文搜索、管理后台审核，Docker Compose 一键部署。

## 系统功能设计图
<img width="1044" height="637" alt="photosshare" src="https://github.com/user-attachments/assets/588e53b3-dbfc-4311-bfd5-14d0745935ea" />


## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Java 17、Spring Boot 3.5、MyBatis-Plus |
| 数据库 | MySQL 8.0、Flyway 版本迁移 |
| 缓存 | Redis 7、Spring Cache |
| 搜索引擎 | Elasticsearch 8（IK 中文分词） |
| 消息队列 | RabbitMQ（延迟队列实现订单超时取消） |
| 对象存储 | MinIO |
| 实时通信 | WebSocket（Jakarta EE）、心跳保活 |
| 认证授权 | JWT + BCrypt + 自定义注解 AOP |
| 用户端 | Vue 3 + TypeScript + Vant 4 + Pinia + Vite |
| 管理端 | Vue 3 + Element Plus + Vite |
| API 文档 | Knife4j / Swagger 3 / OpenAPI 3 |
| CI/CD | GitHub Actions（自动编译、测试、构建） |
| 部署 | Docker Compose 多阶段构建，一键启动 |
| 测试 | JUnit 5 + Mockito |

## 功能模块

```
┌─────────────────────────────────────────────────────────┐
│                      PhotoShare                          │
├───────────────┬──────────────────┬──────────────────────┤
│   用户端(Vue3) │    后端(Spring)   │    管理端(Vue3)       │
│   Vant 移动端  │    REST API       │    Element Plus      │
├───────────────┼──────────────────┼──────────────────────┤
│ • 注册/登录    │ • 统一认证拦截器   │ • 管理员登录           │
│ • 图片上传     │ • AOP 权限校验    │ • 用户管理(封禁/删除)   │
│ • 缩略图生成   │ • IP 滑动窗口限流  │ • 图片审核(通过/驳回)   │
│ • 相册管理     │ • Redis 缓存      │ • 举报处理             │
│ • 分享大厅     │ • ES 全文搜索     │ • 投诉仲裁             │
│ • 图片购买/下载 │ • Flyway 数据库迁移│                      │
│ • 实时聊天     │ • RabbitMQ 延迟队列│                      │
│ • 收藏/评论    │ • MinIO 对象存储   │                      │
│ • 浏览历史     │ • WebSocket 推送   │                      │
│ • 举报/投诉    │ • 全局异常处理     │                      │
│ • 搜索建议     │ • ES 自动回退 MySQL │                      │
└───────────────┴──────────────────┴──────────────────────┘
```

## 项目结构

```
photoshare_dev/
├── photo_share/                    # Spring Boot 后端
│   ├── src/main/java/cn/lingnan/photo/
│   │   ├── annotation/             # @LoginUser, @RequireAdmin, @RateLimit
│   │   ├── aspect/                 # 管理员权限 AOP 切面
│   │   ├── config/                 # CORS, WebSocket, Cache, RabbitMQ, Knife4j
│   │   ├── controller/             # 16 个 REST 控制器
│   │   ├── document/               # ES 文档模型
│   │   ├── entity/                 # 11 个 MyBatis-Plus 实体
│   │   ├── exception/              # 全局异常处理器(覆盖 14 种异常)
│   │   ├── interceptor/            # 限流拦截器
│   │   ├── mapper/                 # MyBatis-Plus Mapper
│   │   ├── mq/                     # RabbitMQ 消费者
│   │   ├── repository/             # ES Repository
│   │   ├── resolver/               # @LoginUser 参数解析器
│   │   ├── service/                # 业务逻辑层
│   │   ├── util/                   # JWT, BCrypt, MinIO 工具类
│   │   ├── vo/                     # 33+ 视图对象/DTO
│   │   └── websocket/              # WebSocket 服务端
│   ├── src/main/resources/
│   │   ├── db/migration/           # Flyway 迁移脚本(V1-V3)
│   │   ├── sql/                    # 原始 SQL 脚本
│   │   └── application.yml         # 主配置(环境变量注入)
│   ├── Dockerfile                  # Maven 多阶段构建
│   └── pom.xml
├── front-user/                     # 用户移动端
│   ├── src/
│   │   ├── api/                    # 10 个 API 模块
│   │   ├── components/             # 共享组件
│   │   ├── composables/            # useWebSocket 组合式函数
│   │   ├── router/                 # 21 个路由
│   │   ├── stores/                 # Pinia 状态管理
│   │   ├── types/                  # TypeScript 类型定义
│   │   ├── utils/                  # Axios 封装(拦截器+错误处理)
│   │   └── views/                  # 20 个页面组件
│   └── Dockerfile                  # Node 多阶段构建 + Nginx
├── front-admin/                    # 管理后台
│   ├── src/views/                  # 用户管理、图片审核、举报/投诉处理
│   └── Dockerfile
├── docker-compose.yml              # 8 服务编排
├── nginx.conf                      # 反向代理配置
├── .github/workflows/ci.yml        # CI/CD 流水线
├── .env.example                    # 环境变量模板
└── README.md
```

## 快速开始

### 前置要求

- Docker & Docker Compose
- 或：JDK 17 + Maven + Node.js 20 + MySQL + Redis + MinIO + RabbitMQ + Elasticsearch

### Docker Compose 一键启动

```bash
# 1. 配置环境变量
cp .env.example .env
# 编辑 .env 填入实际密码

# 2. 启动所有服务
docker-compose up -d

# 3. 查看服务状态
docker-compose ps
```

服务启动后：

| 服务 | 地址 |
|------|------|
| 用户端 | http://localhost:3000 |
| 管理端 | http://localhost:5183 |
| API 文档 | http://localhost:8080/doc.html |
| RabbitMQ 控制台 | http://localhost:15672 |
| MinIO 控制台 | http://localhost:9001 |

### 首次启动后

```bash
# 重建 ES 索引（将存量图片同步到搜索引擎）
# 先注册管理员账号，然后在数据库中提权：
# UPDATE tp_user SET role = 1 WHERE username = '你的用户名';
# 然后调用：
curl -X POST http://localhost:8080/api/v1/admin/image/reindex \
  -H "Authorization: Bearer <你的token>"
```

### 本地开发

```bash
# 后端
cd photo_share
mvn spring-boot:run

# 用户端
cd front-user
npm install && npm run dev

# 管理端
cd front-admin
npm install && npm run dev
```

## API 文档

启动后访问 `http://localhost:8080/doc.html` 查看 Knife4j 生成的接口文档，包含 13 个接口分组。

### 主要 API 端点

| 模块 | 路径 | 说明 |
|------|------|------|
| 用户 | `/api/v1/user/**` | 注册、登录、个人信息、头像上传、实名认证 |
| 图片 | `/api/v1/image/**` | 上传、编辑、删除、下载 |
| 大厅 | `/api/v1/hall/**` | 图片列表、全文搜索、搜索建议、详情 |
| 相册 | `/api/v1/album/**` | 创建、列表、图片管理 |
| 订单 | `/api/v1/order/**` | 创建、支付、取消、列表 |
| 聊天 | `/api/v1/chat/**` | 发送消息、会话列表、消息列表、已读标记 |
| 收藏 | `/api/v1/collect/**` | 收藏、取消收藏、列表 |
| 浏览 | `/api/v1/browse/**` | 记录浏览、历史列表 |
| 评论 | `/api/v1/comment/**` | 添加、列表、删除 |
| 举报 | `/api/v1/report/**` | 提交举报、我的举报列表 |
| 投诉 | `/api/v1/complaint/**` | 提交投诉、我的投诉列表 |
| 管理员 | `/api/v1/admin/**` | 用户管理、图片审核、举报处理、投诉处理、ES 重建索引 |

## 环境变量

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `DB_URL` | 数据库连接地址 | `jdbc:mysql://localhost:3306/photo_share?...` |
| `DB_USERNAME` | 数据库用户名 | `root` |
| `DB_PASSWORD` | 数据库密码 | — |
| `REDIS_HOST` | Redis 地址 | `localhost` |
| `REDIS_PORT` | Redis 端口 | `6379` |
| `MINIO_ENDPOINT` | MinIO 地址 | `http://192.168.132.100:9000` |
| `MINIO_ACCESS_KEY` | MinIO 访问密钥 | `minioadmin` |
| `MINIO_SECRET_KEY` | MinIO 密钥 | `minioadmin` |
| `JWT_SECRET` | JWT 签名密钥 | — |
| `RABBITMQ_HOST` | RabbitMQ 地址 | `localhost` |
| `RABBITMQ_PORT` | RabbitMQ 端口 | `5672` |
| `RABBITMQ_USERNAME` | RabbitMQ 用户名 | `guest` |
| `RABBITMQ_PASSWORD` | RabbitMQ 密码 | `guest` |
| `ES_URIS` | Elasticsearch 地址 | `http://localhost:9200` |

## 技术亮点

### 安全
- BCrypt 自适应哈希替代 MD5，抵抗彩虹表攻击
- 敏感配置全部使用环境变量注入，零硬编码
- 登录/注册接口基于 IP 的滑动窗口限流（自定义 `@RateLimit` 注解）
- CORS 白名单 + `allowCredentials` 模式
- WebSocket 首条消息 AUTH 认证，Token 不暴露在 URL

### 认证授权
- 自定义 `@LoginUser` 注解 + `HandlerMethodArgumentResolver`，消除 11 个 Controller 中的重复 Token 解析代码
- 自定义 `@RequireAdmin` 注解 + AOP 切面，声明式权限校验

### 性能
- Redis 缓存用户信息（1h TTL），`@CacheEvict` 自动失效
- 图片上传自动生成 800px 缩略图（Thumbnailator），节省带宽
- 浏览/收藏计数使用 SQL 原子更新（`SET count = count + 1`），防止竞态条件

### 搜索引擎
- Elasticsearch 全文检索，IK 中文分词，支持多字段权重匹配（标题^3, 标签^2, 描述）
- 搜索结果高亮 + 自动补全建议
- ES 不可用时自动回退 MySQL LIKE 查询，保证搜索可用

### 消息队列
- RabbitMQ 延迟队列实现订单 24h 超时自动取消
- 手动 ACK + 3 次重试机制，保证消息可靠消费

### 工程化
- Docker Compose 编排 8 个服务（MySQL + Redis + MinIO + RabbitMQ + ES + 后端 + 用户端 + 管理端）
- Flyway 管理数据库版本迁移，可追溯可回滚
- GitHub Actions 自动编译 + 测试 + 前端构建
- Knife4j 生成 13 个分组的在线 API 文档

### 代码质量
- 统一分页响应 VO（`PageResult<T>`），消除手写 `HashMap` 拼装分页
- `GlobalExceptionHandler` 覆盖 14 种异常类型
- 全局统一响应格式 `Result<T>`（code + message + data）
- 14 个单元测试覆盖核心业务逻辑

## 部署

### 最低配置

| CPU | 内存 | 硬盘 |
|-----|------|------|
| 2 核 | 4 GB | 40 GB SSD |

> 使用 4GB 服务器时，建议在 `docker-compose.yml` 中将 ES 内存限制降低至 `-Xms256m -Xmx256m`。

### 推荐配置

| CPU | 内存 | 硬盘 |
|-----|------|------|
| 4 核 | 8 GB | 60 GB SSD |

### 生产环境建议

```yaml
# 生产环境额外调优
backend:
  environment:
    JAVA_OPTS: -Xms256m -Xmx512m -XX:+UseG1GC
elasticsearch:
  environment:
    ES_JAVA_OPTS: -Xms512m -Xmx512m
```

## License

MIT

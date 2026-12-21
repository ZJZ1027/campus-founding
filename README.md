# 拾物志 · 校园失物招领

[![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-Token%20%2B%20TTL-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![JPA](https://img.shields.io/badge/Spring%20Data-JPA-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-data-jpa)

登记丢失或拾获的物品，他人发起认领，发布者确认后闭环。  
一套可演示的后端小项目：**MySQL 存业务、Redis 存登录态、拦截器鉴权、认领事务 + 乐观锁**。

```text
注册 / 登录  →  发布失物或拾物  →  他人认领  →  发布者确认或拒绝  →  列表与详情
```

---

## 目录

- [项目亮点](#项目亮点)
- [技术栈](#技术栈)
- [业务流程](#业务流程)
- [快速开始](#快速开始)
- [前端页面](#前端页面)
- [数据模型](#数据模型)
- [接口一览](#接口一览)
- [测试](#测试)
- [用 Docker 起 MySQL](#用-docker-起-mysql)
- [目录结构](#目录结构)
- [设计说明](#设计说明)

---

## 项目亮点

| 能力 | 怎么做的 | 为什么值得讲 |
|------|----------|----------------|
| 登录会话 | UUID Token 写入 Redis，带 TTL | 会话和业务库拆开；过期自动失效 |
| 统一鉴权 | `AuthInterceptor` 拦截 `/api/**` | 身份放在 `request.userId`，接口不必各自验 Token |
| 认领闭环 | `ClaimService.approve` 一个事务 | 确认、改物品状态、拒绝其余申请要么全成功，要么全回滚 |
| 并发控制 | `item.version` + `@Version` | 两人同时确认同一条时，后写的更新失败 |
| 统一响应 | `ApiResult` + `GlobalExceptionHandler` | 成功和业务异常都是同一套 JSON |
| 可演示前端 | 静态页，顶栏分三页 | 不依赖单独前端工程也能走完主流程 |
| 工程化 | README、Git、单测、可选 Docker | 换机器时能按文档把依赖拉起来 |

---

## 技术栈

| 层 | 选型 |
|----|------|
| 运行时 | Java 17 |
| 框架 | Spring Boot 4.1 |
| 接口 | Spring MVC |
| 持久化 | Spring Data JPA + MySQL 8，表结构由 `schema.sql` 维护 |
| 会话 | Redis，`StringRedisTemplate` |
| 校验 | Jakarta Validation |
| 前端 | 原生 HTML / CSS / JS，放在 `src/main/resources/static` |
| 测试 | JUnit 5，`@SpringBootTest` |

MySQL 负责用户、启事、认领。Redis 只负责 `login:token:{uuid} → userId`，不替代业务库。

---

## 业务流程

```mermaid
flowchart LR
  A[注册 / 登录] --> B[Redis 写入 Token]
  B --> C[发布失物或拾物]
  C --> D[他人发起认领]
  D --> E{发布者}
  E -->|确认| F[事务 + 乐观锁]
  E -->|拒绝| G[该条认领变为已拒绝]
  F --> H[物品已认领，其余待审自动拒绝]
```

物品与认领的状态：

```text
item    OPEN ──approve──▶ CLAIMED
claim   PENDING ──▶ APPROVED
                 └──▶ REJECTED
```

`approve` 在同一个事务里做三件事：

1. 当前认领改为 `APPROVED`
2. 对应物品改为 `CLAIMED`（带 `@Version`）
3. 同一物品上其它 `PENDING` 认领改为 `REJECTED`

任一步失败，整笔回滚。

---

## 快速开始

### 环境

| 依赖 | 要求 |
|------|------|
| JDK | 17 |
| Maven | 3.9+（IDEA 自带即可） |
| MySQL | 8，库名 `campus_founding` |
| Redis | 本机 `localhost:6379` |

```text
redis-cli ping     →  PONG
```

### 1. 克隆并打开

用 IDEA 打开**含 `pom.xml` 的这一层**，SDK 选 17，然后 Maven Reload。

### 2. 建库建表

在 MySQL 中执行：

```text
src/main/resources/schema.sql
```

会用到的表：`sys_user`、`item`、`claim`。  
`item.version` 是乐观锁列。旧库如果没有这一列：

```sql
ALTER TABLE item ADD COLUMN version INT NOT NULL DEFAULT 0;
```

### 3. 改配置

编辑 `src/main/resources/application.yml`：

- 数据源账号密码改成你自己的
- Redis 地址默认 `localhost:6379`
- `app.auth.token-prefix`、`app.auth.token-ttl`（默认 `1d`）
- `spring.jpa.hibernate.ddl-auto` 保持 `validate`

公开仓库请不要提交真实密码。本地可用，推送前改成占位值，或把含密码的配置留在本机。

### 4. 启动

主类：`com.example.demo.DemoApplication`  
默认端口：`8080`

打开：

```text
http://localhost:8080/
```

---

## 前端页面

顶栏三个入口，一次只显示一块，避免表单和列表挤在一起。

| 入口 | 页面 |
|------|------|
| 布告栏 | 启事列表 + 右侧详情。可筛选类型和状态，可发起认领、确认或拒绝 |
| 发布启事 | 选择失物 / 拾物，填写标题、描述、地点。发布成功后回到布告栏 |
| 账号 | 登录与注册切换 |

登录成功后，Token 放在请求头 `X-Token`，同时写入浏览器 `localStorage`。  
所以只重启后端、Redis 里的 Key 还在时，刷新页面仍可能显示已登录。点「退出」会清掉浏览器里的会话。

---

## 数据模型

| 表 | 作用 | 关键字段 |
|----|------|----------|
| `sys_user` | 用户 | 用户名、密码、昵称 |
| `item` | 失物 / 拾物 | `type`、`status`、`version` |
| `claim` | 认领申请 | `itemId`、`claimantId`、`status`、说明 |

`login_token` 表是早期预留。当前登录态在 Redis，不依赖这张表。

Redis：

```text
Key     login:token:{uuid}
Value   userId
TTL     app.auth.token-ttl，默认 1 天
```

---

## 接口一览

统一响应：

```json
{ "code": 0, "message": "ok", "data": {} }
```

`code != 0` 表示业务失败，由全局异常处理转换成同一结构。

| 方法 | 路径 | 说明 | 需要登录 |
|------|------|------|----------|
| POST | `/api/auth/register` | 注册 | 否 |
| POST | `/api/auth/login` | 登录，返回 token | 否 |
| GET | `/api/auth/me` | 校验当前 Token，返回 userId / nickname | 是 |
| POST | `/api/items` | 发布启事 | 是 |
| GET | `/api/items` | 列表，可按 `type`、`status` 筛选 | 否 |
| GET | `/api/items/{id}` | 详情 | 否 |
| POST | `/api/claims` | 发起认领 | 是 |
| GET | `/api/claims?itemId=` | 某条启事的认领记录 | 否 |
| POST | `/api/claims/{id}/approve` | 发布者确认 | 是 |
| POST | `/api/claims/{id}/reject` | 发布者拒绝 | 是 |

需要登录的接口带请求头：

```http
X-Token: <登录返回的 token>
```

建议按这个顺序联调：

1. 启动 Redis 和 MySQL，再启动应用
2. 注册两个用户，分别登录
3. A 发布一条失物，B 发起认领，A 确认
4. `redis-cli` 查看 `GET login:token:<token>` 和 `TTL`
5. `DEL` 该 Key 后再访问需登录接口，应提示先登录

---

## 测试

```powershell
mvn -Dtest=AuthServiceRequireUserIdTest test
```

| 测试 | 覆盖点 |
|------|--------|
| `AuthServiceRequireUserIdTest` | Token 不存在时 `requireUserId` 抛出业务异常 |
| `RedisSmokeTest` | Redis 连通冒烟 |
| `DemoApplicationTests` | Spring 上下文能否启动 |

测试配置在 `src/test/resources/application.yml`：

- 数据源用内存 H2，避免测试去连你的 MySQL
- `spring.sql.init.mode=never`（`schema.sql` 含建库语句，不适合直接在 H2 执行）
- 必须带上 `app.auth.token-prefix` 和 `app.auth.token-ttl`，否则 `@Value` 注入失败
- 跑带 Redis 的测试时，本机 Redis 要处于启动状态

---

## 用 Docker 起 MySQL

本机已经有 MySQL 时，继续用本机库即可。想用容器、或换一台电脑时：

```powershell
docker run -d --name mysql-campus -e MYSQL_ROOT_PASSWORD=你的密码 -p 3307:3306 mysql:8
```

这里宿主机端口是 **3307**，避免和本机 MySQL 的 3306 冲突。  
把 `application.yml` 的 JDBC 端口改成 `3307`，密码与上面一致，再执行 `schema.sql`。

```powershell
docker ps
docker start mysql-campus
docker stop mysql-campus
docker logs mysql-campus
```

拉镜像超时时，在 Docker Desktop → Settings → Docker Engine 配置 `registry-mirrors`。  
应用本身仍在本地用 IDEA 启动，Docker 只负责数据库。

---

## 目录结构

```text
src/main/java/com/example/demo
├── DemoApplication.java
├── common/          ApiResult、BusinessException、GlobalExceptionHandler
├── config/          WebMvcConfig、AuthInterceptor
├── user/            注册、登录、Redis Token
├── item/            启事与 @Version
└── claim/           认领、事务、状态流转

src/main/resources
├── application.yml
├── schema.sql
└── static/          index.html、css、js

src/test
├── java/            单测
└── resources/       测试用 application.yml
```

手敲范围和边界说明见 `HANDCODE.md`。

---

## 设计说明

**会话为什么放 Redis**  
登录是否有效要能过期、能主动失效。放 Redis 后，删掉 Key 或等到 TTL，请求就会被拦截器拒绝。这和「只存在进程内存里、一重启就全丢」不一样。

**确认认领为什么要事务**  
一次确认会改认领、改物品、并拒绝同物品上的其它申请。这三步必须一起成功。中途失败就回滚，避免出现「认领已通过，物品却还是开放」的状态。

**乐观锁防的是什么**  
`@Version` 防的是两个人几乎同时确认同一条物品：后提交的更新对不上版本号，不会把前一次结果盖掉。它不替代事务，事务保证步骤一起提交，乐观锁保证并发写不互相覆盖。

**拦截器做了什么**  
除登录、注册和约定放行的查询外，`/api/**` 都要带有效 Token。拦截器查出 `userId` 后往后传，Controller 只处理业务。

---

## 许可证

课程与个人学习项目。代码结构可参考，请勿直接用于生产（密码为明文存储，未做完整权限体系）。

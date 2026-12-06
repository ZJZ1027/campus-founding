# 校园失物招领 · campus-founding

门槛 B 手敲小项目（Spring Boot 4 + JPA + MySQL + Redis）。  
业务一句话：**登记失物/拾物 → 申请认领 → 发布者确认（事务 + 乐观锁）→ 列表查询**。

---

## 一、技术栈

| 项 | 选择 |
|----|------|
| 框架 | Spring Boot 4.1.x、Java 17 |
| Web | `spring-boot-starter-webmvc` |
| 持久化 | Spring Data JPA + MySQL（表用 `schema.sql` 手工建） |
| 登录态 | Redis 存 Token（`login:token:{uuid} → userId`，带 TTL）；拦截器统一鉴权 |
| 校验 | validation + `GlobalExceptionHandler` + `ApiResult` |
| 前端 | `static/` 拾物志页面 |

**分工：** MySQL 保业务数据；Redis 保登录会话（不替代业务库）。

---

## 二、启动前依赖

| 依赖 | 说明 |
|------|------|
| JDK 17 | IDEA Project SDK |
| MySQL 8 | 库名 `campus_founding` |
| Redis | 本机 `localhost:6379`（如 `D:\Redis-6.2.23-Windows-x64-msys2`，先 `start.bat`） |

启动前确认：

```text
redis-cli ping    → PONG
MySQL 服务已运行
```

---

## 三、启动流程（按顺序）

### 1. IDEA 打开方式（重要）

- 打开目录：`D:\Java学习项目\CampusFounding\demo`（必须带 `pom.xml` 这一层）  
- 不要只打开外层 `CampusFounding`  
- Maven home：**Bundled (Maven 3)**  
- Project SDK：**17**  
- Maven 窗口 → **Reload**（改 `pom.xml` 后都要 Reload）

### 2. 建库建表

执行：`src/main/resources/schema.sql`  

确认表：`sys_user`、`item`（含 `version` 乐观锁列）、`claim`、`login_token`（表可保留未用；登录态已改走 Redis）。

若库是旧的、没有 `version` 列：

```sql
ALTER TABLE item ADD COLUMN version INT NOT NULL DEFAULT 0;
```

### 3. 改配置

编辑 `src/main/resources/application.yml`：

- MySQL：`username` / `password`  
- Redis：`spring.data.redis.host` / `port`（默认 localhost:6379）  
- 登录态：`app.auth.token-prefix`、`app.auth.token-ttl`（如 `1d`）  
- `ddl-auto` 保持 `validate`

### 4. 运行

主类：`com.example.demo.DemoApplication`  
端口：`8080`

### 5. 打开前端

```text
http://localhost:8080/
```

**拾物志**：注册/登录、发布、认领、确认/拒绝。  
Token 放请求头 `X-Token`，并存在浏览器 `localStorage`。  
Token 在 Redis；仅重启后端、Redis 未清时，登录态可能仍在（与纯内存 Map 不同）。

---

## 四、表结构与状态机

| 表 | 作用 |
|----|------|
| `sys_user` | 用户 |
| `item` | 失物/拾物；`status=OPEN\|CLAIMED\|CLOSED`；`version` 乐观锁 |
| `claim` | 认领；`status=PENDING\|APPROVED\|REJECTED` |
| `login_token` | 历史预留；当前会话在 Redis |

```text
item:   OPEN → CLAIMED（approve 成功）
claim:  PENDING → APPROVED | REJECTED
```

**事务（`ClaimService.approve`）：** 同一事务内  

1. 本 claim → `APPROVED`  
2. item → `CLAIMED`（`@Version` 防并发覆盖）  
3. 同 item 其它 `PENDING` → `REJECTED`  

失败则回滚。

---

## 五、核心接口

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/api/auth/register` | 注册 | 否 |
| POST | `/api/auth/login` | 登录，返回 token（写入 Redis） | 否 |
| POST | `/api/items` | 发布 | `X-Token` |
| GET | `/api/items` | 列表 | 否 |
| GET | `/api/items/{id}` | 详情 | 否 |
| POST | `/api/claims` | 发起认领 | `X-Token` |
| POST | `/api/claims/{id}/approve` | 确认（事务+乐观锁） | `X-Token`（发布者） |
| POST | `/api/claims/{id}/reject` | 拒绝 | `X-Token`（发布者） |
| GET | `/api/claims?itemId=` | 某物品认领列表 | 否 |

统一返回：`ApiResult`（`code` / `message` / `data`）。

鉴权：`AuthInterceptor` 拦 `/api/**`；放行登录注册；GET 物品/认领列表放行。  
登录发 Token；拦截器只验 Token（查 Redis → `userId`）。

---

## 六、联调建议

```text
1. 启动 Redis、MySQL
2. 启动 DemoApplication
3. POST /api/auth/login → 拿 token
4. redis-cli: GET login:token:<token> 、TTL ...
5. 带 X-Token 发布 / 认领 / approve
6. DEL 该 key 后再访问需登录接口 → 应失败
```

也可用前端拾物志走完主流程。

---

## 七、面试可讲要点

- MySQL 持久化 vs Redis 会话  
- `approve` 事务 + 状态机 + `@Version`  
- 拦截器统一鉴权，身份放 `request.userId`  
- 为何不用长期 H2 内存库做简历演示  

---

## 八、包结构

```text
com.example.demo
├── DemoApplication
├── common/      ApiResult、异常、Advice
├── config/      WebMvcConfig、AuthInterceptor
├── user/        注册登录（Token → Redis）
├── item/        失物拾物
└── claim/       认领（事务重点）
```

手敲边界见 `HANDCODE.md`。学习路线见 `D:\Java学习项目\学习路线-实习准备.md`。

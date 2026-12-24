# README.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概览

`chabst-mall` 是一个电商微服务项目，后端为 Spring Boot 4 + Spring Cloud Alibaba，前端包含 Vue 3 用户端（Vant）与后台管理端两个独立应用。技术栈较新：Java 25、Spring Boot 4.1.0、Spring Cloud 2025.1.2、Spring Cloud Alibaba 2025.1.0.0、Spring AI 2.0.0-M1、Spring AI Alibaba 2.0.0-M1.1、MyBatis-Plus 3.5.16。

无根 `pom.xml`。Maven 聚合工程的父 POM 在 `parent/pom.xml`，模块以相对路径（`<module>../common</module>`）声明。每个服务模块自身的 `pom.xml` 通过 `<relativePath>../parent/pom.xml</relativePath>` 引用父 POM，因此可单独在模块目录内构建。

## 构建与运行

```bash
# 全量编译/打包（在 parent 目录执行，会聚合所有模块）
mvn -f parent/pom.xml clean install

# 单个服务（在其目录内执行；父 POM 通过 relativePath 解析）
cd crm && mvn clean package

# 前端（用户端与管理端是两个独立应用，各自 install / dev / build）
cd front-end/client-front-end && npm install && npm run dev   # 用户端 http://localhost:5173，/gateway 代理到 gateway:8080
cd front-end/admin-front-end && npm install && npm run dev    # 管理端 http://localhost:5174，/gateway 代理到 gateway:8080
cd front-end/client-front-end && npm run build                # 用户端产物 dist/
cd front-end/admin-front-end && npm run build                 # 管理端产物 dist/
```

- 无单元测试目录（`common` 有 `spring-boot-starter-test`，服务未实际编写测试）。两个前端的 `package.json` 都只有 `dev`/`build`/`preview`，无 lint/test 脚本。
- 服务通常从 **IntelliJ IDEA** 运行（存在 `.idea` 与 IDEA MCP 工具配置）。注意：服务对 `common` 的依赖声明为 `<scope>provided</scope>`：`mvn package` 的 Spring Boot fat jar 会打入 `common`（见 `BOOT-INF/lib/common-*.jar`），但 `mvn spring-boot:run` 的 runtime classpath 不包含 provided 依赖，命令行直接运行可能报 `ClassNotFoundException`；IDEA 会把模块依赖（含 provided）放进运行时 classpath。
- 运行前须先 `mvn -f parent/pom.xml install` 将 `common` 与父 POM 安装到本地仓库。
- Docker 一键部署目录：`docker/` 为自包含部署包，包含 `docker-compose.yml`（中间件 + 7 个后端微服务 + Nginx 前端）、`database/` 初始化 SQL、`app/` 后端 jar、`front-end/` 前端产物、`nginx/chabst.conf`（生产反向代理 `/api/` 与 `/ws/` 到 gateway）、`search/init-search.sh`（首次部署自动导入 ES 搜索索引）、`deploy.sh` 与 `docker/.env`，详见下文“一键 Docker 部署”。

## 架构

### 模块与端口

| 模块 | 端口 | context-path | 职责 |
|------|------|--------------|------|
| `gateway` | 8080 | 无（reactive） | Spring Cloud Gateway 网关，JWT 解析、路由 |
| `crm` | 8081 | `/crm` | 用户/会员/管理员、人工客服聊天（WebSocket）、攻略/评论、关注/收藏 |
| `ai` | 8086 | `/ai` | AI 客服 Agent（SSE 对话、RAG、Tool Calling、MCP、多模态、云端 Agent） |
| `oms` | 8082 | `/oms` | 订单、购物车、支付（支付宝/微信）、RabbitMQ、Seata |
| `pms` | 8083 | `/pms` | 商品、品牌、分类、SKU、专题、商品讨论/评论 |
| `search` | 8084 | `/search` | 搜索（Spring Data Elasticsearch） |
| `sms` | 8085 | `/sms` | 营销：优惠券、秒杀、满减、积分 |
| `common` | — | 无主类 | 共享库：配置、拦截器、切面、异常处理、工具类、DTO/常量 |
| `docker/database` | — | — | 各模块 DDL/DML（PostgreSQL，随 Docker 部署自动导入） |
| `front-end` | — | — | Vue 3 + Vite：用户端（Vant，`client-front-end`）与管理端（`admin-front-end`） |

所有后端服务共享同一套分层：`controller → service/impl → mapper`（MyBatis-Plus），跨服务调用用 OpenFeign（`feign` 包），定时任务在 `task` 包。

各服务启动类（`XxxApplication`）必须显式声明 `@EnableDiscoveryClient`、`@EnableFeignClients("com.dongd.<module>.feign")`、`@MapperScan("com.dongd.<module>.mapper")`（仅需数据库的服务）和 `@ComponentScan(basePackages = {"com.dongd.<module>", "com.dongd.common"})` —— 不加 `com.dongd.common` 扫描会导致公共拦截器/切面/配置不生效。

### 网关路由与 context-path 约定（关键）

- 路由定义在 `gateway/src/main/resources/application.yml`，注意 Spring Boot 4 / Spring Cloud Gateway 新命名空间为 `spring.cloud.gateway.server.webflux.*`（含 `routes` 与 `default-filters: StripPrefix=1`）；另有 `discovery.locator` 与单独的 `websocket` 路由（`/api/crm/webSocket/**`）。
- 网关路由 `Path=/api/{service}/** → lb://{service}`，`StripPrefix=1` 剥掉 `/api`，剩余路径进入服务，服务再匹配自身的 `context-path`。
  - 例如前端请求 `/gateway/api/crm/auth/login` →（vite 代理剥 `/gateway`）→ 网关剥 `/api` → `lb://crm/crm/auth/login` → crm 的 `/auth/login`。
- **Feign 调用不走网关**，故 Feign URL 需**显式带上目标服务的 context-path**，例如 `@FeignClient("pms")` 内路径写 `/pms/category/...`（见 `crm/.../feign/PmsFeignService.java`）。

### 认证与授权链路（跨多个文件才能理解）

1. 登录由 `crm` 的 `AuthController`/`AdminController` 完成，返回 JWT（`common` 的 `JwtUtil`，claims 含 `userId`、`userType`，配置项 `jwt.secret`/`jwt.expire`）。
2. **网关** `RefreshGlobalFilter`（`@Order(0)`）解析 `Authorization: Bearer <token>`，把 `userId`、`userType` 作为 Header 透传给下游；白名单路径直接放行。网关**不拒绝**未认证请求（无 token/过期时也只是不带 Header 继续转发），真正的鉴权拦截在服务侧完成。
3. **服务侧** `common/interceptor/AuthInterceptor` 读取 `userId`/`userType` Header，写入 `UserHolder`（ThreadLocal）与 Spring Security 上下文；`@PublicAccess`（类或方法上）标记免鉴权；`@PreAuthorize("hasRole('ADMIN')")` 做方法级鉴权。
4. **内部 Feign 调用**：`FeignRequestInterceptor` 加 `X-Internal-Request: true` 并透传 `userId`；`InternalCallAspect` 拦截所有 `@PreAuthorize`，对内部调用临时赋予 `ROLE_ADMIN` 以绕过权限检查。

### 统一响应与异常

- 所有接口返回 `common/util/Result<T>`（字段 `code`/`message`/`data`），分页用 `PageResult<T>`（`total`/`records`）。
- 全局异常由 `common/handler/` 处理：`GlobalExceptionHandler`（`@Order(0)`，参数校验、数据完整性）、`FinalExceptionHandler`（`@Order(2)`，兜底 `Exception`）、`SecurityExceptionHandler`。按 `@Order` 从低到高匹配。

### 关键跨模块机制

- **点赞/收藏走 Redis 写缓存**：`crm` 的 `InteractionCacheService` 用 Lua 脚本在 Redis 中原子切换点赞/收藏并维护计数增量、待落库队列（Redis key 在 `RedisConstant` 中以 `LIKE_*`/`FAVORITE_*`/`INTERACTION_*` 开头）；`InteractionSyncTask` 每秒调用 `InteractionSyncService` 将计数与收藏关系批量落库。修改点赞/收藏逻辑时需同时考虑缓存、落库队列与数据库一致性，不要只改数据库写入。
- **以图搜图与商品向量**：`pms` 的 `Product`（封面）与 `Photo`（商品图片）含 pgvector `embedding` 列，`ProductServiceImpl` 通过 `VectorUtil` 生成向量并用 `ProductMapper`/`PhotoMapper` 的 `<=>` 相似度查询检索；接口为 `/pms/product/page-by-photo`，批量向量化为 `/pms/product/vectorize-photos`、`/pms/product/vectorize-product-covers`。
- **攻略搜索索引同步**：`crm` 的 `StrategyServiceImpl` 通过 `SearchFeignService`（路径需带 `/search/...` context-path）在攻略新增/删除时同步 `search` 模块的 `EsStrategy` 索引；索引字段含成员昵称/头像快照，`docker/database/DML/sync_strategy_member.sql` 用于存量数据回填。

### 外部基础设施（通过 Nacos 配置中心注入）

Nacos 地址与账号通过环境变量 `NACOS_SERVER_ADDR`、`NACOS_USER`、`NACOS_PASSWORD` 提供，各模块 `application.yml` 中写成 `${NACOS_SERVER_ADDR}`、`${NACOS_USER}`、`${NACOS_PASSWORD}`（不设默认值，未提供时启动失败）。各服务的 `application.yml` 通过 `spring.config.import: nacos:*.yml` 拉取共享配置，按 group 区分：`postgresql.yml` 的 group 按服务分库——`crm` 与 `ai` 用 `group=crm`，`oms` 用 `group=oms`，`pms` 与 `search`（共用商品库）用 `group=pms`，`sms` 用 `group=sms`；其余共享配置多为 `DEFAULT_GROUP`（`redis.yml`、`seata.yml`、`minio.yml`、`openai.yml`、`dashscope.yml`、`jwt.yml`、`openfeign.yml` 等），`gateway` 只导入 `jwt.yml`。修改数据源/中间件连接需改 Nacos 上的配置，而非本地 `application.yml`。使用 `docker/docker-compose.yml` 一键部署时会由 `nacos-init` 任务自动导入 `docker/nacos/configs/` 下的默认配置（已存在则跳过，不覆盖控制台修改）。

### 环境变量（`docker/.env`）

部署相关配置集中在 `docker/.env`（从仓库根目录的 `.env.example` 复制并按目标环境填写；文件含数据库、JWT、AI、支付等密钥，已被 `.gitignore` 忽略，请勿外传或提交到公开仓库）：

- 首次使用：按服务器实际修改 `docker/.env` 中的域名、端口、中间件账号密码、连接池、JWT、AI Key、支付参数等。
- `docker/nacos/configs/` 下的配置为 `${VAR:-默认值}` 模板；`nacos-init` 导入前会用 `docker/.env` 渲染，其中中间件地址固定使用容器内服务名。修改 `docker/.env` 后重新下发配置（会覆盖 Nacos 中已有配置，已在控制台手改过的配置请先确认）：
  ```bash
  ./docker/deploy.sh nacos-sync
  ```
- 启动/停止全套服务（脚本会自动带 `--env-file docker/.env`，在仓库根目录或 `docker` 目录执行均可）：
  ```bash
  ./docker/deploy.sh up
  ./docker/deploy.sh down
  ```
- `docker/docker-compose.yml` 中的端口映射、PostgreSQL/Redis/RabbitMQ/MinIO 账号密码、Nacos 鉴权、Seata 注册地址、后端 `JAVA_TOOL_OPTIONS` 等均读取 `docker/.env`；`docker/seata/application-infra.yml` 也支持 `SEATA_NACOS_ADDR`/`NACOS_USER`/`NACOS_PASSWORD` 覆盖。
- 前端 Vite 只读取各自目录下的 `.env*`，不读取 `docker/.env`，相关说明见 `docker/.env` 末尾注释与前端章节。

### 一键 Docker 部署（中间件 + 后端 + Nginx 前端）

`docker/` 目录是自包含部署包，已包含部署所需的全部文件；只需上传整个 `docker/` 目录到服务器并准备好 `.env`：

- `docker/docker-compose.yml`：全套服务，包含中间件（Nacos、PostgreSQL、Redis、RabbitMQ、Elasticsearch、MinIO、Seata）、7 个后端微服务（挂载 `docker/app/*.jar`）和 Nginx 前端（挂载 `docker/front-end/client`、`docker/front-end/admin`）
- `docker/database/`：PostgreSQL 初始化 SQL（`DDL/`、`DML/`），首次启动自动导入
- `docker/app/`：后端 7 个 jar（`gateway/crm/oms/pms/search/sms/ai`，由 `deploy.sh sync` 同步，已被 `.gitignore` 忽略）
- `docker/front-end/`：前端构建产物（`client/`、`admin/`，由 `deploy.sh sync` 同步，已被 `.gitignore` 忽略）
- `docker/nginx/chabst.conf`：客户端（容器 80）与管理端（容器 81）站点，支持 Vue Router history 回退；`/api/` 代理到 `gateway:8080`，`/ws/` 代理到网关 `/api/` 并支持 WebSocket；关闭 AI SSE 的代理缓冲
- `docker/deploy.sh`：一键启动/查看/重启/同步 Nacos/同步产物/停止脚本
- `docker/seata/application-infra.yml`：Seata Server 配置
- `docker/elasticsearch/Dockerfile`、`docker/postgres/init-databases.sh`、`docker/nacos/`、`docker/search/init-search.sh`：Elasticsearch IK 镜像、数据库初始化、Nacos 配置导入与 ES 搜索索引初始化
- `docker/.env`：环境变量配置（由 `.env.example` 复制生成，含密钥，不提交到仓库）

前置条件：

1. 打包后端（生成 `gateway/crm/oms/pms/search/sms/ai` 下的 `target/<module>-0.0.1-SNAPSHOT.jar`）：`mvn -f parent/pom.xml clean install`
2. 打包前端：`cd front-end/client-front-end && npm run build`、`cd front-end/admin-front-end && npm run build`
3. 在仓库中执行 `./docker/deploy.sh sync`，将最新 jar / dist 同步到 `docker/app`、`docker/front-end`（`up`/`restart` 也会自动同步）
4. 按服务器实际检查 `docker/.env`（由 `.env.example` 复制并按目标环境填写）。`MINIO_EXTERNAL_URL`、`FRONTEND_URL`、支付回调等是浏览器/外部访问地址，需按线上域名修改。
5. Linux 宿主机需先执行 `sudo sysctl -w vm.max_map_count=262144`（Elasticsearch 需要，并写入 `/etc/sysctl.conf` 持久化）。

启动与运维：

```bash
./docker/deploy.sh up              # 启动/更新全部服务（首次会自动构建带 IK 分词器的 Elasticsearch 镜像，并自动导入 ES 搜索索引）
./docker/deploy.sh status          # 查看容器状态及健康检查
./docker/deploy.sh logs gateway    # 查看指定服务日志（gateway/crm/oms/pms/search/sms/ai/nginx 等）
./docker/deploy.sh sync            # 将最新 jar / dist 同步到 docker/app、docker/front-end
./docker/deploy.sh restart         # 更换 jar 或 dist 后重新创建全部容器
./docker/deploy.sh nacos-sync      # 用 docker/.env 覆盖重新导入 Nacos 配置，并重启后端服务
./docker/deploy.sh search-sync     # 强制重新导入 Elasticsearch 搜索索引（商品/会员/攻略）
./docker/deploy.sh down            # 停止并删除容器（保留数据卷）
```

等价手动命令：

```bash
docker compose --env-file docker/.env -f docker/docker-compose.yml up -d
```

若已将整个 `docker/` 目录上传到服务器（无源码构建目录），可直接在 `docker/` 目录内执行 `./deploy.sh up`。

访问地址：

- 客户端：`http://<服务器IP>:${CLIENT_PORT}`（默认 80，域名解析到服务器后可直接通过域名访问）
- 管理端：`http://<服务器IP>:${ADMIN_PORT}`（默认 81，需在云服务器安全组放行）
- 浏览器加载图片走 `MINIO_EXTERNAL_URL`（按 `.env.example` 示例为 `http://<服务器IP>:9000`，9000 端口需对浏览器放行）

说明：

- `docker/docker-compose.yml` 中 `nacos-init` 固定使用容器内服务名（`postgres`/`redis`/`rabbitmq`/`elasticsearch`/`minio`/`nacos`）渲染 Nacos 配置，因此后端与中间件之间走 Docker 内部网络；`MINIO_EXTERNAL_URL` 等对外地址仍沿用 `docker/.env`。
- `SEATA_IP` 需在 `docker/.env` 中填写服务器域名或 IP，后端容器通过 `extra_hosts` 把该地址指向宿主机，从而经宿主机已发布的 8091 端口访问 Seata。修改 `docker/.env` 中的域名时，请同步修改 `docker/docker-compose.yml` 中的 `extra_hosts`。
- 若 Nacos 数据卷中已有旧配置（地址可能仍为旧服务器地址），首次切换到完整 Docker 部署时建议执行一次 `./docker/deploy.sh nacos-sync`（会覆盖 Nacos 中同名配置，控制台手改过的配置请先确认）。
- 首次部署时一次性任务 `search-init` 会自动调用 `search` 服务导入商品/会员/攻略索引（对应索引已有数据则跳过）；需要强制重建时执行 `./docker/deploy.sh search-sync`。
- 内存按 4C8G 服务器配置：中间件约 3.9G（Nacos 768m、PostgreSQL 640m、Redis 384m、RabbitMQ 384m、Elasticsearch 1024m、MinIO 192m、Seata 512m），后端 512m~896m（gateway 512m、crm/pms 768m、oms/search/sms 640m、ai 896m），Nginx 64m；可在 `docker/docker-compose.yml` 中调整 `mem_limit`，JVM 堆参数通过 `docker/.env` 的 `JAVA_TOOL_OPTIONS` 覆盖（默认 `-XX:MaxRAMPercentage=40`，其余留给 Metaspace、直接内存、线程栈等本地内存）。
- 前端 Vite 配置在构建时固化：客户端默认使用 `.env.production`（`VITE_API_BASE_URL=/`、`VITE_WS_URL=/ws`），管理端不配置 `VITE_API_BASE_URL`（为空），构建后由同源 `/api/` 代理访问后端。
- 微信支付如启用，`WECHATPAY_PRIVATE_KEY_PATH` 指向商户私钥 `apiclient_key.pem`；默认容器内没有该文件，需自行放入并挂载到 `oms` 容器（不需要微信支付可忽略）。

## 关键约定

- **DTO 集中在 `common`**：跨服务传输对象放在 `common/src/main/java/com/dongd/common/pojo/dto/{crm,oms,pms,sms}`，各服务不再重复定义；服务内私有的放在各自的 `pojo/vo`、`pojo/qo`。
- **服务接口命名**：接口 `ISomeService` + 实现 `SomeServiceImpl extends ServiceImpl<Mapper, Entity>`；Controller 用 `@RequiredArgsConstructor` 构造器注入。
- **MyBatis-Plus**：实体在 `pojo/entity`，Mapper 直接 `extends BaseMapper<Entity>`，复杂 SQL 写在 `resources/mapper/*.xml`；分页插件已全局配置（`MybatisPlusConfig`，`DbType.POSTGRE_SQL`）；`AutoFillHandler` 负责 create/update 时间字段自动填充。
- **通用常量**在 `common/constant/`（`RedisConstant`、`SecurityConstant`、`SystemConstant`、`PromptConstant`），Redis key 与过期时间集中管理。
- **SQL 脚本**按模块拆分在 `docker/database/DDL/`、`docker/database/DML/`（`crm.sql`、`oms.sql`、`pms.sql`、`sms.sql`）；`ai`、`search` 无独立脚本（`search` 索引由同步/代码维护）。
- **AI 模块**：接口位于 `/ai/ai-agent`（SSE `/chat`）、`/ai/ai-customer-service`（SSE `/chat`、`/knowledge/sync`）、`/ai/ai-media`（`/image`、`/tts`、`/asr`）；RAG 使用 pgvector + `RerankingDocumentRetriever`，会话记忆存 Redis（`RedisChatMemoryRepository`），工具调用见 `CustomerServiceTools`。

## 前端要点

`front-end` 下有两个独立的 Vue 3 单页应用：

- `front-end/client-front-end`：用户端（Vant 4 + Pinia + Vue Router），`npm run dev` 监听 5173；`src/api/*.js` 定义后端接口调用（统一由 `src/utils/request.js` 封装的 axios 实例发出，仅当后端 `code` 为 `200`/"200" 时解包返回 `data`），`src/stores/` 管理状态，`src/utils/websocket.js` 处理客服聊天长连接。
- `front-end/admin-front-end`：后台管理端（Vue Router + axios，无 UI 组件库），`npm run dev` 监听 5174；接口集中在 `src/api/index.js`，通过 Nginx 81 端口（`ADMIN_PORT`）提供访问。

- 开发环境：两个前端的 `request.js` 固定用 `/gateway` 前缀，由各自的 `vite.config.js` 代理到 `VITE_API_PROXY_TARGET || http://localhost:8080` 并剥掉 `/gateway`；客户端 WebSocket 默认直连 `ws://<host>:8081/crm/webSocket`（可用 `VITE_WS_HOST`/`VITE_WS_PORT` 覆盖）。
- 生产环境：客户端必须提供 `VITE_API_BASE_URL`（否则 `request.js` 启动即抛错）与 `VITE_WS_URL`；仓库已有 `.env.production`（`/`、`/ws`），本地与 Docker 部署均使用该文件构建。生产由 Nginx 将 `/api/`、`/ws/` 反向代理到 gateway（见 `docker/nginx/chabst.conf`）。管理端生产环境 baseURL 为 `VITE_API_BASE_URL || ''`，默认留空走同源 `/api/...`（接口路径自带 `/api` 前缀）。
- **页面缓存与导航**：`App.vue` 用 `<keep-alive :include="['Buy', 'Explore', 'Message', 'User', 'SearchScan', 'CategoryDetail', 'BrandDetail']">` 按组件 `name` 缓存页面，这些页面在 `onActivated`/`onDeactivated` 中刷新数据、解绑全局监听，避免在 `onMounted` 里做一次性工作。底部 TabBar 由各页面自行渲染（路由 `meta.showTabBar` 仅作标记）；`meta.restoreScroll` 表示滚动位置由页面自行保存/恢复（全局 `scrollBehavior` 对其返回 `false`）。
- **状态同步**：`App.vue` 启动时注入 `appStore` 并在 WebSocket 收到消息时刷新未读数；`sso-kicked` 自定义事件用于被顶下线时清理登录态。

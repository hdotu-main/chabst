# Chabst-Mall 用户端前端

Chabst-Mall 商城的移动端用户应用，基于 Vue 3 + Vite + Vant 构建，覆盖商品浏览、搜索、购物车、下单支付、优惠券、秒杀、攻略社区、消息与 AI 智能客服等功能。

后台管理端为独立应用，位于 `front-end/admin-front-end`。

## 技术栈

- Vue 3（`<script setup>`）
- Vite 7
- Vue Router 4（HTML5 History 模式）
- Pinia 3
- Vant 4（移动端 UI 组件库）+ `@vant/touch-emulator`
- axios（统一请求封装）
- Sass

## 快速开始

环境要求：Node.js `^20.19.0 || >=22.12.0`。

```bash
cd front-end/client-front-end
npm install
npm run dev       # 默认监听 0.0.0.0:5173
npm run build     # 产物输出到 dist/
npm run preview   # 本地预览构建产物
```

开发环境需要先启动网关及各后端微服务（网关默认 `http://localhost:8080`）。

- `vite.config.js` 将 `/gateway` 代理到 `VITE_API_PROXY_TARGET || http://localhost:8080`，并去掉 `/gateway` 前缀；页面请求路径形如 `/gateway/api/crm/...`，经网关 `/api/{service}/**` 路由到对应服务。
- 登录需要图形验证码，由后端 `GET /crm/auth/captcha` 提供；无现成可用账号时可通过 `/auth/register` 注册新会员。
- 登录后 JWT 保存在 `localStorage` 的 `token` 字段，`userId` 也会写入 `localStorage`。
- 登录成功后自动建立 WebSocket 连接用于实时消息（开发环境默认直连 `ws://<host>:8081/crm/webSocket`，可用 `VITE_WS_HOST` / `VITE_WS_PORT` 覆盖）。

## 环境变量

开发模式使用 Vite 代理，无需配置。生产环境需在构建时提供：

| 变量 | 说明 |
|------|------|
| `VITE_API_BASE_URL` | API 基础路径，生产环境填 `/`（未配置会直接抛错） |
| `VITE_WS_URL` | WebSocket 基础地址，生产环境填相对路径 `/ws` |
| `VITE_APP_TITLE` | 应用标题（预留） |
| `VITE_APP_ENV` | 环境标识（预留） |
| `VITE_API_PROXY_TARGET` | 仅开发环境，Vite 代理目标，默认 `http://localhost:8080` |

仓库中已有 `.env.production`：生产环境（含 Docker 部署），`VITE_API_BASE_URL=/`、`VITE_WS_URL=/ws`。

注意：`src/api/*.js` 中的接口路径已包含 `/api/...` 前缀，因此 `VITE_API_BASE_URL` 不能设为 `/api`，否则请求会变成 `/api/api/...`；`VITE_WS_URL` 应使用相对路径，不要写死 `ws://localhost/ws`。生产环境 Nginx 需将 `/api/` 代理到网关、`/ws/` 代理到 WebSocket（参见 `docker/nginx/chabst.conf`）。

## 目录结构

```
src/
├── api/            # 按业务拆分的接口定义（统一经 src/utils/request.js 发出）
├── stores/         # Pinia 状态：auth（登录态/用户信息）、cart（购物车）、app
├── router/         # 路由表与登录守卫（meta.requireAuth / meta.restoreScroll；meta.showTabBar 仅作标记）
├── pages/          # 页面组件（按路由模块组织，详见下方功能清单）
├── components/     # 通用组件（common：NavBar/TabBar/LoadMore 等；goods：商品卡片与列表）
├── utils/          # request.js（axios 封装）、websocket.js（客服聊天长连接）、image.js、navigation.js
├── styles/         # 全局样式（SCSS）
├── types/          # 类型/常量定义
├── App.vue
└── main.js         # 入口：Pinia、Router、Vant、全局图片加载失败占位图
```

## 功能与页面

| 模块 | 路由 | 说明 |
|------|------|------|
| 购买 | `/` | 底部导航首页，商品推荐/频道入口 |
| 探索 | `/explore` | 发现页（专题、品牌、攻略等） |
| 分类 | `/category`、`/category/:twoId` | 一/二级分类浏览 |
| 品牌/专题/秒杀 | `/brand/:id`、`/subject/:id`、`/flash-sale` | 品牌详情、专题详情、秒杀活动 |
| 商品 | `/product/:id` | 商品详情、规格、评价、收藏、加入购物车 |
| 搜索 | `/search`、`/search/result`、`/search/scan` | 关键词搜索、历史、以图搜图（AI 识货） |
| 攻略社区 | `/strategy/list`、`/strategy/:id`、`/strategy/create` | 商品开箱攻略列表/详情/发布（发布需登录） |
| 购物车 | `/cart` | 需登录，购物车管理 |
| 订单 | `/order/confirm`、`/order/list`、`/order/detail/:id` | 确认订单、订单列表、订单详情与支付 |
| 退货 | `/order/return`、`/order/return-list` | 申请退货、退货退款列表 |
| 优惠券 | `/coupon/center`、`/coupon` | 领券中心、我的优惠券 |
| 收藏/历史 | `/favorite`、`/history` | 我的收藏、浏览历史 |
| 地址 | `/address/list` | 收货地址管理 |
| 消息/客服 | `/message`、`/message/dialogue/:id`、`/message/private-chat/:id`、`/customer-service` | 消息列表、对话/私聊、AI 智能客服（SSE） |
| 个人中心 | `/user` 及 `/user/detail`、`/user/follow`、`/user/fans`、`/user/strategies`、`/user/likes` | 个人资料、关注/粉丝、我的攻略、获赞 |
| 认证 | `/auth/login`、`/auth/register`、`/auth/forgot-password` | 登录、注册、找回密码 |

## 请求与认证约定

- `src/utils/request.js`：axios 实例 `timeout: 15000`；请求自动携带 `Authorization: Bearer <token>`。
- 后端统一响应 `{ code, message, data }`，仅当 `code` 为 `200`/"200" 时返回 `data`，否则弹出 Vant Toast 并 reject（`err.handled = true` 标记已提示）。
- HTTP 401 时清理登录状态并跳转 `/auth/login`；部分请求可传 `skipAuthRedirect: true` 禁用跳转。
- 路由守卫：`meta.requireAuth` 的页面未登录时跳转登录页并携带 `redirect` 参数；已登录访问 `/auth/login` 会跳回首页。
- WebSocket：`src/utils/websocket.js` 管理连接、心跳、重连和“被顶下线”提示，登录后连接，退出/失效时断开。

## 构建与部署

```bash
npm run build
```

产物输出到 `dist/`，需由 Nginx 托管并配置 History 模式回退（`try_files $uri $uri/ /index.html`），同时将 `/api/` 反向代理到网关、`/ws/` 代理到 WebSocket。Docker 部署可参考 `docker/nginx/chabst.conf`（当前一键部署使用 `.env.production` 构建产物）。

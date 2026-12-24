# admin-front-end 后台管理系统

Chabst-Mall 独立的后台管理应用，基于 Vue 3（`<script setup>`）+ Vite + Vue Router 4 + axios，不使用重型 UI 组件库，界面保持最简、功能可用。

用户端应用位于 `front-end/client-front-end`。

## 环境要求

Node.js `^20.19.0 || >=22.12.0`（Vite 7 要求，与用户端一致）。

## 启动

```bash
cd front-end/admin-front-end
npm install
npm run dev          # 默认 http://localhost:5174，/gateway -> http://localhost:8080
npm run build        # 生产构建，产物输出到 dist/
npm run preview      # 本地预览构建产物
```

开发环境请求路径：前端 `/gateway/api/...` -> Vite 代理剥掉 `/gateway` -> gateway `/api/...` -> 各微服务。代理目标可用 `VITE_API_PROXY_TARGET` 覆盖，默认 `http://localhost:8080`。

## 环境变量

| 变量 | 说明 |
|------|------|
| `VITE_API_PROXY_TARGET` | 仅开发环境，Vite `/gateway` 代理目标，默认 `http://localhost:8080` |
| `VITE_API_BASE_URL` | 生产环境 API 基础路径；仓库未提供 `.env.production`，默认空字符串，走同源 `/api/...` |

注意：`src/api/index.js` 中的接口路径已包含 `/api` 前缀（如 `/api/crm`、`/api/pms`），因此生产环境不要将 `VITE_API_BASE_URL` 设为 `/api`，否则请求会变成 `/api/api/...`；留空即可由同源 Nginx 代理到网关。

## 构建与部署

`npm run build` 产物输出到 `dist/`，由 Nginx 托管并配置 Vue Router History 模式回退（`try_files $uri $uri/ /index.html`），同时将 `/api/` 反向代理到网关。一键 Docker 部署中，管理端与客户端共用同一个 Nginx 容器：容器 81 端口（宿主机 `ADMIN_PORT`，默认 81）提供管理端，配置见 `docker/nginx/chabst.conf`。

## 登录与认证

- 登录需要图形验证码（`GET /api/crm/admin/captcha`），成功后 token 保存在 `localStorage` 的 `admin_token`，管理员信息保存在 `admin_info`。
- `src/utils/request.js` 会自动携带 `Authorization: Bearer <token>`；后端统一响应 `{ code, message, data }`，仅 `code` 为 `200`/"200" 时返回 `data`，其余弹出 toast 并 reject。
- HTTP 401 或业务 `code` 为 401 时清理登录态并跳转 `/login`；路由守卫对非公开页面检查 `admin_token`，未登录时跳转登录页。
- 顶栏可修改当前管理员密码、退出登录；`adminApi.logout` 会通知后端注销。

## 测试账号

管理员账号见 `docker/database/DML/crm.sql`（`admin01` ~ `admin10`，密码以 MD5 哈希存储），登录需输入图形验证码。

## 预设数据

数据库已有脚本 `docker/database/DML/*.sql` 提供的基础测试数据（240+ 商品、56 订单、24 优惠券、49 攻略、10 管理员等），后台列表可直接查看。

其中已包含后台管理测试用的预设数据：4 个测试会员（`preset_user1 ~ preset_user4`）和运费模板地区规则。

表单中的“填入示例数据”按钮（预设值定义在 `src/presets.js`）可直接填充可保存的示例数据，便于测试新增功能。

## 目录结构

```
src/
├── api/index.js    # 全部后端接口（按 crm/pms/oms/sms/search/ai 分组）
├── views/          # 页面组件（与 router.js 一一对应）
├── components/     # Modal.vue、Pager.vue
├── utils/          # request.js（axios 封装）、ui.js（toast）、form.js
├── router.js       # 路由表与登录守卫
├── presets.js      # 表单“填入示例数据”预设
├── App.vue         # 侧边栏布局、顶栏（修改密码/退出登录）
└── main.js         # 入口
```

## 功能模块

- 数据概览（会员、攻略、商品、订单、优惠券等统计）
- 会员管理（列表、积分调整）
- 攻略管理（分页检索、详情、人工审核通过/标记违规、批量删除）
- 商品管理（分页检索、新增/编辑、图片上传、批量上下架/新品/推荐/预告/删除）
- 分类、品牌、专题（含关联商品）、属性、SKU库存、商品讨论
- 订单管理（筛选、详情、发货、关闭、删除、状态更新）
- 退货管理（审核通过并退款、拒绝、状态流转、删除）
- 运费模板、发货地址
- 优惠券、秒杀活动/场次/商品、满减与阶梯价、积分设置
- 管理员管理（分页、新增、编辑、重置密码、删除、修改当前密码）
- 搜索与知识库（ES 商品/会员/攻略导入与清空、AI 客服知识库同步）

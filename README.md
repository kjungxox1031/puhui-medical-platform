# 普惠互联网医院（puhui）

> 面向「预约挂号 + 在线问诊 + 门诊缴费」的互联网医院平台：患者端提供微信小程序、移动端 H5 与 PC 网页版三种形态，配套医院端管理后台、平台运营后台，以及 9 个 Spring Cloud 微服务。

---

## 一、项目简介

线下就医的三类典型痛点：

1. **挂号难** —— 热门科室号源紧张，只能清晨到院排队，仍可能挂不到号。
2. **流程碎** —— 挂号、缴费、取号、开单、开票分散在不同窗口，患者反复往返。
3. **信息不对称** —— 不清楚该挂哪个科、哪位医生擅长什么，容易挂错科、重复排队。

平台把「号源、科室、医生、缴费、问诊、票据」搬到线上，让患者在手机上完成
「选医院 → 选科室 → 选医生 → 选号源 → 选就诊人 → 选支付方式 → 支付 → 取号就诊」全流程，
并提供在线图文问诊与门诊缴费、电子发票能力。

平台侧负责医院接入、排班监管、订单与问诊管理、用户与认证审批、数据看板；
医院侧负责维护本院信息、科室、排班，接收订单并回写支付 / 取消状态。

---

## 二、系统构成

| 端 | 说明 | 访问地址 | 端口 |
| --- | --- | --- | --- |
| 患者端小程序 | 预约挂号、在线问诊、门诊缴费、就诊人管理 | 微信开发者工具导入 `puhui-miniprogram` | — |
| 患者端 H5 | 移动端 Web 版，进入即移动端首页 | <http://localhost:8090/app> | 8090 |
| 患者端网页版 | PC 端门户（医院列表、排班、科室、公告、订单、就诊人） | <http://localhost:8093/portal/> | 8093 |
| 平台运营后台 | 看板、订单、医生、问诊、用户、认证、医院设置、字典、公告、系统 | <http://localhost:8091> | 8091 |
| 医院端后台 | 本院信息、科室、排班维护，订单接收与状态回写 | <http://localhost:8092>（反代 9998） | 8092 / 9998 |
| API 网关 | 统一入口、路由转发、鉴权过滤、接口文档导航 | <http://localhost:8080> | 8080 |

### 2.1 H5 与网页版为什么分两个端口

两者共用同一份 Nuxt 打包产物（`puhui-site/dist`），但**默认入口不同**，由 Nginx 的两个 server 块分别定义：

| 端口 | 根路径行为 | 适用 |
| --- | --- | --- |
| 8090 | `302 → /app` | 手机 / 移动端访问，直接进入 H5 |
| 8093 | `302 → /portal/` | PC 浏览器访问，直接进入门户首页 |

因此「H5 和网页版」在**入口层面完全隔离**，可同时演示、互不影响；页面代码仍是同一套（`ssr: false`，纯 SPA）。

---

## 三、技术栈

| 层次 | 技术 |
| --- | --- |
| 基础框架 | Spring Boot、Spring Cloud（Gateway、OpenFeign、Alibaba Nacos、Sentinel、Task） |
| 持久层 | MyBatis-Plus、MySQL |
| 文档型存储 | MongoDB（在线问诊会话与消息） |
| 缓存 | Redis（验证码、字典、号源、token） |
| 消息队列 | RabbitMQ（下单异步更新号源 + 短信通知、订单状态回写、就诊提醒） |
| 对象存储 | 阿里云 OSS（医院 logo、认证材料、问诊图片） |
| 接口文档 | Swagger2（springfox） |
| 定时任务 | Spring Cloud Task（就诊提醒、问诊超时关闭 / 退费） |
| 运营后台 | Vue 2 + Element UI 2.12 + Axios + Webpack 4 |
| 医院端后台 | Spring Boot + Thymeleaf |
| 患者端前端 | Nuxt 2（SPA 模式）+ Element UI + china-division（省市区街道四级数据） |
| 小程序 | 微信原生小程序 |
| 运维 | Docker、Docker Compose、Nginx 1.27 |
| 其他 | Lombok、HTTPClient、JWT |

---

## 四、后端服务与端口

| 服务 | 职责 | 端口 | 容器名 |
| --- | --- | --- | --- |
| service-gateway | 统一网关、路由、鉴权过滤、文档导航 | 8080 | puhui-service-gateway |
| service-hosp | 医院、科室、排班、医生、问诊、小程序业务接口 | 8201 | puhui-service-hosp |
| service-cmn | 数据字典、公告 | 8202 | puhui-service-cmn |
| service-user | 用户、就诊人、微信登录、实名认证 | 8150 | puhui-service-user |
| service-msm | 短信验证码 | 8204 | puhui-service-msm |
| service-oss | 文件上传（OSS） | 8205 | puhui-service-oss |
| service-order | 预约订单、支付、退款、微信下单 | 8206 | puhui-service-order |
| service-task | 定时任务调度（就诊提醒） | 8207 | puhui-service-task |
| service-statistics | 预约统计 | 8208 | puhui-service-statistics |
| hospital-side | 医院端管理后台 | 9998 | puhui-hospital-side |

中间件容器：`puhui-mysql`、`puhui-mongo`、`puhui-redis`、`puhui-nacos`、`puhui-rabbitmq`（**不在本仓库 compose 中定义**，需预先创建）；`puhui-nginx` 由 `docker-compose-nginx.yml` 创建。全部容器统一挂在 `puhui-net` 网络下。

---

## 五、业务主线

### 5.1 预约挂号

```text
选择医院 → 选科室（大科室/子科室）→ 选医生 → 选日期时段 → 选号源
        → 选就诊人 → 生成订单（待支付）→ 选支付方式 → 支付成功（已预约）
        → 就诊当日到院 → 出示就诊码签到 → 就诊 → 医生开检查单/药品
        → 门诊缴费 → 缴费完成自动开具电子发票
```

关键规则：

- 号源按「上午 / 下午」分列展示，余号为 0 置灰不可选；提交订单时二次校验，避免超卖。
- 退号需校验 `quitDay` + `quitTime` 计算的截止时刻，超时不可退；已支付订单退号触发退款并回补号源。
- 支付前**必须先选择支付方式**，目前支持「微信支付」与「就诊卡余额」，支付方式落库到缴费单 `payWay` 字段。

### 5.2 在线问诊（接诊后才可发消息）

```text
提交症状+图片 → 待支付 → 支付成功 → 生成待接诊问诊单
              → 医生在运营后台点击「接诊」→ 已接诊 → 双方可发送消息
              → 医生「完成」→ 已结束 / 超时自动关闭
```

关键规则：

- **支付成功后不会自动打开问诊会话**，只跳转问诊订单详情；会话入口需等待医生接诊。
- 只有状态为「已接诊」时才允许发送消息，待接诊阶段发送按钮禁用并提示「医生接诊后可发送消息」。
- 问诊单状态码：`0 待接诊 / 1 问诊中 / 2 已完成 / 3 已取消`；H5 侧以 5 秒轮询刷新接诊状态。
- 超时规则：待接诊超 3 天自动取消（不退款）；问诊中超 48 小时且医生已回复自动完成；医生未回复自动取消并退款。

### 5.3 就医消息按业务节点逐步生成

不再一次性生成全部消息，而是按真实业务节点追加，时间戳来自订单 / 缴费 / 签到记录：

| 顺序 | 节点 | 触发条件 | 消息标题 |
| --- | --- | --- | --- |
| 1 | 下单 | 订单创建 | 预约挂号订单已生成 |
| 2 | 缴费 | 订单支付成功 | 预约成功通知 / 在线问诊开通通知 |
| 3 | 导诊 | 缴费后 | 导诊提醒（提前 15 分钟到分诊台报到） |
| 4 | 就诊当日 | 就诊日期 = 今天（仅线下） | 就诊提醒（到院后使用就诊码或就诊卡签到） |
| 5 | 到院签到 | 点击「签到」后 | 签到成功提醒（留意叫号屏） |
| 6 | 缴费完成 | 门诊缴费单已缴费 | 电子发票已开具 |

补充说明：

- 未支付订单只产生第 1 条消息，不展示「预约成功」。
- 取消 / 退号单独生成「订单已取消」或「退号退费成功」消息。
- 签到状态本地记录在 `localStorage` 的 `med_checkin_{orderId}` 键，无需后端改造即可演示签到节点。
- 电子发票在缴费成功时写入 `invoiceTime`，作为「已开具」标识。

---

## 六、快速启动

### 6.1 前置条件

- Docker / Docker Compose
- JDK 8、Maven（**必须**，compose 镜像由本地 `target/*.jar` 构建，需先编译）
- Node.js 12+（重新构建前端时需要）
- 微信开发者工具（调试小程序时需要）

### 6.2 启动顺序

```powershell
cd D:\puhui

# 0) 中间件：MySQL / MongoDB / Redis / Nacos / RabbitMQ
#    这 5 个容器（puhui-mysql / puhui-mongo / puhui-redis / puhui-nacos / puhui-rabbitmq）
#    不在本仓库的 compose 文件中定义，需预先创建并运行；compose 只负责业务服务。
docker ps --format "{{.Names}}"   # 先确认中间件已存在

# 1) 编译后端（compose 通过 Dockerfile 复制 target 下的 jar）
mvn clean package -DskipTests
# hospital-side 独立工程，不在父 pom 的 modules 中，需单独打包
mvn -f hospital-side/pom.xml clean package -DskipTests

# 2) 后端全部微服务 + 医院端
docker compose -f docker-compose.yml up -d --build

# 3) Nginx 静态站点（H5 8090 / 运营后台 8091 / 医院端 8092 / 网页版 8093）
docker compose -f docker-compose-nginx.yml up -d
```

> - 若中间件容器不存在，需先自行创建（镜像、数据卷、`puhui-net` 网络需与业务服务一致，业务服务通过 `puhui-nacos:8848` 注册发现）。
> - Nginx 配置或端口有变更时必须 **重建容器**（`up -d` 会自动 recreate）；仅改页面静态文件无需重启，刷新浏览器即可。
> - `hospital-side` 也由 `docker-compose.yml` 构建，与微服务一同启动。

### 6.3 健康检查

```powershell
powershell -ExecutionPolicy Bypass -File scripts\smoke.ps1
```

### 6.4 小程序

用微信开发者工具导入 `puhui-miniprogram` 目录。`app.json` 已开启组件按需注入（`lazyCodeLoading: requiredComponents`），`project.config.json` 已忽略 `__MACOSX` 与 `._*` 残留文件。

---

## 七、前端说明

| 工程 | 目录 | 开发命令 | 产物 | 说明 |
| --- | --- | --- | --- | --- |
| 患者端 H5 / 网页版 | `puhui-site` | `npm run dev`（3000） | `npm run generate` → `dist` | Nuxt 2 SPA，Nginx 直接托管 `dist` |
| 运营后台 | `platform-side` | `npm run dev`（9531） | `dist` | Vue2 + Element UI |
| 医院端后台 | `hospital-side` | Spring Boot 启动 | jar | Thymeleaf 页面，9998 |

### 7.1 患者端（puhui-site）

- 路由：`/app`（H5 移动端）、`/portal`（PC 网页版），其余为医院 / 科室 / 订单 / 就诊人 / 公告等公共页面。
- 省市区街道选择使用 `china-division` 的 `pcas.json` 四级数据，通过 `components/MpPicker.vue` 实现底部弹窗式四级联动下拉，支持把已有文本地址反解析回显。
- 旧门户样式通过 `puhui-site/tools/legacy-css-scope.js` 统一加 `.legacy-app` 命名空间前缀，避免与小程序风格样式互相污染。
- 修改源码后需重新 `npm run generate` 并同步 `dist`，Nginx 挂载的是 `dist` 目录。

### 7.2 运营后台（platform-side）

- 菜单：运营看板 / 预约统计、预约挂号管理、医生管理、在线问诊管理、用户管理（含认证审批）、医院设置管理（医院设置、医院列表、科室信息、排班）、数据管理（字典、公告）、系统管理（管理员、角色）。
- 全局请求超时 `15000ms`（原 5000ms 在冷启动 / 网络抖动时易误报 `timeout of 5000ms exceeded`）。
- 问诊列表操作列按钮等宽：3 个按钮与 2 个按钮的行总宽一致，2 个按钮时间隙自动放大。
- ⚠️ **构建注意**：仓库中缺少 `build/build.js` 与 `build/webpack.prod.conf.js`，`npm run build` 无法执行；`npm run dev` 正常。当前线上由 `platform-side/dist` 静态托管，如需改打包产物请补齐这两个构建入口文件后重新构建。

---

## 八、API 文档

使用 **Swagger2（springfox）**，各服务的文档界面**直连服务端口**访问；网关 8080 只提供一个「服务文档导航页」，不代理 springfox 界面。

### 8.1 Swagger UI 入口

| 服务 | Swagger UI |
| --- | --- |
| service-hosp | <http://localhost:8201/swagger-ui.html> |
| service-cmn | <http://localhost:8202/swagger-ui.html> |
| service-user | <http://localhost:8150/swagger-ui.html> |
| service-msm | <http://localhost:8204/swagger-ui.html> |
| service-oss | <http://localhost:8205/swagger-ui.html> |
| service-order | <http://localhost:8206/swagger-ui.html> |
| service-task | <http://localhost:8207/swagger-ui.html> |
| service-statistics | <http://localhost:8208/swagger-ui.html> |
| hospital-side | <http://localhost:9998/swagger-ui.html> |

网关导航页（一页列出全部服务文档入口）：

<http://localhost:8080/swagger-ui.html>

> 导航页链接按**当前访问地址**自动生成：用 `http://192.168.x.x:8080` 打开，链接会变成 `http://192.168.x.x:8201/...`，局域网其他机器可直接点开。识别顺序为 `X-Forwarded-Host` → `Host`，并对 host 做白名单校验，避免 Host 头注入。

Nginx 统一入口（前端站点同端口访问文档）：<http://localhost:8090/swagger-ui.html>、<http://localhost:8091/swagger-ui.html>。

### 8.2 分组说明

除 hospital-side 外，各服务在 `common/service_util` 的 `Swagger2Config` 中统一提供两个分组：

| 分组 | 路径前缀 | 说明 |
| --- | --- | --- |
| `webApi` | `/api/**` | 小程序 / 患者端调用的对外接口 |
| `adminApi` | `/admin/**` | 运营后台调用的管理接口 |

> springfox 开启分组后，`/v2/api-docs` **必须带 `?group=webApi` 或 `?group=adminApi`**，不带 group 直接访问会返回 404（不是服务异常）。

### 8.3 JSON 描述文件（可导入 Postman / Apifox）

```text
http://localhost:8201/v2/api-docs?group=adminApi
http://localhost:8201/v2/api-docs?group=webApi
http://localhost:8150/v2/api-docs?group=adminApi
http://localhost:8207/v2/api-docs?group=webApi
http://localhost:9998/v2/api-docs?group=webApi
```

查询某服务有哪些分组：`http://localhost:8201/swagger-resources`

### 8.4 医院 HIS 对接接口规范

面向医院信息系统（HIS）的签名式对接接口（MD5 验签、`/api/hosp/saveHospital` 等），见
[docs/医院对接接口规范.md](docs/医院对接接口规范.md)：9 章、11 个接口（平台 8 + 医院 3），含签名算法、中文参数释义、请求 / 返回示例、错误码表与联调排错清单。

---

## 九、接口约定

### 9.1 网关路由

| 路径前缀 | 转发目标 |
| --- | --- |
| `/*/hosp/**` | service-hosp |
| `/*/cmn/**` | service-cmn |
| `/*/user/**` | service-user |
| `/*/msm/**` | service-msm |
| `/*/ucenter/**` | service-user（微信登录） |
| `/*/oss/**` | service-oss |
| `/*/order/**` | service-order |
| `/*/statistics/**` | service-statistics |
| `/api/init`、`/api/register`、`/api/triage`、`/api/slots`、`/api/pay`、`/api/consult/**` | service-hosp（小程序业务） |
| `/api/login/**` | service-user（小程序登录） |
| `/api/task/**` | service-task（任务查询 / 手动触发 / 健康检查） |

### 9.2 统一返回结构

```json
{
  "code": 200,
  "message": "成功",
  "data": {}
}
```

### 9.3 鉴权

- 登录成功后签发 JWT，前端请求头携带 `token`。
- 网关 `AuthGlobalFilter` 拦截 `/**/inner/**` 内部接口，禁止外部直接访问。
- `/api/**/auth/**` 为用户态接口，需登录后访问。

---

## 十、状态字典

| 字典 | 取值 |
| --- | --- |
| 预约订单状态 `orderStatus` | 0 预约成功待支付 / 1 已支付 / 2 已取号 |
| 支付状态 `paymentStatus` | 1 支付中 / 2 已支付 |
| 退款状态 `refundStatus` | 1 退款中 / 2 已退款 |
| 实名认证 `authStatus` | 0 未认证 / 1 认证中 / 2 认证成功 / -1 认证失败 |
| 在线问诊 `status` | 0 待接诊 / 1 问诊中 / 2 已完成 / 3 已取消 |
| 缴费单 `status` | 待缴费 / 已缴费 |
| 支付方式 `payWay` | 微信支付 / 就诊卡余额 |
| 排班时段 `workTime` | 0 上午 / 1 下午 |
| 签到 | 前端 `localStorage` 键 `med_checkin_{orderId}` 记录签到时间戳 |

---

## 十一、目录结构

```text
puhui/
├── common/                 # 公共模块
│   ├── common_util/        # 结果封装、异常、常量、JWT 工具
│   ├── service_util/       # 服务层公共配置（含 Swagger2Config）
│   └── rabbitMQ_util/      # RabbitMQ 封装
├── model/                  # 实体与枚举（Hospital / Schedule / OrderInfo / Consultation / MpBill ...）
├── service/                # 后端微服务
│   ├── service_hosp/
│   ├── service_user/
│   ├── service_cmn/
│   ├── service_msm/
│   ├── service_oss/
│   ├── service_order/
│   ├── service_task/
│   └── service_statistics/
├── service_client/         # Feign 客户端（hosp / user / cmn / order）
├── service_gateway/        # Spring Cloud Gateway
├── hospital-side/          # 医院端后台（Spring Boot + Thymeleaf，9998）
├── platform-side/          # 运营后台（Vue2 + Element UI，8091）
├── puhui-site/             # 患者端 H5 / 网页版（Nuxt 2，8090 / 8093）
├── puhui-miniprogram/      # 患者端微信小程序
├── deploy/nginx/           # Nginx 配置（四端静态站点 + /api/ 反代网关）
├── docs/                   # 需求文档、医院对接接口规范
├── scripts/                # 冒烟、缺陷注入、缺陷验证脚本
├── tools/                  # 辅助脚本：mp2vue.js（小程序页面转 Vue）、check-mp.js（模板事件绑定自检）
├── sql/                    # 初始化脚本（表结构、初始化数据、MongoDB 数据）
├── .github/workflows/      # CI / CD 流水线（GitHub Actions）
├── docker-compose.yml      # 本地开发（现场编译 jar）
├── docker-compose.ci.yml   # 部署（只拉镜像，版本由 TAG 控制）
└── docker-compose-nginx.yml
```

---

## 十二、脚本工具

| 脚本 | 用途 |
| --- | --- |
| `scripts/smoke.ps1` | 全链路接口冒烟（只读为主，仅写 1 笔挂号 + 1 笔支付，跑完自动清理；有 FAIL 时以非 0 退出） |
| `scripts/deploy.ps1` | 按 commit sha 部署：拉镜像 + 重启 + 等网关 + 冒烟，附回滚命令 |
| `scripts/bug-inject.ps1` | 向环境注入 39 个真实高频缺陷（含运营后台前端 8 个），支持 `List / Status / Apply / Revert` |
| `scripts/bug-verify.ps1` | 注入后复现验证，输出 `REPRO / OK / MASKED` 判定 |
| `scripts/BUG-INJECT-使用说明.md` | 缺陷注入操作手册 |

```powershell
# 查看全部缺陷目录（含现象 / 复现 / 根因）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action List

# 注入运营后台前端缺陷（秒级生效，刷新浏览器即可）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 32,33,34,35,36,37,38

# 全量还原
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert
```

---

## 十三、文档索引

| 文档 | 说明 |
| --- | --- |
| [docs/需求文档.md](docs/需求文档.md) | 产品需求文档（PRD）：业务全景、角色、功能需求、业务规则、状态机、非功能需求、验收要点 |
| [docs/医院对接接口规范.md](docs/医院对接接口规范.md) | 医院 HIS 对接接口（签名算法、平台接口、医院接口、错误码） |
| [scripts/BUG-INJECT-使用说明.md](scripts/BUG-INJECT-使用说明.md) | 缺陷注入与还原命令手册 |
| [platform-side/README-zh.md](platform-side/README-zh.md) | 运营后台工程说明 |
| [puhui-site/README.md](puhui-site/README.md) | 患者端前端工程说明 |

---

## 十四、常见问题

**Q1：打开 `http://localhost:8090/` 直接进了手机版 H5，网页版在哪？**
8090 的根路径被定义为 `302 → /app`，服务于移动端。PC 网页版入口是 **<http://localhost:8093/>**（`302 → /portal/`），两者共用同一份打包产物但默认入口不同。

**Q2：改了 `platform-side/src` 的样式，刷新页面却没变化？**
浏览器加载的是 Nginx 挂载的 `platform-side/dist`，不是源码。要么补齐构建入口重新打包，要么直接同步修改 `dist` 产物。同理，`puhui-site` 改源码后需 `npm run generate`。

**Q3：运营后台偶尔弹 `timeout of 5000ms exceeded`？**
已把全局超时从 5000ms 放宽到 15000ms。看板会并发请求 7 个接口，冷启动首请求（如 `hospital/list`）耗时偏高时，原阈值容易误判超时。

**Q4：Swagger 页面空白 / 一直转圈？**
先打开 <http://localhost:8080/swagger-ui.html> 导航页，再点进对应服务；调试接口请直连**服务端口**（8201、8150 等）。`/v2/api-docs` 记得带 `?group=webApi`。

**Q5：科室下没有医生可选？**
先确认该医院已上传科室与排班；`DepartmentServiceImpl.findDoctorList` 已补全实现，若仍为空说明该科室当前确实没有排班医生，需由医院端补排班。

**Q6：小程序上传失败，提示 `__MACOSX/._app.js` 解析错误？**
Mac 打包残留的 AppleDouble 文件被计入小程序包，已通过 `project.config.json` 的 `packOptions.ignore` 忽略，清理目录后重新导入即可。

**Q7：接口返回 401 / 页面大面积空白？**
检查请求头是否携带 `token`；若执行过缺陷注入，确认是否注入了 BUG-39（请求头漏带 token，全站 401）。

**Q8：容器名从 `yygh-*` 改成 `puhui-*` 后旧服务连不上？**
重命名时已为容器保留旧别名（`docker network connect --alias 旧名`），新旧名称均可解析；新增容器请同步维护别名。

**Q9：同一局域网内其他电脑 / 手机能访问吗？**
能。compose 的端口映射是 `8080:8080` 形式，发布到宿主机所有网卡。

```powershell
ipconfig                      # 取本机 IPv4，例如 192.168.1.23
# 其他机器访问 http://192.168.1.23:8080/swagger-ui.html，导航页链接会自动变成该 IP

# 若被 Windows 防火墙拦截，管理员 PowerShell 放行：
netsh advfirewall firewall add rule name="puhui" dir=in action=allow protocol=TCP localport=8080,8090,8091,8092,8093,8150,8201,8202,8204,8205,8206,8207,8208,9998
```

**Q10：不同 WiFi / 外网能访问吗？**
默认不能，私有网段（192.168.x.x / 10.x.x.x）无法被公网路由。需要跨网时用路由器端口映射、内网穿透（frp / ngrok / Cloudflare Tunnel）或把整套 compose 部署到云主机。注意：本项目鉴权只在网关做 `token` 校验，后台大量接口没有细粒度权限，**不要把 8080 / 8091 / 9998 直接暴露到公网**。

## 十五、CI/CD 流水线

流水线用 GitHub Actions，仓库地址即 `github.com/kjungxox1031/puhui-medical-platform`，无需自建 CI 服务器。

### 15.1 文件与分工

| 文件 | 作用 |
| --- | --- |
| `.github/workflows/ci.yml` | 提交/PR 时校验：后端编译 + 单测 + hospital-side 独立编译 + 产物齐全 + 前端构建 + Nginx 配置语法 |
| `.github/workflows/cd.yml` | 合并到 `main` 后：编译 → 构建 10 个镜像 → 推送 GHCR → 部署/提示 |
| `docker-compose.ci.yml` | 部署用编排文件，只有 `image:` 没有 `build:`，镜像版本由 `${TAG}` 控制 |
| `scripts/deploy.ps1` | 本机一键部署：拉镜像 + 重启 + 等待网关 + 冒烟 + 输出回滚命令 |

本地开发仍用 `docker-compose.yml`（现场编译），互不影响。

### 15.2 触发时机

```text
feature 分支 push / PR  →  CI（只校验，不部署）
合并到 main            →  CD：编译 → 推镜像 → 部署
```

### 15.3 这条流水线为什么这么写

三个和普通项目不一样的地方，都是本仓库的实际约束：

| 约束 | 具体表现 | 流水线里的处理 |
| --- | --- | --- |
| **jar 命名不统一** | 多数是 `xxx-0.0.1-SNAPSHOT.jar`，但 `service-cmn.jar`、`service-hosp.jar`、`hospital-side.jar` 是 `finalName` 自定义 | 每个服务在矩阵里显式声明 `jar:` 路径，不用通配符猜 |
| **hospital-side 不在父 reactor** | 它的 parent 是 `spring-boot-starter-parent`，不是 `puhui_parent` | 主 reactor 构建完后再 `mvn -f hospital-side/pom.xml package` |
| **前端是 webpack 4 / Nuxt 2** | 新版 Node 会报 `ERR_OSSL_EVP_UNSUPPORTED` | 用 Node 22 + `NODE_OPTIONS=--openssl-legacy-provider`（与本机验证过的组合一致） |
| **compose 里原本是 `build:`** | 测试机现场编译，慢且不可回滚 | CD 改成推镜像，部署机只 `pull`，按 commit sha 打 tag |

### 15.4 首次启用要做的 4 件事

1. **开放 GHCR 写权限**：仓库 `Settings → Actions → General → Workflow permissions` 选 *Read and write permissions*。
2. **（可选）自动部署开关**：`Settings → Variables → Actions` 新增 `ENABLE_DEPLOY=true`，并注册一台 Windows self-hosted runner。不设置时，CD 只推镜像并在 Summary 里打印部署命令。
3. **（可选）私有镜像拉取凭据**：若把 GHCR 包设为私有，配 `secrets.GHCR_PAT`（带 `read:packages`），`deploy.ps1` 会自动 `docker login`。
4. **测试机准备**：中间件 5 个容器（mysql / mongo / redis / nacos / rabbitmq）不在 compose 中，需预先运行；`puhui-net` 网络不存在时脚本会自动创建。

### 15.5 部署与回滚

```powershell
# 部署指定版本（建议用 commit sha）
powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d

# 只校验编排文件，不实际部署
powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d -DryRun

# 跳过冒烟
powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d -SkipSmoke

# 回滚到上一个版本
powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag <上一个 sha>
```

`deploy.ps1` 流程：校验网络 → （可选）登录 GHCR → `compose pull` → `compose up -d` → 轮询 `8080/swagger-ui.html` 直到 200 → 跑 `scripts\smoke.ps1` → 打印容器状态与回滚命令。冒烟出现 FAIL 时以非 0 退出，流水线会红。

### 15.6 手动等价命令

```powershell
$env:REGISTRY = 'ghcr.io/kjungxox1031/puhui-medical-platform'
$env:TAG = 'a1b2c3d'
docker compose -f docker-compose.ci.yml pull
docker compose -f docker-compose.ci.yml up -d --remove-orphans
```
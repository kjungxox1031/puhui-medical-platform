# pages

患者端路由页面，目录结构即路由结构（Nuxt 文件路由）。同一份产物同时承载 H5 与网页版，
两者的区别只在于 Nginx 根路径默认跳转（8090 → `/app`，8093 → `/portal/`）。

| 目录 | 形态 | 内容 |
| --- | --- | --- |
| `index.vue` | 根路径 | 自动跳转 `/app`（保留 query 参数），是 8090 根路径进入 H5 的关键 |
| `app/` | H5（移动端） | 首页 `index.vue`（就诊卡 / 四宫格 / 导诊 / 消息 / 我的）、`reg/`（dept → choose → notice → slot → confirm → pay → success）、`order/`（挂号与缴费、问诊订单）、`msg/`（就医消息）、`patient/`（就诊人 / 就诊卡） |
| `portal.vue` | 网页版 | PC 门户首页，生成产物为 `dist/portal/index.html`，对应路由 `/portal/` |
| `hospital/` | 公共 | `_hoscode.vue` 医院主页、`detail/_hoscode.vue`、`schedule.vue` 排班、`booking.vue` 预约、`navigation/_hoscode.vue` 到院导航、`notice/_hoscode.vue` 医院公告 |
| `department/` | 公共 | `_hoscode/index.vue` 科室列表、`_hoscode/_depcode.vue` 科室与医生 |
| `order/`、`patient/`、`user/`、`notice/` | 公共 | 订单列表 / 详情、就诊人、用户中心、公告 |
| `weixin/callback.vue` | 公共 | 微信授权回调 |

要点：

- 就医消息在 `app/index.vue` 的 `buildMedicalMessages` 中按业务节点逐条追加（下单 → 缴费 → 导诊 → 就诊当日 → 签到 → 开票）。
- 在线问诊接诊状态由 `resolveChatState` 判定，仅「已接诊」允许发送消息，待接诊每 5 秒轮询。
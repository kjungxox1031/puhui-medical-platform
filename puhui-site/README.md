# puhui-site · 患者端前端（H5 + 网页版）

> 普惠互联网医院**患者端**前端工程，基于 Nuxt 2（`ssr: false`，纯 SPA）+ Element UI，同一份打包产物同时支撑
> **移动端 H5（8090）** 与 **PC 网页版（8093）**，由 Nginx 通过不同 server 块设定默认入口。

| 项 | 值 |
| --- | --- |
| H5 入口 | <http://localhost:8090/app>（根路径 `302 → /app`） |
| 网页版入口 | <http://localhost:8093/portal/>（根路径 `302 → /portal/`） |
| 本地开发 | `npm run dev` → <http://localhost:3000> |
| 产物 | `npm run generate` → `dist`（Nginx 直接挂载） |
| 后端接口 | 网关 8080 的 `/api/**` |

---

## 一、两种形态的差异

| | H5（8090） | 网页版（8093） |
| --- | --- | --- |
| 首页路由 | `/app` | `/portal` |
| 目标设备 | 手机浏览器 / 微信内置浏览器 | PC 浏览器 |
| 页面风格 | 移动端卡片 + 底部 Tab（首页 / 导诊 / 消息 / 我的） | 门户首页 + 医院 / 科室 / 排班导航 |
| 数据与规则 | 与网页版完全一致 | 与 H5 完全一致 |

> 两者共用同一 `dist`，**只有 Nginx 根路径跳转不同**。若 H5 和网页版都进了同一个页面，说明 Nginx 两个 server 块的 `location = /` 跳转配置写错了。

---

## 二、页面结构

```text
pages/
├── index.vue                 # 根路径：自动 replace 到 /app（保留 query），8090 根路径进 H5 的兜底
├── app/                      # 移动端 H5（8090）
│   ├── index.vue             # 首页：就诊卡 / 四宫格入口 / 导诊 / 消息 / 我的（含在线问诊会话）
│   ├── reg/                  # 挂号：dept → choose → notice → slot → confirm → pay → success
│   ├── order/                # reglist / regdetail / billlist / billdetail / consultlist / consultdetail
│   ├── msg/                  # list / detail（就医消息）
│   ├── patient/              # manage（就诊人）/ card（就诊卡）/ form（新增编辑）
│   └── mine/settings/
├── portal.vue                # PC 门户首页（8093），生成产物为 dist/portal/index.html
├── hospital/                 # _hoscode（详情）/ schedule（排班）/ booking（预约）/ navigation（到院导航）/ notice
├── department/               # _hoscode/index、_depcode（科室与医生）
├── order/                    # index（订单列表）/ show（订单详情）
├── patient/                  # index / add / show（就诊人）
├── user/index.vue            # 用户中心
├── notice/                   # index、_id（公告）
└── weixin/callback.vue       # 微信授权回调
```

---

## 三、关键组件

| 组件 | 作用 |
| --- | --- |
| `components/MpPicker.vue` | 底部弹窗式多级联动选择器；就诊人地址使用 `china-division` 的 `pcas.json` 实现**省 / 市 / 区 / 街道**四级联动，并支持把已有地址文本反解析回显 |
| `components/CampusMap.vue` | 医院位置与到院导航展示 |
| `components/HospitalNav.vue` / `HospitalQuickNav.vue` | 网页版医院页导航与快捷入口 |
| `layouts/mobile.vue` / `default.vue` / `empty.vue` | 移动端、网页端、空白布局 |

---

## 四、业务实现要点

### 4.1 就医消息按节点生成

`pages/app/index.vue` 的 `buildMedicalMessages` 按真实业务节点逐段追加消息，不再一次性生成全部 6 条：

| 节点 | 触发 | 数据来源 |
| --- | --- | --- |
| 下单 | 订单创建 | 订单创建时间 |
| 缴费 | 支付成功 | 支付时间 |
| 导诊 | 支付后 | 支付时间 |
| 就诊当日 | 就诊日期 = 今天（线下） | 排班日期 |
| 签到 | 点击「签到」 | 本地签到时间 |
| 开票 | 缴费单已缴费 | 缴费 / 开票时间 |

签到状态存放在 `localStorage` 的 `med_checkin_{orderId}` 键（小程序端为 `wx.setStorageSync`），刷新页面后仍保持。

### 4.2 在线问诊接诊门槛

- `resolveChatState(order)` 判定顺序：后端问诊单状态码（`0 待接诊 / 1 问诊中 / 2 已完成 / 3 已取消`）→ 状态文案（含「问诊中」「已接诊」）→ 默认「待接诊」。
- 只有 `accepted` 时 `chatSendable = true`，输入框与发送按钮才可用；`pending` 展示「等待医生接诊」提示卡并每 5 秒轮询。
- 支付成功后不自动打开会话，只跳转问诊订单详情。

### 4.3 支付方式

`pages/app/reg/pay.vue` 支付前必须选择支付方式（微信支付 / 就诊卡余额），未选时确认按钮置灰；选择结果以 `pay_way` 参数透传给后端，落库到缴费单 `payWay`。

---

## 五、开发与发布

```bash
npm install

npm run dev        # 本地开发，3000 端口
npm run lint       # eslint 检查
npm run generate   # 生成静态站点到 dist/
```

> 修改源码后必须重新 `npm run generate`，并把新的 `dist` 同步到 Nginx 挂载目录，否则页面无变化。

### 5.1 样式隔离

`nuxt.config.js` 中通过 `tools/legacy-css-scope.js` 给 `assets/css` 下的旧门户样式统一加 `.legacy-app` 命名空间前缀，避免旧门户 CSS 污染移动端小程序风格页面。新增旧门户样式时保持同一目录即可自动生效。

---

## 六、常见问题

**Q1：打开 8090 看到的是 PC 门户，或打开 8093 看到手机版？**
两种可能：

1. Nginx 两个 server 块的 `location = /` 跳转写反了：8090 应 `302 → /app`，8093 应 `302 → /portal/`；
2. 直接访问了 `/index.html` 或未经过 Nginx（如 `npm run dev` 的 3000 端口），此时由 `pages/index.vue` 接管，它会强制跳 `/app`——这正是早期「网页版变成 H5」的原因。

**Q2：改了页面没生效？**
Nginx 托管的是 `dist` 而不是 `.nuxt`，需 `npm run generate` 后同步产物。

**Q3：地址选择器不联动 / 保存后不回显？**
确认 `china-division` 已安装，`pcas.json` 为静态导入（动态 import 在打包时易异常）；回显逻辑依赖对地址文本的逐级匹配，地址文本格式变化时需同步调整解析规则。
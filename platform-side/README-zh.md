# platform-side · 平台运营后台

> 普惠互联网医院**平台运营后台**前端工程，基于 Vue 2 + Element UI 2.12 + Webpack 4，负责医院 / 排班监管、订单与在线问诊管理、用户与实名认证审批、字典与公告维护、运营数据看板。

| 项 | 值 |
| --- | --- |
| 访问地址 | <http://localhost:8091>（Nginx 托管 `dist`） |
| 本地开发端口 | 9531（`config/index.js` 的 `dev.port`） |
| 后端接口 | 经网关 8080 的 `/**/admin/**` 管理接口 |
| 产物目录 | `dist` |

---

## 一、功能模块

| 一级菜单 | 页面 | 路由 |
| --- | --- | --- |
| 运营看板 | 运营看板（并发拉取 7 个统计接口） | `/dashboard` |
| 运营看板 | 预约统计（按医院 / 科室 / 日期） | `/dashboard/statistics` |
| 预约挂号管理 | 预约挂号列表 | `/order/orderInfo/list` |
| 医生管理 | 医生列表（增删改查） | `/doctor/list` |
| 在线问诊管理 | 问诊记录列表（接诊 / 完成 / 查看会话） | `/consultation/list` |
| 用户管理 | 用户列表 / 用户查看 / 认证审批列表 | `/user/userInfo/list` 等 |
| 医院设置管理 | 医院设置列表 / 新增 / 编辑、医院列表、科室信息、医院查看、排班 | `/hospSet/list` 等 |
| 数据管理 | 数据字典、公告管理 | `/cmn/list`、`/cmn/notice/list` |
| 系统管理 | 管理员列表、角色管理 | `/system/admin/list`、`/system/role/list` |

---

## 二、目录结构

```text
platform-side/
├── src/
│   ├── api/                # 按领域拆分的接口封装（consultation / doctor / hosp / orderInfo / userInfo ...）
│   ├── components/         # Breadcrumb / Hamburger / SvgIcon
│   ├── router/index.js     # 静态路由 + meta.title（侧边栏与面包屑来源）
│   ├── store/              # Vuex（app、user）
│   ├── styles/             # 全局 scss 与 Element UI 覆写
│   ├── utils/
│   │   ├── request.js      # axios 实例（baseURL、token 注入、超时、错误提示）
│   │   ├── permission.js   # 动态路由 / 菜单权限
│   │   └── auth.js         # token 存取
│   ├── views/              # 各业务页面
│   ├── permission.js       # 全局路由守卫
│   └── main.js
├── dist/                   # 线上静态产物（Nginx 直接挂载）
└── package.json
```

---

## 三、本地开发

```bash
npm install
npm run dev        # http://localhost:9531
npm run lint       # eslint 检查 src
```

### 3.1 关于构建（重要）

仓库中**缺少** `build/build.js` 与 `build/webpack.prod.conf.js`，因此：

- `npm run dev` ✅ 可用（`build/webpack.dev.conf.js` 存在）
- `npm run build` ❌ 会因入口文件缺失而失败

当前线上环境由 Nginx 直接托管 `platform-side/dist`，**改打包产物需直接修改 `dist` 或补齐上述两个构建入口后重新打包**。修改 `src` 后务必确认 `dist` 是否同步，否则刷新页面看不到变化。

`dist` 是 webpack 产物，按 `chunk` 命名（如 `5.js` 对应某个异步路由页面），样式以 `exports.push([module.i, "...css..."])` 形式内联，可用全局搜索 CSS 片段定位。

---

## 四、关键实现约定

| 约定 | 说明 |
| --- | --- |
| 请求超时 | 全局 `15000ms`。看板并发 7 个接口，5000ms 在冷启动 / 网络抖动时易误报 `timeout of 5000ms exceeded`，不要回退 |
| token 注入 | `utils/request.js` 请求拦截器统一写入 `token` 请求头；若登录后全站 401，先查此处 |
| 统一返回 | 后端返回 `{ code, message, data }`，`code !== 200` 时统一弹错误提示 |
| 问诊操作列按钮等宽 | 操作列容器固定 `width: 190px` + `margin: 0 auto` + `justify-content: space-between`，按钮 `flex: 0 0 auto` 保持原生尺寸；2 个按钮时仅间隙变大，按钮本身不拉伸，两行总宽与 3 按钮行一致 |
| 权限 | `permission.js` + `store/modules/user` 依据后端返回的角色动态生成可访问路由 |
| 字典 | 下拉选项统一走 `api/dict.js`，避免页面内硬编码枚举 |

问诊操作列样式参考：

```css
.op-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 190px;
  margin: 0 auto;
}
.op-cell .el-button {
  flex: 0 0 auto;
  margin: 0;
}
```

---

## 五、常见问题

**Q1：登录成功但接口全部 401？**
检查 `utils/request.js` 是否在请求头写入 `token`；执行过缺陷注入时，确认是否注入了 BUG-39（请求头漏带 token）。

**Q2：改了 `src/views` 的样式，8091 刷新没变化？**
Nginx 挂的是 `dist`。要么同步改 `dist` 产物，要么补齐构建入口重新构建。

**Q3：看板偶发超时提示？**
确认 `request.js` 的超时为 15000ms；若仍出现，检查后端 `hospital/list` 等首请求耗时与网络情况。

**Q4：问诊列表两按钮行看起来不居中 / 宽度不一致？**
确认操作列使用的是定宽 flex 容器（见上表），而不是三等分的 `el-col`。
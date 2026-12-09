# 提测 Bug 注入包 · 使用说明

> 脚本：`D:\puhui\scripts\bug-inject.ps1`
> 适用：普惠医疗练测环境（后端 4 个微服务 service-hosp / service-user / service-msm / service-cmn + 运营后台 platform-side）
> 用途：一键给环境注入真实高频缺陷，练测试找 bug；随时可还原到干净基线

---

## 零、环境入口速查

| 端 | 地址 | 说明 |
| --- | --- | --- |
| 患者端 H5（移动端） | <http://localhost:8090/app> | 根路径 `302 → /app` |
| 患者端网页版（PC） | <http://localhost:8093/portal/> | 根路径 `302 → /portal/` |
| 运营后台 | <http://localhost:8091> | 前端缺陷 32~39 在此验证 |
| 医院端后台 | <http://localhost:8092>（反代 9998） | — |
| 接口文档导航 | <http://localhost:8080/swagger-ui.html> | 直连各服务端口看详情 |

> 前端缺陷注入后**只需 Ctrl+F5 强刷浏览器**，不涉及患者端；后端缺陷注入需等待对应容器重启完成。


---

## 一、命令总览

所有命令都在 `D:\puhui` 目录下执行：

```powershell
cd D:\puhui
```

统一格式：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action <动作> [-Ids <编号>] [-NoDeploy]
```

| 参数 | 取值 | 说明 |
| --- | --- | --- |
| `-Action` | `List` | 打印全部缺陷目录（现象 / 复现 / 根因），即"答案" |
| | `Status` | 打印每个编号当前状态（已注入 / 未注入 / 部分注入）+ 备份情况 |
| | `Apply` | 注入缺陷（不带 `-Ids` 则注入全部 39 个） |
| | `Revert` | 还原缺陷（不带 `-Ids` 则按备份全量还原） |
| `-Ids` | `1,2,5` | 只处理指定编号，逗号 / 分号 / 空格分隔均可 |
| `-NoDeploy` | 开关 | 只改源码，不编译、不打包、不重启容器 |

---

## 二、查看命令

```powershell
# 1) 看全部缺陷答案（现象 / 复现步骤 / 根因）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action List

# 2) 看当前注入状态 + 备份状态（出问题第一时间跑这个）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Status
```

---

## 三、注入命令

### 3.1 全量注入（39 个）

```powershell
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply
```

> 全量注入包含 **BUG-39（全站 401）**，后台会大面积空白，容易掩盖其他缺陷。
> 练测建议使用下面的分组注入。

### 3.2 运营后台（前端，秒级生效，不编译不重启）

```powershell
# 全部前端缺陷 32~39
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 32,33,34,35,36,37,38,39

# 推荐组合：不动 39（不锁死全站），只出 7 个界面级问题
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 32,33,34,35,36,37,38

# 单个注入
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 36
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 39
```

前端注入后打开 <http://localhost:8091>，按 **Ctrl+F5 强制刷新**即可看到效果。

### 3.3 后端服务（会编译 + 重建镜像 + 重启容器）

```powershell
# service-hosp：预约挂号 / 号源 / 缴费 / 分诊 / 问诊（1~12、14~26）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 1,2,3,4,5,6,7,8,9,10,11,12

# service-user：登录 / 验证码 / 隐私（13、28~30）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 13,28,29,30

# service-msm：短信验证码（27）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 27

# service-cmn：公告排序（31）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 31
```

### 3.4 主题式组合（按业务场景挑）

```powershell
# 挂号主流程找 bug
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 1,2,16,20

# 支付 / 对账找 bug
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 3,4,8,12,18,22

# 登录 + 验证码 + 隐私
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 13,27,28,29,30

# 只改代码不重启（快速演示）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 31 -NoDeploy
```

---

## 四、还原命令

### 4.1 全量还原（最稳，推荐）

```powershell
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert
```

行为说明：

- 后端 4 个服务从 `xxx.java.bugbak` 还原，然后自动编译 + 重启对应容器
- 前端把 `dist` 下所有 `*.bugbak`（如 `17.js.bugbak`）逐一还原，无需重启
- 执行完成后环境回到干净基线

### 4.2 按编号还原

```powershell
# 只还原前端
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert -Ids 32,33,34,35,36,37,38,39

# 只还原某一个
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert -Ids 39

# 还原后端某一批（会重新编译重启对应服务）
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert -Ids 1,2,3
```

> `-Action Revert -Ids ...` 只回滚指定编号，**其余注入点保持不动**。
> 要彻底回到干净基线，请用不带 `-Ids` 的全量 Revert。

---

## 五、缺陷编号速查表

| 编号 | 服务 | 影响面 | 缺陷名称 | 需重启 |
| --- | --- | --- | --- | --- |
| 1 | service-hosp | 预约挂号 | 号源边界判断写错（满号仍可挂号） | 是 |
| 2 | service-hosp | 入参校验 | 非法就诊时段被静默当成上午 | 是 |
| 3 | service-hosp | 缴费金额 | 金额用 double 运算导致精度丢失 | 是 |
| 4 | service-hosp | 缴费支付 | 重复支付非幂等，二次支付报错 | 是 |
| 5 | service-hosp | 在线问诊 | 问诊消息截断未判长度导致 500 | 是 |
| 6 | service-hosp | 智能分诊 | 智能分诊关键词包含方向写反 | 是 |
| 7 | service-hosp | 号源列表 | 医生状态过滤条件取反 | 是 |
| 8 | service-hosp | 订单状态 | 缴费状态判断取反，未缴费显示已缴费 | 是 |
| 9 | service-hosp | 单号生成 | 订单号随机段过短导致撞号 | 是 |
| 10 | service-hosp | 日期时区 | 就诊日期按 UTC 计算（容器时区坑） | 是 |
| 11 | service-hosp | 并发 | SimpleDateFormat 静态共享（并发不安全） | 是 |
| 12 | service-hosp | 缴费支付 | 支付成功但未落库 | 是 |
| 13 | service-user | 登录安全 | 验证码登录后未失效 | 是 |
| 14 | service-hosp | 重复预约 | 有过在线问诊就拦线下挂号 | 是 |
| 15 | service-hosp | 智能分诊 | 分诊同分时后者覆盖前者 | 是 |
| 16 | service-hosp | 号源列表 | 下午号源被计入上午 | 是 |
| 17 | service-hosp | 订单列表 | 订单列表写死只返回 3 条 | 是 |
| 18 | service-hosp | 缴费金额 | 缴费单比订单多收 1 分钱 | 是 |
| 19 | service-hosp | 数据初始化 | 首页初始化没有幂等保护，账单报告越刷越多 | 是 |
| 20 | service-hosp | 号源列表 | 号源列表余号多显示 1 个（off-by-one） | 是 |
| 21 | service-hosp | 在线问诊 | 问诊聊天记录倒序 | 是 |
| 22 | service-hosp | 单号生成 | 缴费单号前缀写成订单号前缀 | 是 |
| 23 | service-hosp | 日期格式化 | 缴费时间丢失年份 | 是 |
| 24 | service-hosp | 号源列表 | 科室无排班时返回空列表（前端白屏） | 是 |
| 25 | service-hosp | 智能分诊 | 分诊关键词下标偏移，把就医建议当关键词 | 是 |
| 26 | service-hosp | 缴费金额 | 在线问诊挂号费多写一个 0 | 是 |
| 27 | service-msm | 验证码 | 验证码有效期单位写成秒 | 是 |
| 28 | service-user | 参数校验 | 登录接口漏校验手机号 | 是 |
| 29 | service-user | 用户信息 | 昵称截取下标写错（短号 500、长号泄露） | 是 |
| 30 | service-user | 隐私 | 登录响应返回未脱敏手机号 | 是 |
| 31 | service-cmn | 公告 | 公告列表排序方向写反 | 是 |
| 32 | platform-side | 运营后台·医院列表 | 翻页永远停在第一页（页码被写死） | 否 |
| 33 | platform-side | 运营后台·医院列表 | 上线状态列文案显示颠倒 | 否 |
| 34 | platform-side | 运营后台·医院列表 | 序号列从 0 开始（off-by-one） | 否 |
| 35 | platform-side | 运营后台·医院列表 | 上下线请求状态值被写死（下不了线） | 否 |
| 36 | platform-side | 运营后台·预约订单 | 挂号费整列空白（字段名对不上） | 否 |
| 37 | platform-side | 运营后台·公告管理 | 删除公告后列表不刷新 | 否 |
| 38 | platform-side | 运营后台·登录 | 登录成功后停留在登录页 | 否 |
| 39 | platform-side | 运营后台·全局请求 | 请求头漏带 token（全站 401） | 否 |

前端注入点对应的 dist 文件：

| 编号 | 文件 |
| --- | --- |
| 32、33、34、35 | `platform-side\dist\17.js`（医院列表） |
| 36 | `platform-side\dist\7.js`（预约订单） |
| 37 | `platform-side\dist\8.js`（公告管理） |
| 38 | `platform-side\dist\3.js`（登录页） |
| 39 | `platform-side\dist\app.js`（全局请求拦截器） |

---

## 六、典型缺陷说明（运营后台 32~39）

| 编号 | 现象 | 复现 | 根因 |
| --- | --- | --- | --- |
| 32 | 医院列表点第 2 页数据完全不变 | 点分页「2」，期望第 11~20 条，实际仍是第 1~10 条 | `fetchData` 内把入参 page 覆盖成 1 |
| 33 | 已上线医院显示「未上线」，反之亦然 | 对比已上线 / 未上线两家医院的状态列 | 三元表达式两个分支文案写反 |
| 34 | 序号列第一页 0~9，整体少 1 | 观察列表序号列，期望从 1 开始 | 序号计算漏加偏移量 `+1` |
| 35 | 点「下线」提示成功但状态不变 | 对已上线医院点「下线」后刷新列表 | 调接口时 status 参数写死成 1 |
| 36 | 订单列表「挂号费」整列空白 | 打开预约订单列表，详情里金额却正常 | 表格列 `prop` 写成后端不存在的 `amt` |
| 37 | 删除公告提示成功但行还在 | 删除任意公告，F5 后才消失 | 删除成功回调里漏掉重新拉列表 |
| 38 | 登录成功却停在登录页 | 用 admin/admin 登录，无任何跳转 | 成功回调里的 `$router.push` 被注释 |
| 39 | 登录后全站接口 401、页面大面积空白 | 登录后打开任意列表页 | 请求拦截器不再写入 token 请求头 |

---

## 七、当前环境实际状态

以 `-Action Status` 最近一次输出为准，现状为：

- **BUG-32 ~ BUG-38 已注入**（运营后台 7 个）
- `platform-side\dist` 下存在 **4 个 `.bugbak` 备份**（`17.js` / `7.js` / `8.js` / `3.js`）
- **BUG-4、BUG-12 为「部分注入」**（service-hosp，仅部分注入点命中）
- **其余 BUG-1 ~ BUG-31、BUG-39 未注入**
- 后端 4 个服务均**无备份**，源码基本干净

打开 <http://localhost:8091> 按 Ctrl+F5 即可直接看到这 7 个界面级问题。

清干净：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert
```

> 若只想清理「部分注入」的 BUG-4 / BUG-12，可先单独还原：
> `-Action Revert -Ids 4,12`（后端还原会重新编译并重启 service-hosp）。

---

## 八、注意事项

1. **前端注入会被重新打包覆盖**
   `dist` 是构建产物，一旦重新构建（或从别处覆盖 `dist`），32~39 的注入全部丢失（`Status` 会显示「未注入」）。
   重新执行 `-Action Apply -Ids ...` 即可恢复。
   > 注意：当前仓库缺少 `platform-side/build/build.js` 与 `webpack.prod.conf.js`，`npm run build` 不可用；线上由 `dist` 静态托管，注入直接作用于 `dist`。

2. **BUG-39 有全局杀伤力**
   它让请求拦截器不再写 `token` 头，所有接口 401、页面大面积空白，容易把其他 bug 一起掩盖。
   建议单独注入、单独验证，验证完立刻还原：
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert -Ids 39
   ```

3. **后端注入耗时较长**
   每个受影响服务都要 编译 → 注入 jar → 重建镜像 → 重启容器 → 健康检查（最长等待 150 秒）。
   一次注入多个服务请预留时间，不要中途中断。

4. **备份文件命名规则**
   - 后端源码：`xxx.java.bugbak`，与源文件同目录
   - 前端产物：`xxx.js.bugbak`，位于 `platform-side\dist`
   全量 Revert 会读取并删除这些备份；如需保留原始文件，请先自行拷贝。

5. **验证工具**
   后端缺陷可用 `scripts\smoke.ps1` 做接口冒烟，前端缺陷直接在浏览器操作即可。
   答案随时用 `-Action List` 查看。
# components

患者端（H5 + 网页版）共用的 Vue 组件，Nuxt 自动注册，无需手动 import。

| 组件 | 说明 |
| --- | --- |
| `MpPicker.vue` | 底部弹窗式多级联动选择器；就诊人地址用 `china-division/pcas.json` 做省 / 市 / 区 / 街道四级联动，并支持已有地址文本反解析回显 |
| `CampusMap.vue` | 医院位置与到院导航 |
| `HospitalNav.vue` | 网页版医院页主导航 |
| `HospitalQuickNav.vue` | 网页版医院页快捷入口 |
| `AppLogo.vue` | 站点 logo |

约定：新增组件放本目录即可自动可用；涉及移动端布局的组件需在 320px~428px 宽度下自测。
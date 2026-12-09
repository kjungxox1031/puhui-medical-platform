# store

Vuex 状态管理目录（Nuxt 自动启用，只要存在 `index.js`）。

当前患者端以页面内 `data` + 本地存储为主（如签到状态存 `localStorage` 的 `med_checkin_{orderId}`），
本目录暂未承载核心业务状态；如需新增全局状态（如登录用户、就诊人缓存），在此新建模块即可。
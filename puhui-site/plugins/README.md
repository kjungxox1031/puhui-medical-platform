# plugins

Nuxt 插件目录，在根 Vue 实例创建前执行。

当前仅 `myPlugin.js`，在 `nuxt.config.js` 中以 `{ src: '~/plugins/myPlugin.js', ssr: false }` 注册，
仅客户端运行（本工程 `ssr: false`，全部为纯 SPA 运行）。
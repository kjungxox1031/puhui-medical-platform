# assets

需要经 webpack 处理的资源（CSS / 图片）。

| 目录 | 说明 |
| --- | --- |
| `css/` | 站点样式；`app.css` 等旧门户样式由 `tools/legacy-css-scope.js` 自动加 `.legacy-app` 前缀，避免污染移动端样式 |
| `images/` | 打包图片（如 logo、网页版 banner） |

区别：放 `assets/` 的会被构建处理（可被重命名 / 压缩），放 `static/` 的原样拷贝。
# static

静态资源目录，文件按原路径映射到站点根（如 `static/logo.png` → `/logo.png`）。

放置站点图标、二维码、`.nojekyll` 等不需要构建处理的文件；会被 `npm run generate` 原样拷贝到 `dist`。
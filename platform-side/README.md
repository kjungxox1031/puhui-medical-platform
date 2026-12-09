# platform-side · Platform Admin Console

Vue 2 + Element UI admin front-end for the **Puhui Internet Hospital** platform console
(hospital &amp; schedule supervision, appointment orders, online consultation, users &amp; real-name approval,
dictionaries, notices, operation dashboard).

- Entry (Nginx, static `dist`): <http://localhost:8091>
- Dev server: <http://localhost:9531> (`config/index.js` → `dev.port`)
- Backend: gateway `8080` → `/**/admin/**`

## Scripts

```bash
npm install
npm run dev     # webpack-dev-server on 9531
npm run lint    # eslint over src
```

> **Build caveat**: `build/build.js` and `build/webpack.prod.conf.js` are not present in this repository,
> so `npm run build` fails. Production serves the prebuilt `dist/` directory through Nginx —
> edit `dist` directly, or restore those build entry files before rebuilding.

## Notes

- Global axios timeout is `15000ms` (5000ms caused false `timeout of 5000ms exceeded` on the dashboard,
  which fires 7 concurrent statistics requests).
- Consultation list action column keeps buttons at their native size inside a fixed `190px` flex
  container, so 2-button and 3-button rows share the same total width; only the gap grows.

See [README-zh.md](README-zh.md) for the full Chinese documentation (modules, routes, conventions, FAQ).
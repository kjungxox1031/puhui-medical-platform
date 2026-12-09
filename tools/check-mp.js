const fs = require('fs')
const path = require('path')

const ROOT = 'd:/puhui/puhui-site/pages/app'

const walk = (dir) => {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const full = path.join(dir, entry.name)
    if (entry.isDirectory()) return walk(full)
    return entry.name.endsWith('.vue') ? [full] : []
  })
}

const files = walk(ROOT)
let problems = 0

files.forEach((file) => {
  const src = fs.readFileSync(file, 'utf8')
  const tplEnd = src.indexOf('</template>')
  const tpl = src.slice(0, tplEnd)
  const script = src.slice(src.indexOf('<script>'))

  const handlers = []
  const re = /@[a-zA-Z.]+="([^"]*)"/g
  let m
  while ((m = re.exec(tpl))) {
    const expr = m[1]
    const callRe = /mpEvent\('([^']+)'/g
    let c
    while ((c = callRe.exec(expr))) handlers.push(c[1])
    if (expr.startsWith('mpEvent')) continue
    const name = expr.trim()
    if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) handlers.push(name)
  }

  const missing = handlers.filter((name) => {
    const defRe = new RegExp('\\n\\s*(async\\s+)?' + name + '\\s*\\(')
    return !defRe.test(script)
  })

  const dataKeys = []
  const dataMatch = script.match(/data \(\) \{\n    return \{([\s\S]*?)\n    \}\n  \}/)
  if (dataMatch) {
    const body = dataMatch[1]
    const keyRe = /^    ([A-Za-z_$][A-Za-z0-9_$]*):/gm
    let k
    while ((k = keyRe.exec(body))) dataKeys.push(k[1])
  }

  if (missing.length) {
    problems += missing.length
    console.log(path.relative(ROOT, file).replace(/\\/g, '/') + ' MISSING handlers: ' + missing.join(', '))
  }

  if (/<mp-picker/.test(tpl)) {
    const pickers = tpl.match(/<mp-picker[^>]*>/g) || []
    pickers.forEach((p) => {
      if (!/mode=/.test(p)) console.log(path.relative(ROOT, file) + ' picker without mode: ' + p)
    })
  }
  if (/<canvas/.test(tpl) && !/id=/.test(tpl.match(/<canvas[^>]*>/g).join(' '))) {
    console.log(path.relative(ROOT, file) + ' canvas without id')
  }
})

console.log('files:', files.length, 'missing handlers:', problems)
const WRAPPER = '.legacy-app'

const KEEP_ROOT = /^(html|body|:root)$/i

const splitSelectors = (list) => {
  const parts = []
  let depth = 0
  let buf = ''
  for (let i = 0; i < list.length; i++) {
    const ch = list[i]
    if (ch === '(' || ch === '[') depth++
    else if (ch === ')' || ch === ']') depth--
    if (ch === ',' && depth === 0) {
      parts.push(buf)
      buf = ''
    } else {
      buf += ch
    }
  }
  parts.push(buf)
  return parts
}

const prefixSelector = (raw) => {
  const sel = raw.trim()
  if (!sel) return sel
  if (KEEP_ROOT.test(sel)) return sel
  if (/^\.el-/.test(sel)) return sel
  if (/^\.iconfont/.test(sel)) return sel
  if (sel.indexOf(WRAPPER) === 0) return sel
  return WRAPPER + ' ' + sel
}

const transform = (css) => {
  let out = ''
  let i = 0
  while (i < css.length) {
    const braceIdx = css.indexOf('{', i)
    if (braceIdx === -1) {
      out += css.slice(i)
      break
    }
    const prelude = css.slice(i, braceIdx)
    let depth = 1
    let j = braceIdx + 1
    while (j < css.length && depth > 0) {
      if (css[j] === '{') depth++
      else if (css[j] === '}') depth--
      j++
    }
    const body = css.slice(braceIdx + 1, j - 1)
    const head = prelude.trim()
    if (head.charAt(0) === '@') {
      const atName = head.slice(1).split(/[\s({]/)[0].toLowerCase()
      if (['media', 'supports', 'document', 'layer', 'scope'].indexOf(atName) >= 0) {
        out += prelude + '{' + transform(body) + '}'
      } else {
        out += prelude + '{' + body + '}'
      }
    } else {
      out += splitSelectors(prelude).map(prefixSelector).join(', ') + '{' + body + '}'
    }
    i = j
  }
  return out
}

module.exports = function (source) {
  const css = String(source).replace(/\/\*[\s\S]*?\*\//g, '')
  return transform(css)
}
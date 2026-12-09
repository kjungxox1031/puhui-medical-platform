const fs = require('fs')
const path = require('path')

const SRC = 'd:/puhui/puhui-miniprogram/pages'
const OUT = 'd:/puhui/puhui-site/pages/app'

const PAGES = [
  { dir: 'index', out: 'index' },
  { dir: 'reg/dept', out: 'reg/dept' },
  { dir: 'reg/choose', out: 'reg/choose' },
  { dir: 'reg/notice', out: 'reg/notice' },
  { dir: 'reg/slot', out: 'reg/slot' },
  { dir: 'reg/confirm', out: 'reg/confirm' },
  { dir: 'reg/pay', out: 'reg/pay' },
  { dir: 'reg/success', out: 'reg/success' },
  { dir: 'order/billlist', out: 'order/billlist' },
  { dir: 'order/billdetail', out: 'order/billdetail' },
  { dir: 'order/consultlist', out: 'order/consultlist' },
  { dir: 'order/consultdetail', out: 'order/consultdetail' },
  { dir: 'patient/manage', out: 'patient/manage' },
  { dir: 'patient/card', out: 'patient/card' },
  { dir: 'patient/form', out: 'patient/form' },
  { dir: 'msg/list', out: 'msg/list' },
  { dir: 'msg/detail', out: 'msg/detail' },
  { dir: 'mine/settings', out: 'mine/settings' }
]

const TAG_MAP = {
  view: 'div',
  text: 'span',
  image: 'img',
  'scroll-view': 'div',
  block: 'template',
  'rich-text': 'div',
  'cover-view': 'div',
  'cover-image': 'img',
  navigator: 'div',
  swiper: 'div',
  'swiper-item': 'div',
  label: 'div'
}

const DROP_ATTRS = new Set([
  'mode', 'lazy-load', 'scroll-y', 'scroll-x', 'scroll-into-view', 'scroll-with-animation',
  'enable-flex', 'show-scrollbar', 'enhanced', 'bounces', 'enable-back-to-top', 'scroll-top',
  'hover-class', 'hover-stop-propagation', 'hover-start-time', 'hover-stay-time', 'open-type',
  'lang', 'session-from', 'send-message-title', 'send-message-path', 'send-message-img',
  'show-message-card', 'app-parameter', 'password', 'confirm-type', 'adjust-position',
  'cursor-spacing', 'auto-height', 'focus', 'animation', 'direction', 'circular',
  'autoplay', 'interval', 'duration', 'indicator-dots', 'indicator-color', 'indicator-active-color',
  'catch-bubbles', 'plain', 'loading', 'form-type', 'placeholder-class', 'placeholder-style',
  'cursor', 'selection-start', 'selection-end', 'auto-blur', 'adjust-keyboard-to',
  'show-menu-by-longpress', 'image-menu-prevent', 'webp', 'level', 'fields', 'node', 'size'
])

const parseAttrs = (text) => {
  const result = []
  const re = /([a-zA-Z_][a-zA-Z0-9_:.-]*)(?:=("([^"]*)"|'([^']*)'))?/g
  let m
  while ((m = re.exec(text))) {
    result.push({ name: m[1], value: m[3] !== undefined ? m[3] : (m[4] !== undefined ? m[4] : null) })
  }
  return result
}

const interpToExpr = (value) => {
  const whole = value.match(/^\{\{([\s\S]*)\}\}$/)
  if (whole && !whole[1].includes('}}')) {
    return { bound: true, expr: whole[1].trim() }
  }
  if (value.includes('{{')) {
    const tpl = value.replace(/\{\{([\s\S]*?)\}\}/g, (mm, expr) => '${' + expr.trim() + '}')
    return { bound: true, expr: '`' + tpl + '`' }
  }
  return { bound: false, expr: value }
}

const TAP_EVENTS = {
  bindtap: '@click',
  'bind:tap': '@click',
  catchtap: '@click.stop',
  'catch:tap': '@click.stop',
  bindlongpress: '@click',
  bindlongtap: '@click',
  bindtouchstart: '@touchstart',
  bindtouchend: '@touchend',
  bindtouchmove: '@touchmove',
  catchtouchmove: '@touchmove.stop.prevent',
  bindscrolltolower: '@scroll'
}

const VALUE_EVENTS = {
  bindinput: '@input',
  'bind:input': '@input',
  catchinput: '@input.stop',
  bindchange: '@change',
  bindconfirm: '@keyup.enter',
  bindblur: '@blur',
  bindfocus: '@focus'
}

const OTHER_EVENTS = {
  bindload: '@load',
  binderror: '@error',
  bindscroll: '@scroll'
}

const convertAttrs = (text, tag) => {
  const pairs = parseAttrs(text)
  const forItem = (pairs.find((p) => p.name === 'wx:for-item') || {}).value || 'item'
  const forIndex = (pairs.find((p) => p.name === 'wx:for-index') || {}).value || 'index'
  const isPicker = tag === 'picker'
  const out = []

  pairs.forEach((pair) => {
    const name = pair.name
    const value = pair.value

    if (name === 'wx:for-item' || name === 'wx:for-index') return

    if (name === 'wx:for') {
      const expr = interpToExpr(value || '')
      out.push('v-for="(' + forItem + ', ' + forIndex + ') in ' + (expr.expr || '[]') + '"')
      return
    }

    if (name === 'wx:key') {
      if (!value) return
      if (tag === 'block') return
      if (value === '*this') out.push(':key="' + forItem + '"')
      else if (value.includes('{{')) out.push(':key="' + interpToExpr(value).expr + '"')
      else out.push(':key="' + forItem + '.' + value + '"')
      return
    }

    if (name === 'wx:if') { out.push('v-if="' + interpToExpr(value || '').expr + '"'); return }
    if (name === 'wx:elif') { out.push('v-else-if="' + interpToExpr(value || '').expr + '"'); return }
    if (name === 'wx:else') { out.push('v-else'); return }

    if (isPicker && name === 'mode') {
      out.push('mode="' + (value || 'selector') + '"')
      return
    }
    if (isPicker && name === 'data-field') { out.push('field="' + (value || '') + '"'); return }
    if (isPicker && name === 'data-list') { out.push('list="' + (value || '') + '"'); return }
    if (isPicker && name === 'range') {
      const expr = interpToExpr(value || '')
      out.push((expr.bound ? ':range="' : 'range="') + expr.expr + '"')
      return
    }
    if (isPicker && name === 'value') {
      const expr = interpToExpr(value || '')
      out.push((expr.bound ? ':value="' : 'value="') + expr.expr + '"')
      return
    }

    if (isPicker && VALUE_EVENTS[name]) {
      const fnName = (value || '').trim()
      if (fnName) out.push(VALUE_EVENTS[name] + '="' + fnName + '"')
      return
    }

    if (VALUE_EVENTS[name]) {
      const fnName = (value || '').trim()
      if (!fnName) return
      out.push(VALUE_EVENTS[name] + '="mpEvent(\'' + fnName + '\', $event)"')
      return
    }

    if (TAP_EVENTS[name] || OTHER_EVENTS[name]) {
      const fnName = (value || '').trim()
      if (!fnName) return
      out.push((TAP_EVENTS[name] || OTHER_EVENTS[name]) + '="' + fnName + '"')
      return
    }

    if (name === 'class') {
      const expr = interpToExpr(value || '')
      out.push((expr.bound ? ':class="' : 'class="') + expr.expr + '"')
      return
    }

    if (name === 'style') {
      const expr = interpToExpr(value || '')
      out.push((expr.bound ? ':style="' : 'style="') + expr.expr + '"')
      return
    }

    if (name === 'hidden') {
      out.push('v-show="!(' + interpToExpr(value || '').expr + ')"')
      return
    }

    if (name === 'type' && (tag === 'button' || tag === 'canvas')) return
    if (DROP_ATTRS.has(name)) return

    if (value === null) {
      out.push(name)
      return
    }

    const expr = interpToExpr(value)
    out.push((expr.bound ? ':' : '') + name + '="' + expr.expr + '"')
  })

  return out.join(' ')
}

const VOID_TAGS = new Set(['img', 'input', 'br', 'hr'])

const pruneUnusedIndex = (html) => {
  const tagRe = /<(\/?)([a-zA-Z0-9-]+)((?:[^>"']|"[^"]*"|'[^']*')*?)(\/?)>/g
  const stack = []
  const edits = []
  let m
  while ((m = tagRe.exec(html))) {
    const full = m[0]
    const close = m[1]
    const tag = m[2]
    const attrs = m[3]
    const selfClose = m[4]
    if (close) {
      let pos = -1
      for (let i = stack.length - 1; i >= 0; i--) {
        if (stack[i].tag === tag) { pos = i; break }
      }
      if (pos < 0) continue
      const top = stack[pos]
      stack.length = pos
      if (!top.indexVar) continue
      const inner = html.slice(top.innerStart, m.index).replace(/v-for="[^"]*"/g, '')
      const tagOnly = top.openTag.replace(top.forAttrText, '').replace(/v-for="[^"]*"/g, '')
      const used = new RegExp('\\b' + top.indexVar + '\\b').test(inner) ||
        new RegExp('\\b' + top.indexVar + '\\b').test(tagOnly)
      if (!used) {
        edits.push({ start: top.forStart, length: top.forAttrText.length, text: top.forReplacement })
      }
      continue
    }
    if (selfClose || VOID_TAGS.has(tag)) continue
    const forMatch = attrs.match(/v-for="\(\s*([A-Za-z_$][\w$]*)\s*,\s*([A-Za-z_$][\w$]*)\s*\)\s*in/)
    if (!forMatch) {
      stack.push({ tag, innerStart: m.index + full.length, indexVar: null })
      continue
    }
    stack.push({
      tag,
      innerStart: m.index + full.length,
      openTag: full,
      indexVar: forMatch[2],
      forAttrText: forMatch[0],
      forReplacement: 'v-for="' + forMatch[1] + ' in',
      forStart: m.index + full.indexOf(forMatch[0])
    })
  }
  edits.sort((a, b) => b.start - a.start).forEach((edit) => {
    html = html.slice(0, edit.start) + edit.text + html.slice(edit.start + edit.length)
  })
  return html
}

const convertWxml = (wxml) => {
  let out = wxml.replace(/<!--[\s\S]*?-->/g, '')
  out = out.replace(/<(\/?)([a-zA-Z0-9-]+)((?:[^>"']|"[^"]*"|'[^']*')*?)(\/?)>/g, (match, close, tag, attrs, selfClose) => {
    if (tag === 'picker') {
      return close ? '</mp-picker>' : '<mp-picker' + (convertAttrs(attrs, 'picker') ? ' ' + convertAttrs(attrs, 'picker') : '') + '>'
    }
    const mapped = TAG_MAP[tag] || tag
    if (close) return VOID_TAGS.has(mapped) ? '' : '</' + mapped + '>'
    const converted = convertAttrs(attrs, tag)
    return '<' + mapped + (converted ? ' ' + converted : '') + (selfClose || VOID_TAGS.has(mapped) ? ' />' : '>')
  })
  out = pruneUnusedIndex(out)
  out = out.split('\n').map((line) => line.trim()).filter((line) => line).join('\n')
  return out.trim()
}

const centerFixedRules = (css) => {
  return css.replace(/([^{}]+)\{([^{}]*)\}/g, (rule, selector, body) => {
    if (!/position\s*:\s*fixed/.test(body)) return rule
    let next = body
    const hasLeft = /left\s*:\s*0(rpx|px)?\s*;/.test(next)
    const hasRight = /right\s*:\s*0(rpx|px)?\s*;/.test(next)
    if (hasLeft && hasRight) {
      next = next.replace(/left\s*:\s*0(rpx|px)?\s*;/, 'left: 50%;')
      next = next.replace(/right\s*:\s*0(rpx|px)?\s*;/, 'right: auto;')
    } else if (!hasLeft) {
      next += ' left: 50%;'
    }
    if (!/transform\s*:/.test(next)) next += ' transform: translateX(-50%);'
    if (!/width\s*:/.test(next)) next += ' width: 100%;'
    if (!/max-width\s*:/.test(next)) next += ' max-width: 480px;'
    if (!/box-sizing\s*:/.test(next) && /padding\s*:/.test(next)) next += ' box-sizing: border-box;'
    return selector + '{' + next + '}'
  })
}

const convertWxss = (wxss) => {
  let css = wxss
  css = css.replace(/([0-9.]+)rpx/g, (match, num) => {
    const value = parseFloat(num) / 2
    return (Math.round(value * 100) / 100) + 'px'
  })
  css = css.replace(/(^|[\n}])\s*page\s*\{/g, (m, lead) => lead + '\n.mp-root {')
  css = css.replace(/min-height\s*:\s*100vh\s*;/g, 'min-height: calc(100vh - 44px);')
  css = css.replace(/height\s*:\s*100vh\s*;/g, 'height: calc(100vh - 44px);')
  css = centerFixedRules(css)
  return css.trim()
}

const dedupeMethods = (text) => {
  const marker = 'methods: {'
  const idx = text.indexOf(marker)
  if (idx < 0) return text
  const tail = text.slice(idx)
  const re = /^  (?:async )?([A-Za-z_$][\w$]*)\s*\(/gm
  const blocks = []
  let m
  while ((m = re.exec(tail))) blocks.push({ name: m[1], start: m.index, end: tail.length })
  if (!blocks.length) return text
  blocks.forEach((block, i) => {
    if (i < blocks.length - 1) block.end = blocks[i + 1].start
  })
  const lastByName = {}
  blocks.forEach((block) => { lastByName[block.name] = block })
  const removals = blocks.filter((block) => lastByName[block.name] !== block)
  removals.sort((a, b) => b.start - a.start)
  let out = text
  removals.forEach((block) => {
    out = out.slice(0, idx + block.start) + out.slice(idx + block.end)
  })
  return out
}

const convertJs = (js) => {
  let out = js

  out = out.replace(/const BASE_URL = [^\n]*\n?/, '')

  const needsGetCurrentPages = /getCurrentPages\(/.test(out)

  out = out.replace(/const (\w+) = require\("([^"]+)"\);?/g, (match, name, rel) => {
    const file = rel.split('/').pop()
    return 'import ' + name + ' from \'~/utils/' + file + '\''
  })

  const imports = ['import { wx, BASE_URL, mpPageMixin' + (needsGetCurrentPages ? ', getCurrentPages' : '') + " } from '~/utils/mp.js'"]

  const pageIdx = out.indexOf('Page({')
  out = out.slice(0, pageIdx) + imports.join('\n') + '\n\n' + out.slice(pageIdx)

  out = out.replace('Page({', 'export default {\n  layout: \'mobile\',\n  inject: { mp: { default: null } },\n  mixins: [mpPageMixin],')

  const dataIdx = out.indexOf('data: {')
  if (dataIdx >= 0) {
    let depth = 0
    let end = -1
    for (let i = dataIdx + 'data: '.length; i < out.length; i++) {
      const c = out[i]
      if (c === '{') depth++
      else if (c === '}') {
        depth--
        if (depth === 0) { end = i; break }
      }
    }
    if (end > 0) {
      let body = out.slice(dataIdx + 'data: {'.length, end)
      let rest = out.slice(end + 1)
      rest = rest.replace(/^[\s,]*/, '')
      const moved = []
      let cursor = rest
      const parsePropLine = (line) => {
        const text = line.trim()
        if (!text) return null
        if (!/^[A-Za-z_$][A-Za-z0-9_$]*\s*:/.test(text)) return null
        const props = []
        const parts = text.split(',')
        for (let i = 0; i < parts.length; i++) {
          const piece = parts[i].trim()
          if (!piece) continue
          const pm = piece.match(/^([A-Za-z_$][A-Za-z0-9_$]*)\s*:\s*(.*)$/)
          if (!pm) return null
          const val = pm[2].trim()
          if (!/^("(?:[^"]*)"|'(?:[^']*)'|null|true|false|[\d.]+|\[\]|\{\})$/.test(val)) return null
          props.push(pm[1] + ': ' + val)
        }
        return props.length ? props : null
      }
      let lines = cursor.split('\n')
      while (lines.length) {
        const parsed = parsePropLine(lines[0])
        if (!parsed) break
        parsed.forEach((prop) => moved.push('\n    ' + prop + ','))
        lines = lines.slice(1)
      }
      if (moved.length) {
        const trimmed = body.replace(/\s+$/, '')
        const fixed = trimmed.endsWith(',') || trimmed.endsWith('{') ? trimmed : trimmed + ','
        body = fixed + moved.join('') + '\n  '
        rest = lines.join('\n')
      }
      out = out.slice(0, dataIdx)
        + 'data () {\n    return {' + body + '\n    }\n  },\n\n  methods: {\n' + rest
    }
  }

  const lastPageClose = out.lastIndexOf('});')
  if (lastPageClose >= 0) {
    out = out.slice(0, lastPageClose) + '}\n}\n' + out.slice(lastPageClose + 3)
  }

  return dedupeMethods(out)
}

PAGES.forEach(({ dir, out }) => {
  const name = dir.split('/').pop()
  const base = path.join(SRC, dir, name)
  const wxml = fs.readFileSync(base + '.wxml', 'utf8')
  const js = fs.readFileSync(base + '.js', 'utf8')
  const wxss = fs.readFileSync(base + '.wxss', 'utf8')

  const vue = '<template>\n  <div class="mp-root">\n' + convertWxml(wxml)
    + '\n  </div>\n</template>\n\n<script>\n' + convertJs(js)
    + '</script>\n\n<style scoped>\n' + convertWxss(wxss) + '\n</style>\n'

  const target = path.join(OUT, out + '.vue')
  fs.mkdirSync(path.dirname(target), { recursive: true })
  fs.writeFileSync(target, vue, 'utf8')
  console.log('generated', out)
})
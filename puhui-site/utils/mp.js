import { getStorageSync, setStorageSync, removeStorageSync } from '~/utils/store.js'

const DEV_API_HOST = 'http://192.168.5.3:8080'

export const BASE_URL = (typeof window !== 'undefined' && window.location.port === '3000') ? DEV_API_HOST : ''

const emit = (name, detail) => {
  if (typeof window === 'undefined') return
  window.dispatchEvent(new window.CustomEvent(name, { detail }))
}

const mapUrl = (url) => {
  if (!url) return '/app'
  if (url.indexOf('/pages') !== 0) return url
  const parts = url.split('?')
  const path = parts[0]
  const query = parts.length > 1 ? '?' + parts.slice(1).join('?') : ''
  let segs = path.replace('/pages/', '').split('/')
  if (segs[0] === 'index') return '/app' + query
  if (segs.length === 3 && segs[1] === segs[2]) segs = [segs[0], segs[1]]
  return '/app/' + segs.join('/') + query
}

const go = (url, replace) => {
  const target = mapUrl(url)
  if (replace) window.location.replace(target)
  else window.location.href = target
}

const actionSheet = (options) => {
  const items = (options && options.itemList) || []
  const mask = document.createElement('div')
  mask.style.cssText = 'position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:9999;display:flex;align-items:flex-end;justify-content:center'
  const box = document.createElement('div')
  box.style.cssText = 'width:100%;max-width:480px;background:#f4f5f7;border-radius:10px 10px 0 0;padding:6px 0 8px'
  const close = () => {
    if (mask.parentNode) mask.parentNode.removeChild(mask)
  }
  items.forEach((item, index) => {
    const btn = document.createElement('div')
    btn.textContent = item
    btn.style.cssText = 'background:#ffffff;color:#1f2937;font-size:16px;text-align:center;padding:14px 0;margin:6px 8px 0;border-radius:8px;cursor:pointer'
    btn.addEventListener('click', () => {
      close()
      if (options.success) options.success({ tapIndex: index })
    })
    box.appendChild(btn)
  })
  const cancel = document.createElement('div')
  cancel.textContent = '取消'
  cancel.style.cssText = 'background:#ffffff;color:#64748b;font-size:16px;text-align:center;padding:14px 0;margin:6px 8px 0;border-radius:8px;cursor:pointer'
  cancel.addEventListener('click', () => {
    close()
    if (options.fail) options.fail({ errMsg: 'showActionSheet:fail cancel' })
  })
  box.appendChild(cancel)
  mask.appendChild(box)
  mask.addEventListener('click', (e) => {
    if (e.target === mask) {
      close()
      if (options.fail) options.fail({ errMsg: 'showActionSheet:fail cancel' })
    }
  })
  document.body.appendChild(mask)
}

const chooseImage = (options) => {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.style.display = 'none'
  document.body.appendChild(input)
  const done = () => {
    if (input.parentNode) input.parentNode.removeChild(input)
  }
  input.addEventListener('change', () => {
    const file = input.files && input.files[0]
    if (!file) {
      done()
      if (options.fail) options.fail({ errMsg: 'chooseImage:fail cancel' })
      return
    }
    const reader = new window.FileReader()
    reader.onload = () => {
      done()
      const path = reader.result
      if (options.success) {
        options.success({ tempFilePaths: [path], tempFiles: [{ path, size: file.size }] })
      }
    }
    reader.onerror = () => {
      done()
      if (options.fail) options.fail({ errMsg: 'chooseImage:fail read error' })
    }
    reader.readAsDataURL(file)
  })
  input.click()
}

const previewImage = (options) => {
  const urls = (options && options.urls) || []
  const current = (options && options.current) || urls[0]
  if (!current) return
  const mask = document.createElement('div')
  mask.style.cssText = 'position:fixed;inset:0;background:rgba(0,0,0,.88);z-index:9999;display:flex;align-items:center;justify-content:center'
  const img = document.createElement('img')
  img.src = current
  img.style.cssText = 'max-width:92vw;max-height:82vh;object-fit:contain'
  mask.appendChild(img)
  mask.addEventListener('click', () => {
    if (mask.parentNode) mask.parentNode.removeChild(mask)
  })
  document.body.appendChild(mask)
}

export const wx = {
  getStorageSync,
  setStorageSync,
  removeStorageSync,
  navigateTo (options) { go(options && options.url, false) },
  redirectTo (options) { go(options && options.url, true) },
  reLaunch (options) { go(options && options.url, false) },
  switchTab (options) { go(options && options.url, false) },
  navigateBack () {
    if (window.history.length > 1) window.history.back()
    else window.location.href = '/app'
  },
  showToast (options) {
    const title = (options && options.title) || ''
    emit('mp-toast', title)
  },
  showLoading (options) { emit('mp-loading', true) },
  hideLoading () { emit('mp-loading', false) },
  setNavigationBarTitle (options) { emit('mp-title', (options && options.title) || '') },
  showModal (options) {
    const opts = options || {}
    const text = opts.content ? opts.content : (opts.title || '')
    const ok = window.confirm(text)
    if (ok) {
      if (opts.success) opts.success({ confirm: true, cancel: false })
    } else if (opts.success) {
      opts.success({ confirm: false, cancel: true })
    }
    if (opts.complete) opts.complete()
  },
  showActionSheet: actionSheet,
  chooseImage,
  previewImage,
  request (options) {
    const opts = options || {}
    const init = {
      method: opts.method || 'GET',
      headers: Object.assign({}, opts.header || {})
    }
    let url = opts.url || ''
    if (opts.data && (init.method === 'GET' || init.method === 'get')) {
      const query = Object.keys(opts.data)
        .filter((key) => opts.data[key] !== undefined && opts.data[key] !== null)
        .map((key) => encodeURIComponent(key) + '=' + encodeURIComponent(opts.data[key]))
        .join('&')
      if (query) url += (url.indexOf('?') >= 0 ? '&' : '?') + query
    } else if (opts.data) {
      init.body = JSON.stringify(opts.data)
      if (!init.headers['Content-Type']) init.headers['Content-Type'] = 'application/json'
    }
    fetch(url, init)
      .then((res) => res.text().then((text) => {
        let data = text
        try { data = JSON.parse(text) } catch (e) { data = text }
        return { data, statusCode: res.status }
      }))
      .then((res) => {
        if (opts.success) opts.success(res)
        if (opts.complete) opts.complete(res)
      })
      .catch((err) => {
        if (opts.fail) opts.fail(err)
        if (opts.complete) opts.complete(err)
      })
  },
  nextTick (fn) { if (typeof fn === 'function') setTimeout(fn, 0) },
  getWindowInfo () {
    return {
      windowWidth: (typeof window !== 'undefined' && window.innerWidth) || 375,
      windowHeight: (typeof window !== 'undefined' && window.innerHeight) || 700,
      pixelRatio: (typeof window !== 'undefined' && window.devicePixelRatio) || 2,
      statusBarHeight: 0
    }
  },
  getFileSystemManager () {
    return {
      readFile (options) {
        if (options && options.success) options.success({ data: (options.path || '') })
      }
    }
  },
  createSelectorQuery () {
    const state = { selector: '', fields: {}, all: false }
    const chain = {
      select (sel) { state.selector = sel; return chain },
      selectAll (sel) { state.selector = sel; state.all = true; return chain },
      fields (fields) { state.fields = fields || {}; return chain },
      boundingClientRect () { state.fields = { size: true }; return chain },
      exec (cb) {
        const nodes = state.selector ? document.querySelectorAll(state.selector) : []
        const list = []
        Array.prototype.forEach.call(nodes, (node) => {
          const rect = node.getBoundingClientRect()
          list.push({
            node,
            id: node.id,
            dataset: node.dataset || {},
            width: rect.width,
            height: rect.height,
            left: rect.left,
            top: rect.top
          })
        })
        if (typeof cb === 'function') cb(state.all ? list : [list[0] || null])
      }
    }
    return chain
  },
  getUserProfile (options) {
    const opts = options || {}
    const userInfo = { nickName: '微信患者', avatarUrl: '', gender: 0 }
    setTimeout(() => {
      if (opts.success) opts.success({ userInfo, errMsg: 'getUserProfile:ok' })
      if (opts.complete) opts.complete({ userInfo, errMsg: 'getUserProfile:ok' })
    }, 0)
  },
  login (options) {
    const opts = options || {}
    setTimeout(() => {
      const res = { code: 'MOCK_H5_LOGIN', errMsg: 'login:ok' }
      if (opts.success) opts.success(res)
      if (opts.complete) opts.complete(res)
    }, 0)
  },
  setClipboardData (options) {
    const text = (options && options.data) || ''
    if (navigator.clipboard) navigator.clipboard.writeText(text)
    if (options && options.success) options.success()
  },
  makePhoneCall (options) {
    const phone = (options && options.phoneNumber) || ''
    if (phone) window.location.href = 'tel:' + phone
  },
  vibrateShort () {}
}

export const getCurrentPages = () => [{ route: 'pages/index/index' }]

export const mpPageMixin = {
  created () {
    const vm = this
    Object.defineProperty(vm, 'data', {
      get () { return vm.$data },
      configurable: true
    })
  },
  mounted () {
    this.$nextTick(() => {
      if (typeof this.onLoad === 'function') this.onLoad(this.$route.query || {})
      if (typeof this.onShow === 'function') this.onShow()
    })
  },
  beforeDestroy () {
    if (typeof this.onHide === 'function') this.onHide()
    if (typeof this.onUnload === 'function') this.onUnload()
  },
  methods: {
    mpEvent (name, e) {
      const fn = this[name]
      if (typeof fn !== 'function') return undefined
      const target = (e && e.target) || null
      const currentTarget = (e && e.currentTarget) || target
      const value = target ? target.value : undefined
      const detail = Object.assign({}, (e && e.detail) || {}, { value })
      return fn.call(this, {
        type: e && e.type,
        detail,
        target,
        currentTarget
      })
    },
    setData (patch, cb) {
      if (patch && typeof patch === 'object') {
        Object.keys(patch).forEach((key) => {
          if (key.indexOf('.') >= 0 || key.indexOf('[') >= 0) {
            const segs = key.replace(/\[(\d+)\]/g, '.$1').split('.')
            let target = this
            for (let i = 0; i < segs.length - 1; i++) {
              target = target[segs[i]]
              if (!target) return
            }
            this.$set(target, segs[segs.length - 1], patch[key])
            return
          }
          if (key in this.$data) this[key] = patch[key]
          else this.$set(this, key, patch[key])
        })
      }
      if (typeof cb === 'function') this.$nextTick(() => cb())
    }
  }
}
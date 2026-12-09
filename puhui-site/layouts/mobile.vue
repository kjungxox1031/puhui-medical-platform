<template>
  <div class="mp-app">
    <div class="mp-nav">
      <div class="mp-nav-inner">
        <div class="mp-nav-back" @click="handleBack">
          <span>‹</span>
        </div>
        <div class="mp-nav-title">{{ navTitle }}</div>
        <div class="mp-nav-right"></div>
      </div>
    </div>
    <div class="mp-content">
      <nuxt/>
    </div>
    <div v-if="loading" class="mp-loading">
      <div class="mp-loading-box">
        <div class="mp-loading-spin"></div>
        <div class="mp-loading-text">{{ loadingText }}</div>
      </div>
    </div>
    <div v-if="toastShow" class="mp-toast">{{ toastText }}</div>
  </div>
</template>

<script>
export default {
  provide () {
    return { mp: this }
  },
  data () {
    return {
      navTitle: '普惠互联网医院',
      toastText: '',
      toastShow: false,
      loading: false,
      loadingText: '加载中'
    }
  },
  mounted () {
    window.addEventListener('mp-title', this.onTitle)
    window.addEventListener('mp-toast', this.onToast)
    window.addEventListener('mp-loading', this.onLoading)
  },
  beforeDestroy () {
    window.removeEventListener('mp-title', this.onTitle)
    window.removeEventListener('mp-toast', this.onToast)
    window.removeEventListener('mp-loading', this.onLoading)
  },
  methods: {
    onTitle (e) {
      this.setTitle(e.detail)
    },
    onToast (e) {
      this.showToast(e.detail)
    },
    onLoading (e) {
      this.loading = !!e.detail
    },
    setTitle (title) {
      if (title) this.navTitle = title
    },
    handleBack () {
      if (window.history.length > 1) {
        window.history.back()
      } else {
        window.location.href = '/app'
      }
    },
    showToast (text) {
      this.toastText = String(text || '')
      this.toastShow = true
      if (this._toastTimer) clearTimeout(this._toastTimer)
      this._toastTimer = setTimeout(() => {
        this.toastShow = false
      }, 1800)
    }
  }
}
</script>

<style scoped>
.mp-app {
  min-height: 100vh;
  background: #e9eaec;
}

.mp-nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 44px;
  background: #1e2229;
  z-index: 100;
}

.mp-nav-inner {
  max-width: 480px;
  height: 44px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  position: relative;
}

.mp-nav-back {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 22px;
  line-height: 1;
  cursor: pointer;
  position: relative;
  z-index: 2;
}

.mp-nav-title {
  position: absolute;
  left: 44px;
  right: 44px;
  text-align: center;
  color: #ffffff;
  font-size: 17px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  pointer-events: none;
}

.mp-nav-right {
  width: 44px;
  height: 44px;
}

.mp-content {
  max-width: 480px;
  min-height: calc(100vh - 44px);
  margin: 0 auto;
  padding-top: 44px;
  box-sizing: border-box;
  background: #f4f6f8;
}

.mp-toast {
  position: fixed;
  left: 50%;
  top: 45%;
  transform: translate(-50%, -50%);
  max-width: 260px;
  padding: 12px 18px;
  background: rgba(15, 23, 42, 0.82);
  color: #ffffff;
  font-size: 14px;
  border-radius: 6px;
  z-index: 200;
  text-align: center;
  word-break: break-all;
}

.mp-loading {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 300;
}

.mp-loading-box {
  min-width: 104px;
  padding: 16px 18px 14px;
  background: rgba(15, 23, 42, 0.82);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.mp-loading-spin {
  width: 22px;
  height: 22px;
  border: 2px solid rgba(255, 255, 255, 0.32);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: mp-spin 0.8s linear infinite;
}

.mp-loading-text {
  margin-top: 8px;
  color: #ffffff;
  font-size: 13px;
}

@keyframes mp-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

<style>
.mp-app,
.mp-app *,
.mp-app *::before,
.mp-app *::after {
  box-sizing: border-box;
}

.mp-app {
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Helvetica Neue', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  color: #222222;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  -webkit-tap-highlight-color: transparent;
}

.mp-app img {
  display: block;
  max-width: 100%;
}

.mp-app input,
.mp-app textarea,
.mp-app button {
  font-family: inherit;
  font-size: inherit;
  color: inherit;
  background: transparent;
  border: none;
  outline: none;
  padding: 0;
  margin: 0;
  -webkit-appearance: none;
  appearance: none;
}
</style>
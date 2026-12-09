<template>
  <div class="redirect-page">
    <div class="redirect-logo">
      <span class="redirect-cross">+</span>
    </div>
    <div class="redirect-title">普惠互联网医院</div>
    <div class="redirect-text">正在进入移动端首页…</div>
    <a class="redirect-link" href="/app">若未自动跳转，请点击这里</a>
  </div>
</template>

<script>
export default {
  layout: 'empty',
  mounted () {
    window.location.replace('/app' + this.queryString())
  },
  methods: {
    queryString () {
      const query = this.$route.query || {}
      const keys = Object.keys(query)
      if (!keys.length) return ''
      return '?' + keys
        .map((key) => encodeURIComponent(key) + '=' + encodeURIComponent(query[key]))
        .join('&')
    }
  }
}
</script>

<style scoped>
.redirect-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f4f5f7;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.redirect-logo {
  width: 64px;
  height: 64px;
  border-radius: 18px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 20px rgba(22, 163, 74, 0.28);
}

.redirect-cross {
  color: #ffffff;
  font-size: 36px;
  font-weight: 700;
  line-height: 1;
}

.redirect-title {
  margin-top: 16px;
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
}

.redirect-text {
  margin-top: 8px;
  font-size: 13px;
  color: #6b7280;
}

.redirect-link {
  margin-top: 18px;
  font-size: 13px;
  color: #16a34a;
  text-decoration: none;
}
</style>
<template>
  <div class="mp-root">
<div class="container">
<div class="detail-card">
<div class="detail-head">
<span class="detail-tag">{{typeLabel}}</span>
<span class="detail-time">{{time}}</span>
</div>
<div class="detail-title">{{title}}</div>
<div class="detail-desc">{{desc}}</div>
</div>
</div>
  </div>
</template>

<script>
const TYPE_LABEL = {
  pay: "支付订单",
  book: "挂号通知",
  guide: "导诊提醒",
  visit: "就诊提醒",
  invoice: "电子发票",
  cancel: "退号通知"
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    title: "",
    desc: "",
    time: "",
    typeLabel: ""
  
    }
  },

  methods: {
onLoad(options) {
    const type = decodeURIComponent(options.type || "");
    this.setData({
      title: decodeURIComponent(options.title || ""),
      desc: decodeURIComponent(options.desc || ""),
      time: decodeURIComponent(options.time || ""),
      typeLabel: TYPE_LABEL[type] || "就医消息"
    });
  }
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f5f7;
}

.container {
  padding: 12px;
}

.detail-card {
  background: #fff;
  border-radius: 6px;
  padding: 14px;
}

.detail-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-tag {
  font-size: 11px;
  color: #0f766e;
  background: #f0fdfa;
  padding: 2px 7px;
  border-radius: 10px;
}

.detail-time {
  font-size: 11px;
  color: #b9c0c8;
}

.detail-title {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a1a;
  margin-top: 10px;
}

.detail-desc {
  font-size: 13.5px;
  color: #333;
  line-height: 1.75;
  margin-top: 9px;
}
</style>

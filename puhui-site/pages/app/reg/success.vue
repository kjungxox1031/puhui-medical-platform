<template>
  <div class="mp-root">
<div class="container">
<div class="success-card">
<div class="success-icon">✓</div>
<div class="success-title">{{order && order.visit_type === 'online' ? '在线问诊开通成功' : '挂号成功'}}</div>
<div class="success-sub">{{order && order.visit_type === 'online' ? '请到消息模块查看会话，直接向医生发送症状描述' : '请按预约时段提前到院签到就诊'}}</div>
</div>
<div class="section" v-if="order">
<div class="sec-title">
<span class="sec-title-text">挂号凭证</span>
<span class="badge">{{order.status}}</span>
</div>
<div class="info-row"><span class="info-label">订单号</span><span class="info-value">{{order.order_id}}</span></div>
<div class="info-row"><span class="info-label">就诊人</span><span class="info-value">{{order.patient}}</span></div>
<div class="info-row"><span class="info-label">科室</span><span class="info-value">{{order.dept}}</span></div>
<div class="info-row"><span class="info-label">医生</span><span class="info-value">{{order.doctor}}</span></div>
<div class="info-row"><span class="info-label">时段</span><span class="info-value">{{order.label}}</span></div>
<div class="info-row"><span class="info-label">挂号费</span><span class="info-value fee">¥{{order.fee}}</span></div>
<div class="info-row"><span class="info-label">预约账号</span><span class="info-value">{{order.account}}</span></div>
<div class="info-row"><span class="info-label">下单时间</span><span class="info-value">{{order.time}}</span></div>
</div>
<div class="tips-card">
温馨提示：同一就诊人同一科室当日仅可预约一次。如需取消，请在就诊前 2 小时操作。
</div>
<button class="btn-primary btn-full" @click="viewOrders">返回个人中心</button>
<button class="btn-ghost btn-full" @click="goHome">返回首页</button>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    order: null
  
    }
  },

  methods: {
onLoad(options) {
    const orderId = decodeURIComponent(options.order_id || "");
    const orders = booking.getLocalOrders();
    const order = orders.find((item) => item.order_id === orderId) || orders[0] || null;
    this.setData({ order });
  },

  goHome() {
    wx.reLaunch({ url: "/pages/index/index" });
  },

  viewOrders() {
    wx.reLaunch({ url: "/pages/index/index?panel=mine" });
  }
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f7f9;
  padding-bottom: 20px;
}

.container {
  padding: 12px;
}

.success-card {
  background: #fff;
  border-radius: 9px;
  padding: 20px 12px;
  text-align: center;
  margin-bottom: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.success-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #0d9488;
  color: #fff;
  font-size: 23px;
  line-height: 48px;
  margin: 0 auto 9px;
}

.success-title {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}

.success-sub {
  font-size: 11.5px;
  color: #64748b;
  margin-top: 5px;
}

.section {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.sec-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 9px;
}

.sec-title-text {
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.badge {
  font-size: 10.5px;
  padding: 2px 7px;
  border-radius: 10px;
  background: #dcfce7;
  color: #15803d;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 7px 0;
  border-bottom: 0.5px dashed #e2e8f0;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 12px;
  color: #64748b;
}

.info-value {
  font-size: 12.5px;
  color: #1e293b;
  font-weight: 600;
  text-align: right;
  max-width: 70%;
}

.fee {
  color: #dc2626;
}

.tips-card {
  background: #f0fdfa;
  border: 0.5px solid #99f6e4;
  border-radius: 7px;
  padding: 9px 10px;
  font-size: 11px;
  color: #0f766e;
  line-height: 1.6;
  margin-bottom: 12px;
}

.btn-primary {
  background: #0d9488;
  color: #fff;
  border-radius: 6px;
  font-size: 13px;
  padding: 8px 12px;
  line-height: 1.4;
}

.btn-ghost {
  margin-top: 8px;
  background: #fff;
  color: #0f766e;
  border: 0.5px solid #0d9488;
  border-radius: 6px;
  font-size: 13px;
  padding: 8px 12px;
  line-height: 1.4;
}

.btn-full {
  width: 100%;
  text-align: center;
}
</style>

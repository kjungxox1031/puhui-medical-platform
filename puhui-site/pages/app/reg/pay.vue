<template>
  <div class="mp-root">
<div class="container" v-if="order">
<div class="head-card">
<div class="head-title">{{isOnline ? '在线问诊支付' : '挂号费支付'}}</div>
<div class="head-sub">支付成功后{{isOnline ? '等待医生接诊，接诊后可发送消息' : '可在挂号凭证中查看就诊信息'}}</div>
<div class="step-bar">
<div class="step-item done">1 选号源</div>
<div class="step-item active">2 支付</div>
<div class="step-item">3 {{isOnline ? '等待接诊' : '挂号完成'}}</div>
</div>
</div>
<div class="amount-card">
<span class="amount-label">待支付金额</span>
<div class="amount-value"><span class="amount-unit">¥</span>{{fee}}</div>
<span class="amount-tip">{{isOnline ? '在线图文问诊 · 48 小时内回复' : '门诊挂号费'}}</span>
</div>
<div class="section">
<div class="sec-title">
<span class="sec-title-text">订单信息</span>
<span :class="`badge ${order.pay_status === 'unpaid' ? 'badge-warn' : ''}`">{{order.status}}</span>
</div>
<div class="info-row"><span class="info-label">订单号</span><span class="info-value">{{order.order_id}}</span></div>
<div class="info-row"><span class="info-label">就诊人</span><span class="info-value">{{order.patient}}</span></div>
<div class="info-row"><span class="info-label">科室</span><span class="info-value">{{order.dept}}</span></div>
<div class="info-row"><span class="info-label">医生</span><span class="info-value">{{order.doctor}}</span></div>
<div class="info-row"><span class="info-label">项目</span><span class="info-value">{{order.label}}</span></div>
<div class="info-row"><span class="info-label">下单时间</span><span class="info-value">{{order.time}}</span></div>
</div>
<div class="section">
<div class="sec-title"><span class="sec-title-text">支付方式</span></div>
<div :class="`pay-row ${method === 'wechat' ? 'pay-active' : ''}`" data-method="wechat" @click="chooseMethod">
<div class="pay-icon wx">微</div>
<div class="pay-main">
<span class="pay-name">微信支付</span>
<span class="pay-desc">推荐使用微信支付，安全便捷</span>
</div>
<div :class="`pay-radio ${method === 'wechat' ? 'checked' : ''}`">{{method === 'wechat' ? '✓' : ''}}</div>
</div>
<div :class="`pay-row ${method === 'balance' ? 'pay-active' : ''}`" data-method="balance" @click="chooseMethod">
<div class="pay-icon balance">余</div>
<div class="pay-main">
<span class="pay-name">就诊卡余额</span>
<span class="pay-desc">从电子就诊卡预存余额中扣款</span>
</div>
<div :class="`pay-radio ${method === 'balance' ? 'checked' : ''}`">{{method === 'balance' ? '✓' : ''}}</div>
</div>
</div>
<button :class="`btn-primary btn-full ${paying ? 'btn-disabled' : ''}`" @click="pay">{{paying ? '支付中...' : ('确认支付 ¥' + fee)}}</button>
<div class="ghost-link" @click="cancelPay">暂不支付，稍后在门诊缴费中支付</div>
<div class="ghost-link ghost-danger" @click="cancelOrder">取消订单，释放号源</div>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = () => {
  const d = new Date();
  return `${d.getMonth() + 1}月${d.getDate()}日 ${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    order: null,
    fee: 0,
    isOnline: false,
    user: null,
    account: "",
    method: "wechat",
    paying: false
  
    }
  },

  methods: {
onLoad(options) {
    const user = wx.getStorageSync("med_user") || null;
    const orderId = decodeURIComponent(options.order_id || "");
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showModal({
        title: "订单不存在",
        content: "未找到待支付的挂号订单，请返回重新预约。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (!booking.isUnpaid(order)) {
      this.goNext(order);
      return;
    }
    this.setData({
      order,
      fee: booking.feeOf(order),
      isOnline: booking.visitTypeOf(order) === "online",
      user,
      account: order.account || (user ? (user.masked_phone || user.phone || user.nickname || "") : "")
    });
  },

  chooseMethod(e) {
    const method = e.currentTarget.dataset.method;
    if (!method || this.data.paying) return;
    this.setData({ method });
  },

  pay() {
    if (this.data.paying || !this.data.order) return;
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "支付前需要先完成登录，请返回首页登录后再支付。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    const order = this.data.order;
    if (!order.bill_id) {
      wx.showModal({
        title: "无法支付",
        content: "该订单未在院内系统生成缴费单号，请返回重新预约后再支付。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    this.setData({ paying: true });
    wx.showLoading({ title: "支付中", mask: true });
    wx.request({
      url: `${BASE_URL}/api/pay`,
      method: "POST",
      timeout: 5000,
      header: { "Content-Type": "application/json", token: user.token },
      data: {
        bill_id: order.bill_id || order.order_id,
        order_id: order.order_id,
        fee: this.data.fee,
        pay_way: this.data.method === "balance" ? "就诊卡余额" : "微信支付"
      },
      success: (r) => {
        wx.hideLoading();
        const res = (r && r.data) || {};
        if (res.code === 401) {
          this.setData({ paying: false });
          wx.showModal({
            title: "登录已失效",
            content: "请返回首页重新登录后再支付。",
            showCancel: false,
            success: () => wx.navigateBack()
          });
          return;
        }
        if (res.code === 200) {
          this.finishPay();
          return;
        }
        this.setData({ paying: false });
        wx.showModal({
          title: "支付失败",
          content: (res.message || res.msg) || "支付接口未返回 code=200，请检查后端 /api/pay 返回结构。",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        this.setData({ paying: false });
        wx.showModal({
          title: "支付请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端服务可用。`,
          showCancel: false
        });
      }
    });
  },

  finishPay() {
    const order = this.data.order;
    const online = booking.visitTypeOf(order) === "online";
    const paid = booking.updateLocalOrder(order.order_id, online
      ? { pay_status: "paid", status: "待接诊", consult_status: "pending", pay_time: formatNow(), pay_way: this.data.method === "balance" ? "就诊卡余额" : "微信支付" }
      : { pay_status: "paid", status: "已预约", pay_time: formatNow(), pay_way: this.data.method === "balance" ? "就诊卡余额" : "微信支付" }) || order;
    this.setData({ paying: false });
    wx.showToast({ title: online ? "支付成功，等待医生接诊" : "支付成功", icon: "success" });
    setTimeout(() => this.goNext(paid), 700);
  },

  goNext(order) {
    if (!order) return;
    if (booking.visitTypeOf(order) === "online") {
      wx.redirectTo({
        url: `/pages/order/consultdetail/consultdetail?order_id=${encodeURIComponent(order.order_id)}&patient=${encodeURIComponent(order.patient || "")}`
      });
      return;
    }
    wx.redirectTo({
      url: `/pages/reg/success/success?order_id=${encodeURIComponent(order.order_id)}`
    });
  },

  cancelPay() {
    if (this.data.paying) return;
    wx.showModal({
      title: "暂不支付",
      content: "订单已保留在「门诊缴费」中，可稍后继续支付。",
      confirmText: "去门诊缴费",
      cancelText: "继续支付",
      success: (res) => {
        if (res.confirm) {
          wx.reLaunch({ url: "/pages/index/index?panel=pay" });
        }
      }
    });
  },

  cancelOrder() {
    if (this.data.paying) return;
    const order = this.data.order;
    wx.showModal({
      title: "取消订单",
      content: `确认取消订单 ${order.order_id} 吗？取消后号源释放，需重新预约。`,
      confirmText: "确认取消",
      confirmColor: "#e11d48",
      success: (res) => {
        if (!res.confirm) return;
        booking.cancelLocalOrder(order.order_id, { reason: "用户在支付页取消订单" });
        wx.showToast({ title: "已取消订单", icon: "success" });
        setTimeout(() => {
          wx.reLaunch({ url: "/pages/index/index?panel=pay" });
        }, 600);
      }
    });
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

.head-card {
  background: linear-gradient(135deg, #0f766e, #0d9488);
  color: #fff;
  padding: 13px;
  border-radius: 9px;
  margin-bottom: 10px;
}

.head-title {
  font-size: 15px;
  font-weight: 700;
}

.head-sub {
  font-size: 11.5px;
  opacity: 0.92;
  margin-top: 5px;
}

.step-bar {
  display: flex;
  gap: 6px;
  margin-top: 9px;
}

.step-item {
  flex: 1;
  text-align: center;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.75);
  background: rgba(255, 255, 255, 0.15);
  border-radius: 12px;
  padding: 4px 0;
}

.step-item.done {
  color: #fff;
  background: rgba(255, 255, 255, 0.28);
}

.step-item.active {
  color: #0f766e;
  background: #fff;
  font-weight: 700;
}

.amount-card {
  background: #fff;
  border-radius: 8px;
  padding: 18px 12px;
  margin-bottom: 10px;
  text-align: center;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.amount-label {
  font-size: 11.5px;
  color: #64748b;
}

.amount-value {
  font-size: 29px;
  font-weight: 700;
  color: #dc2626;
  margin: 6px 0 3px;
}

.amount-unit {
  font-size: 14px;
  margin-right: 2px;
}

.amount-tip {
  font-size: 11px;
  color: #94a3b8;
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

.badge-warn {
  background: #fef3c7;
  color: #b45309;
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

.pay-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px;
  border: 0.5px solid #e2e8f0;
  border-radius: 7px;
  margin-bottom: 7px;
}

.pay-row:last-child {
  margin-bottom: 0;
}

.pay-active {
  border-color: #0d9488;
  background: #f0fdfa;
}

.pay-icon {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #fff;
  flex-shrink: 0;
}

.pay-icon.wx {
  background: #22c55e;
}

.pay-icon.balance {
  background: #0ea5e9;
}

.pay-main {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.pay-name {
  font-size: 13px;
  color: #1e293b;
  font-weight: 600;
}

.pay-desc {
  font-size: 10.5px;
  color: #94a3b8;
  margin-top: 2px;
}

.pay-radio {
  width: 17px;
  height: 17px;
  border: 0.5px solid #cbd5e1;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #fff;
  flex-shrink: 0;
  box-sizing: border-box;
}

.pay-radio.checked {
  background: #0d9488;
  border-color: #0d9488;
}

.btn-primary {
  background: #0d9488;
  color: #fff;
  border-radius: 6px;
  font-size: 13px;
  padding: 8px 12px;
  line-height: 1.4;
}

.btn-full {
  width: 100%;
  text-align: center;
}

.btn-disabled {
  background: #94a3b8;
  color: #fff;
}

.ghost-link {
  text-align: center;
  font-size: 11.5px;
  color: #64748b;
  margin-top: 11px;
}

.ghost-danger {
  color: #e11d48;
  margin-top: 8px;
}
</style>
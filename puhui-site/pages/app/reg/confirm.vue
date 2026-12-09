<template>
  <div class="mp-root">
<div class="container">
<div class="head-card">
<div class="head-title">第 3 步 · 确认挂号信息</div>
<div class="head-sub">请核对就诊人与号源信息，提交后不可重复挂号</div>
<div class="step-bar">
<div class="step-item done">1 选科室</div>
<div class="step-item done">2 选号源</div>
<div class="step-item active">3 确认挂号</div>
</div>
</div>
<div class="warn-card" v-if="duplicateOrder">
<div class="warn-title">⚠️ 不可重复挂号</div>
<div class="warn-text">【{{patient}}】今日已预约 {{dept}}（订单号：{{duplicateOrder.order_id}}），请勿重复挂号。</div>
<button class="btn-ghost" @click="viewMyOrders">查看我的预约</button>
</div>
<div class="section">
<div class="sec-title">
<span class="sec-title-text">挂号信息确认</span>
<span class="badge">今日</span>
</div>
<div class="info-row"><span class="info-label">就诊人</span><span class="info-value">{{patient}}</span></div>
<div class="info-row"><span class="info-label">科室</span><span class="info-value">{{dept}}</span></div>
<div class="info-row"><span class="info-label">医生</span><span class="info-value">{{doctor}} · {{title}}</span></div>
<div class="info-row"><span class="info-label">时段</span><span class="info-value">{{label}}</span></div>
<div class="info-row"><span class="info-label">挂号费</span><span class="info-value fee">¥{{fee}}</span></div>
<div class="info-row"><span class="info-label">预约账号</span><span class="info-value">{{account}}</span></div>
</div>
<div class="section">
<div class="sec-title"><span class="sec-title-text">就诊须知</span></div>
<div class="notice-line">1. 请于就诊时段前 15 分钟到院签到，逾期号源作废。</div>
<div class="notice-line">2. 同一就诊人同一科室当日仅可预约一次，请勿重复挂号。</div>
<div class="notice-line">3. 如需取消，请在就诊前 2 小时操作，费用原路退回。</div>
<div class="agree-row" @click="toggleAgree">
<div :class="`checkbox ${agreed ? 'checked' : ''}`">{{agreed ? '✓' : ''}}</div>
<span class="agree-text">我已阅读并同意《互联网医院预约挂号须知》</span>
</div>
</div>
<button :class="`btn-primary btn-full ${(!agreed || duplicateOrder || submitting) ? 'btn-disabled' : ''}`" @click="submitOrder">
{{submitting ? '提交中...' : (duplicateOrder ? '已存在挂号，无法提交' : '确认挂号并提交')}}
</button>
<div class="hint-line">提交后将生成挂号订单，请确认信息无误</div>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = () => {
  const now = new Date();
  return `${now.getMonth() + 1}月${now.getDate()}日 ${pad(now.getHours())}:${pad(now.getMinutes())}`;
};

const formatDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    dept: "",
    patient: "",
    doctor: "",
    title: "",
    fee: "",
    slotId: "",
    period: "",
    label: "",
    user: null,
    account: "",
    agreed: false,
    submitting: false,
    duplicateOrder: null
  
    }
  },

  methods: {
onLoad(options) {
    const user = wx.getStorageSync("med_user") || null;
    const account = user ? (user.masked_phone || user.phone || user.nickname || "已实名") : "未登录";
    this.setData({
      dept: decodeURIComponent(options.dept || ""),
      patient: decodeURIComponent(options.patient || ""),
      doctor: decodeURIComponent(options.doctor || ""),
      title: decodeURIComponent(options.title || ""),
      fee: decodeURIComponent(options.fee || ""),
      slotId: decodeURIComponent(options.slot_id || ""),
      period: decodeURIComponent(options.period || ""),
      label: decodeURIComponent(options.label || ""),
      user,
      account
    });
    this.loadOrders();
  },

  loadOrders() {
    const header = {};
    if (this.data.user && this.data.user.token) {
      header.token = this.data.user.token;
    }
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header,
      success: (r) => {
        const remote = r.data && r.data.code === 200 && r.data.data ? r.data.data.orders : [];
        this.applyOrders(remote);
      },
      fail: () => {
        this.applyOrders([]);
      }
    });
  },

  applyOrders(remoteOrders) {
    const patient = this.data.patient;
    const remote = booking.normalizeOrders(remoteOrders || [], patient);
    const local = booking.getLocalOrders().filter((item) => item.patient === patient);
    const orders = booking.mergeOrders(remote, local);
    const duplicateOrder = booking.findDuplicate(orders, { patient, dept: this.data.dept, visitType: "offline" });
    this.setData({ duplicateOrder });
  },

  toggleAgree() {
    this.setData({ agreed: !this.data.agreed });
  },

  submitOrder() {
    if (this.data.submitting) return;
    if (this.data.duplicateOrder) {
      wx.showModal({
        title: "不可重复挂号",
        content: `【${this.data.patient}】今日已预约 ${this.data.dept}，请勿重复挂号。`,
        showCancel: false
      });
      return;
    }
    if (!this.data.agreed) {
      wx.showToast({ title: "请先勾选预约挂号须知", icon: "none" });
      return;
    }
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "登录状态已失效，请返回首页重新登录后再挂号。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    const localOrders = booking.getLocalOrders().filter((item) => item.patient === this.data.patient);
    const duplicate = booking.findDuplicate(localOrders, {
      patient: this.data.patient,
      dept: this.data.dept,
      visitType: "offline"
    });
    if (duplicate) {
      this.setData({ duplicateOrder: duplicate });
      wx.showToast({ title: "该科室今日已挂号", icon: "none" });
      return;
    }
    this.setData({ submitting: true });
    wx.request({
      url: `${BASE_URL}/api/register`,
      method: "POST",
      header: { "Content-Type": "application/json", token: user.token },
      data: {
        patient: this.data.patient,
        dept: this.data.dept,
        doctor: this.data.doctor,
        slot_id: this.data.slotId,
        period: this.data.period,
        fee: this.data.fee
      },
      success: (r) => {
        const res = r.data || {};
        if (res.code === 200) {
          this.resolveBill();
          return;
        }
        if (res.code === 401) {
          this.setData({ submitting: false });
          wx.showModal({
            title: "登录已失效",
            content: "请返回首页重新登录后再挂号。",
            showCancel: false,
            success: () => wx.navigateBack()
          });
          return;
        }
        this.setData({ submitting: false });
        wx.showModal({
          title: "挂号失败",
          content: res.message || res.msg || "请稍后重试",
          showCancel: false
        });
      },
      fail: (err) => {
        this.setData({ submitting: false });
        wx.showModal({
          title: "挂号请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端 /api/register 可用。`,
          showCancel: false
        });
      }
    });
  },

  resolveBill() {
    const user = this.data.user;
    const knownOrderIds = booking.getLocalOrders().map((item) => item.order_id);
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header: { token: user.token },
      success: (r) => {
        const d = r.data && r.data.code === 200 ? r.data.data : null;
        this.finishOrder(booking.pickCreated(d, {
          dept: this.data.dept,
          doctor: this.data.doctor,
          knownOrderIds
        }));
      },
      fail: () => this.finishOrder(null)
    });
  },

  finishOrder(created) {
    const remote = created || {};
    const orderId = remote.order_id || booking.generateOrderId();
    const now = new Date();
    const order = {
      order_id: orderId,
      bill_id: remote.bill_id || "",
      patient: this.data.patient,
      dept: this.data.dept,
      doctor: this.data.doctor,
      title: this.data.title,
      fee: this.data.fee,
      slot_id: this.data.slotId,
      period: this.data.period,
      label: this.data.label,
      date: formatDate(now),
      weekday: WEEK_NAMES[now.getDay()],
      time_range: String(this.data.label || "").replace(/^今天\s*/, ""),
      hospital: HOSPITAL_NAME,
      status: "待支付",
      pay_status: "unpaid",
      visit_type: "offline",
      account: this.data.account,
      time: formatNow(),
      created_at: now.getTime()
    };
    booking.saveLocalOrder(order);
    this.setData({ submitting: false });
    wx.redirectTo({
      url: `/pages/reg/pay/pay?order_id=${encodeURIComponent(orderId)}`
    });
  },

  viewMyOrders() {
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

.warn-card {
  background: #fef2f2;
  border: 0.5px solid #fca5a5;
  border-radius: 7px;
  padding: 10px;
  margin-bottom: 10px;
}

.warn-title {
  font-size: 13px;
  font-weight: 700;
  color: #b91c1c;
}

.warn-text {
  font-size: 11px;
  color: #7f1d1d;
  margin-top: 4px;
  line-height: 1.5;
}

.btn-ghost {
  margin-top: 8px;
  background: #fff;
  color: #b91c1c;
  border: 0.5px solid #fca5a5;
  border-radius: 6px;
  font-size: 12px;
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

.notice-line {
  font-size: 11.5px;
  color: #475569;
  line-height: 1.7;
}

.agree-row {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 10px;
  padding-top: 9px;
  border-top: 0.5px dashed #e2e8f0;
}

.checkbox {
  width: 17px;
  height: 17px;
  border: 0.5px solid #cbd5e1;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #fff;
  flex-shrink: 0;
}

.checkbox.checked {
  background: #0d9488;
  border-color: #0d9488;
}

.agree-text {
  font-size: 11.5px;
  color: #334155;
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

.hint-line {
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.6;
  margin-top: 7px;
  text-align: center;
}
</style>

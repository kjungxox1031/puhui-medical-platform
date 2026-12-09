<template>
  <div class="mp-root">
<div class="page" v-if="view">
<div :class="`status-head status-${view.statusType}`">
<div class="status-row">
<div class="status-icon">{{view.statusIcon}}</div>
<span class="status-text">{{view.statusText}}</span>
</div>
<span class="status-sub">{{view.statusSub}}</span>
</div>
<div class="doctor-card" @click="openChat">
<div class="doc-avatar">{{view.avatarChar}}</div>
<div class="doc-main">
<div class="doc-title-row">
<span class="doc-name">{{view.doctor}}</span>
<span class="doc-tag" v-if="view.expertTag">{{view.expertTag}}</span>
</div>
<span class="doc-sub">{{view.hospital}}  {{view.dept}}</span>
</div>
<span class="card-arrow">›</span>
</div>
<div class="info-card">
<span class="info-title">预约信息</span>
<div class="info-row">
<span class="info-label">问诊类型</span>
<span class="info-value">{{view.visitTypeText}}</span>
</div>
<div class="info-row">
<span class="info-label">预约时间：</span>
<span class="info-value">{{view.appointment}}</span>
</div>
<div class="info-row">
<span class="info-label">问诊人</span>
<span class="info-value">{{view.patient}}</span>
</div>
<div class="info-row">
<span class="info-label">证件号</span>
<span class="info-value">{{view.idCard}}</span>
</div>
<div class="info-row info-row-link" @click="openRecord">
<span class="info-label">病历</span>
<span class="card-arrow">›</span>
</div>
</div>
<div class="info-card">
<span class="info-title">订单信息</span>
<div class="info-row">
<span class="info-label">订单生成时间：</span>
<span class="info-value">{{view.createTime}}</span>
</div>
<div class="info-row">
<span class="info-label">订单编号：</span>
<span class="info-value">{{view.orderId}}</span>
</div>
<div class="info-row">
<span class="info-label">付款时间：</span>
<span class="info-value">{{view.payTime}}</span>
</div>
<div class="info-row">
<span class="info-label">付款方式：</span>
<span class="info-value">{{view.payWay}}</span>
</div>
<div class="info-row">
<span class="info-label">付款金额：</span>
<span class="info-value">{{view.amount}}元</span>
</div>
</div>
<div class="foot">
<div v-if="view.canPay" class="btn-main" @click="goPay">去支付</div>
<div v-else-if="view.canChat" class="btn-main" @click="openChat">进入问诊</div>
<div v-else class="btn-main btn-wait" @click="openChat">{{view.footText}}</div>
</div>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'
import patients from '~/utils/patients.js'

const HOSPITAL_NAME = "普惠互联网医院";

const pad = (n) => (Number(n) < 10 ? "0" + Number(n) : String(Number(n)));

const periodText = (period) => {
  const value = String(period || "");
  if (value === "am" || value.indexOf("上午") >= 0) return "上午";
  if (value === "pm" || value.indexOf("下午") >= 0) return "下午";
  return "";
};

const timeTextOf = (order) => {
  const raw = String((order && (order.pay_time || order.time)) || "").trim();
  if (!raw) return "--";
  const iso = raw.match(/(\d{4})-(\d{1,2})-(\d{1,2})[ T](\d{1,2}):(\d{2})(?::(\d{2}))?/);
  if (iso) {
    return iso[1] + "-" + pad(iso[2]) + "-" + pad(iso[3]) + " " + pad(iso[4]) + ":" + iso[5] + ":" + (iso[6] || "00");
  }
  return raw;
};

const dateTextOf = (order) => {
  const raw = String((order && (order.date || order.slot_date || order.pay_time || order.time)) || "");
  const matched = raw.match(/(\d{4})-(\d{1,2})-(\d{1,2})/);
  if (!matched) return "";
  return matched[1] + "年" + pad(Number(matched[2])) + "月" + pad(Number(matched[3])) + "日";
};

const amountOf = (order) => {
  const raw = order && order.fee;
  const num = Number(raw);
  if (raw !== undefined && raw !== null && raw !== "" && !isNaN(num) && num > 0) return String(num);
  return String(booking.feeOf(order));
};

const statusOf = (order) => {
  const refunded = String((order && order.pay_status) || "") === "refunded";
  if (booking.isUnpaid(order)) {
    return { text: "待支付", sub: "支付后医生将开始接诊", type: "unpaid", icon: "!" };
  }
  if (booking.isCanceled(order)) {
    return refunded
      ? { text: "已退款", sub: "本次问诊已取消，费用已退回", type: "refunded", icon: "✕" }
      : { text: "已取消", sub: "本次问诊已取消", type: "canceled", icon: "✕" };
  }
  const state = booking.acceptStateOf(order);
  if (state === "finished") {
    return { text: "已结束", sub: "医生结束了您的咨询", type: "finished", icon: "✓" };
  }
  if (state === "accepted") {
    return { text: "问诊中", sub: "医生正在为您解答，可继续沟通", type: "doing", icon: "✓" };
  }
  return { text: "待接诊", sub: "已提交问诊，等待医生接诊", type: "waiting", icon: "✓" };
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    order: null,
    view: null
  
    }
  },

  methods: {
onLoad(options) {
    const orderId = decodeURIComponent(options.order_id || "");
    const patient = decodeURIComponent(options.patient || "");
    const local = booking.findLocalOrder(orderId);
    if (local) this.applyOrder(local);
    // 每次进入都刷新院内问诊单状态，医生接诊后详情页可实时显示「问诊中」
    this.loadRemote(orderId, patient);
  },

  loadRemote(orderId, patient) {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const name = patient || (card ? card.name : "");
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(name),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        const remote = ((data && data.orders) || []).find((item) => item && String(item.order_id) === orderId);
        if (!remote) {
          wx.showToast({ title: "未找到问诊记录", icon: "none" });
          return;
        }
        this.syncConsultState(data && data.consult, orderId);
        const stored = booking.findLocalOrder(orderId);
        if (stored) {
          this.applyOrder(Object.assign({}, stored));
          return;
        }
        this.applyOrder(this.normalizeRemote(remote, name));
      },
      fail: () => wx.showToast({ title: "加载失败", icon: "none" })
    });
  },

  // 医生接诊后把后端问诊单状态写回本地订单，详情页状态随之变为问诊中
  syncConsultState(consult, orderId) {
    if (!consult || !orderId) return;
    if (consult.order_id && String(consult.order_id) !== String(orderId)) return;
    const code = consult.status_code === undefined || consult.status_code === null
      ? -1
      : Number(consult.status_code);
    const patchMap = {
      0: { consult_status: "pending", status: "待接诊" },
      1: { consult_status: "accepted", status: "问诊中" },
      2: { consult_status: "finished", status: "问诊已结束" },
      3: { consult_status: "canceled", status: "已取消" }
    };
    const patch = patchMap[code];
    if (patch) booking.updateLocalOrder(orderId, patch);
  },

  normalizeRemote(item, patient) {
    return {
      order_id: item.order_id,
      patient,
      dept: item.dept,
      doctor: item.doctor,
      fee: item.fee,
      status: item.status,
      pay_status: item.pay_status,
      visit_type: item.visit_type || "online",
      date: item.slot_date,
      period: item.period,
      consult_status: item.consult_status,
      pay_time: item.pay_time || item.time
    };
  },

  applyOrder(order) {
    this.setData({
      order,
      view: this.buildView(order)
    });
  },

  buildView(order) {
    const status = statusOf(order);
    const dateText = dateTextOf(order);
    const timeRange = order.time_range || periodText(order.period);
    const appointment = [dateText, timeRange].filter(Boolean).join(" ") || "--";
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.findProfile(user, order.patient) || null;
    const amount = amountOf(order);
    return {
      statusText: status.text,
      statusSub: status.sub,
      statusType: status.type,
      statusIcon: status.icon,
      hospital: order.hospital || HOSPITAL_NAME,
      dept: order.dept || "门诊",
      doctor: order.doctor || "接诊医生",
      avatarChar: String(order.doctor || "医").slice(0, 1),
      expertTag: order.doctor_title || order.doctor_level || "四级专家",
      visitTypeText: order.visit_label || "图文问诊",
      appointment,
      patient: order.patient || "就诊人",
      idCard: (card && card.idCard) || "--",
      orderId: String(order.order_id || "--"),
      createTime: timeTextOf(order),
      payTime: timeTextOf(order),
      payWay: order.pay_way || "微信",
      amount,
      canPay: booking.isUnpaid(order) && !booking.isCanceled(order),
      canChat: status.type === "doing",
      footText: status.type === "doing" ? "进入问诊"
        : (status.type === "waiting" ? "等待医生接诊" : "该问诊已结束")
    };
  },

  openChat() {
    const order = this.data.order;
    if (!order) return;
    if (!this.data.view.canChat) {
      const tip = this.data.view.statusType === "waiting"
        ? "医生接诊后才能进入问诊"
        : (this.data.view.statusType === "unpaid" ? "请先完成支付" : "该问诊已结束");
      wx.showToast({ title: tip, icon: "none" });
      return;
    }
    wx.reLaunch({
      url: "/pages/index/index?panel=msg&chat=1&doctor=" + encodeURIComponent(order.doctor || "")
    });
  },

  goPay() {
    const order = this.data.order;
    if (!order) return;
    wx.navigateTo({
      url: "/pages/reg/pay/pay?order_id=" + encodeURIComponent(order.order_id)
    });
  },

  openRecord() {
    wx.showToast({ title: "暂无病历信息", icon: "none" });
  }
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f5f7;
}

.page {
  min-height: calc(100vh - 44px);
  padding-bottom: 90px;
  box-sizing: border-box;
}

.status-head {
  padding: 17px 16px 28px;
  background: linear-gradient(135deg, #e9fbf6 0%, #d5f4ec 100%);
}

.status-unpaid {
  background: linear-gradient(135deg, #fff7e8 0%, #fdeacb 100%);
}

.status-canceled,
.status-refunded {
  background: linear-gradient(135deg, #f3f4f6 0%, #e8eaee 100%);
}

.status-row {
  display: flex;
  align-items: center;
}

.status-icon {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #2bb6a3;
  color: #ffffff;
  font-size: 13px;
  line-height: 22px;
  text-align: center;
  margin-right: 8px;
  flex-shrink: 0;
}

.status-unpaid .status-icon {
  background: #f59e0b;
}

.status-canceled .status-icon,
.status-refunded .status-icon {
  background: #b6bdc8;
}

.status-text {
  font-size: 23px;
  font-weight: 700;
  color: #1f2937;
}

.status-sub {
  display: block;
  font-size: 13.5px;
  color: #8b98a8;
  margin-top: 7px;
  margin-left: 30px;
}

.doctor-card {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 9px;
  margin: -18px 12px 10px;
  padding: 14px 12px;
}

.doc-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #eef1f5;
  color: #64748b;
  font-size: 17px;
  font-weight: 600;
  line-height: 48px;
  text-align: center;
  flex-shrink: 0;
  margin-right: 10px;
}

.doc-main {
  flex: 1;
  min-width: 0;
}

.doc-title-row {
  display: flex;
  align-items: center;
}

.doc-name {
  font-size: 18px;
  font-weight: 700;
  color: #1f2937;
  margin-right: 7px;
}

.doc-tag {
  font-size: 11px;
  color: #14b8a6;
  border: 1px solid #7ee0d0;
  border-radius: 4px;
  padding: 1px 5px;
  flex-shrink: 0;
}

.doc-sub {
  display: block;
  font-size: 12.5px;
  color: #94a3b8;
  margin-top: 6px;
}

.card-arrow {
  font-size: 17px;
  color: #c4ccd6;
  flex-shrink: 0;
  margin-left: 6px;
}

.info-card {
  background: #ffffff;
  border-radius: 9px;
  margin: 0 12px 10px;
  padding: 13px 12px 6px;
}

.info-title {
  display: block;
  font-size: 17px;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 6px;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 0;
}

.info-label {
  font-size: 14px;
  color: #94a3b8;
  flex-shrink: 0;
  margin-right: 12px;
}

.info-value {
  font-size: 14px;
  color: #1f2937;
  text-align: right;
  flex: 1;
  min-width: 0;
  word-break: break-all;
}

.info-row-link .info-label {
  flex: 1;
}

.foot {
  position: fixed;
  left: 50%;
  right: auto;
  bottom: 0;
  padding: 10px 12px 16px;
  background: #f4f5f7;
 transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.btn-main {
  height: 44px;
  line-height: 44px;
  text-align: center;
  font-size: 16px;
  color: #ffffff;
  border-radius: 22px;
  background: linear-gradient(135deg, #33c4b0 0%, #12a996 100%);
}

.btn-wait {
  color: #8a8f99;
  background: #eceef2;
}
</style>
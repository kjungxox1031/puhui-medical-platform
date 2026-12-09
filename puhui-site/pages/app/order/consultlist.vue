<template>
  <div class="mp-root">
<div class="page">
<div class="card" v-for="item in list" :key="item.key" :data-key="item.key" @click="openDetail">
<div class="card-head">
<div class="doc-avatar">{{item.avatarChar}}</div>
<div class="doc-main">
<span class="doc-name">{{item.name}}</span>
<span class="doc-sub">{{item.hospital}}  {{item.dept}}</span>
</div>
<span :class="`status status-${item.statusType}`">{{item.statusText}}</span>
</div>
<div class="info-box">
<div class="info-line">
<span class="info-label">就诊人：</span>
<span class="info-value">{{item.patient}}</span>
</div>
<div class="info-line">
<span class="info-label">金额合计：</span>
<span class="info-value">{{item.amount}}</span>
</div>
<div class="info-line">
<span class="info-label">下单时间：</span>
<span class="info-value">{{item.timeText}}</span>
</div>
</div>
</div>
<div class="empty" v-if="!list.length">
<span class="empty-text">暂无问诊记录</span>
<div class="btn-primary" @click="goConsult">去在线问诊</div>
</div>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'
import patients from '~/utils/patients.js'

const HOSPITAL_NAME = "普惠互联网医院";

const pad = (n) => (Number(n) < 10 ? "0" + Number(n) : String(Number(n)));

const timeTextOf = (order) => {
  const raw = String((order && (order.pay_time || order.time)) || "").trim();
  if (!raw) return "--";
  const iso = raw.match(/(\d{4})-(\d{1,2})-(\d{1,2})[ T](\d{1,2}):(\d{2})(?::(\d{2}))?/);
  if (iso) {
    return iso[1] + "-" + pad(iso[2]) + "-" + pad(iso[3]) + " " + pad(iso[4]) + ":" + iso[5] + ":" + (iso[6] || "00");
  }
  return raw;
};

const amountOf = (order) => {
  const raw = order && order.fee;
  const num = Number(raw);
  if (raw !== undefined && raw !== null && raw !== "" && !isNaN(num) && num > 0) return String(num);
  return String(booking.feeOf(order));
};

const statusOf = (order) => {
  const refunded = String((order && order.pay_status) || "") === "refunded";
  if (booking.isUnpaid(order)) return { text: "待支付", type: "unpaid" };
  if (booking.isCanceled(order)) {
    return refunded ? { text: "已退款", type: "refunded" } : { text: "已取消", type: "canceled" };
  }
  const state = booking.acceptStateOf(order);
  if (state === "finished") return { text: "已完成", type: "done" };
  if (state === "accepted") return { text: "问诊中", type: "doing" };
  return { text: "待接诊", type: "waiting" };
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    list: []
  
    }
  },

  methods: {
onLoad() {
    this.loadOrders();
  },

  onShow() {
    if (this._loaded) this.loadOrders();
  },

  loadOrders() {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const patient = card ? card.name : "";
    this._patient = patient;
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(patient),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        this.applyOrders((data && data.orders) || [], patient);
      },
      fail: () => this.applyOrders([], patient)
    });
  },

  applyOrders(remoteOrders, patient) {
    const remote = booking.normalizeOrders(remoteOrders || [], patient);
    const orders = booking.mergeOrders(remote, booking.getLocalOrders());
    const list = orders
      .filter((item) => booking.visitTypeOf(item) === "online")
      .sort((a, b) => (booking.orderTimestamp(b) || 0) - (booking.orderTimestamp(a) || 0))
      .map((item) => {
        const status = statusOf(item);
        return {
          key: String(item.order_id || ""),
          name: item.doctor || "接诊医生",
          avatarChar: String(item.doctor || "医").slice(0, 1),
          hospital: item.hospital || HOSPITAL_NAME,
          dept: item.dept || "门诊",
          patient: item.patient || patient || "就诊人",
          amount: amountOf(item),
          timeText: timeTextOf(item),
          statusText: status.text,
          statusType: status.type
        };
      });
    this._loaded = true;
    this.setData({ list });
  },

  openDetail(e) {
    const key = e.currentTarget.dataset.key || "";
    if (!key) return;
    const item = (this.data.list || []).find((row) => row.key === key) || {};
    wx.navigateTo({
      url: "/pages/order/consultdetail/consultdetail?order_id=" + encodeURIComponent(key)
        + "&patient=" + encodeURIComponent(item.patient || this._patient || "")
    });
  },

  goConsult() {
    wx.reLaunch({ url: "/pages/index/index?panel=reg" });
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
  padding: 10px 0 30px;
  box-sizing: border-box;
}

.card {
  background: #ffffff;
  border-radius: 9px;
  margin: 0 12px 10px;
  padding: 13px 12px 12px;
}

.card-head {
  display: flex;
  align-items: center;
}

.doc-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: #eef1f5;
  color: #64748b;
  font-size: 16px;
  font-weight: 600;
  line-height: 44px;
  text-align: center;
  flex-shrink: 0;
  margin-right: 9px;
}

.doc-main {
  flex: 1;
  min-width: 0;
}

.doc-name {
  display: block;
  font-size: 17px;
  font-weight: 700;
  color: #1f2937;
}

.doc-sub {
  display: block;
  font-size: 12.5px;
  color: #94a3b8;
  margin-top: 5px;
}

.status {
  font-size: 14px;
  flex-shrink: 0;
  margin-left: 8px;
}

.status-refunded {
  color: #ef4444;
}

.status-done,
.status-canceled {
  color: #94a3b8;
}

.status-doing {
  color: #0d9488;
}

.status-waiting,
.status-unpaid {
  color: #f59e0b;
}

.info-box {
  background: #f6f7f9;
  border-radius: 7px;
  padding: 11px 11px 4px;
  margin-top: 11px;
}

.info-line {
  display: flex;
  align-items: center;
  padding: 6px 0;
}

.info-label {
  font-size: 14px;
  color: #94a3b8;
  flex-shrink: 0;
}

.info-value {
  font-size: 14px;
  color: #1f2937;
  word-break: break-all;
}

.empty {
  padding: 60px 20px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-text {
  font-size: 14px;
  color: #94a3b8;
  margin-bottom: 16px;
}

.btn-primary {
  background: #0d9488;
  color: #ffffff;
  font-size: 15px;
  border-radius: 22px;
  padding: 10px 32px;
}
</style>

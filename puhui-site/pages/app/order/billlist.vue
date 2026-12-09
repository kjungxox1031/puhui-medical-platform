<template>
  <div class="mp-root">
<div class="page">
<div class="card" v-for="item in list" :key="item.key" @click="openBill">
<div class="card-head">
<div class="head-icon">¥</div>
<span class="head-title">{{item.title}}</span>
</div>
<div class="rows">
<div class="row">
<span class="row-label">患者</span>
<span class="row-value">{{item.patient}}</span>
</div>
<div class="row">
<span class="row-label">就诊医院</span>
<span class="row-value">{{item.hospital}}</span>
</div>
<div class="row">
<span class="row-label">科室</span>
<span class="row-value">{{item.dept}}</span>
</div>
<div class="row">
<span class="row-label">医生</span>
<span class="row-value">{{item.doctor}}</span>
</div>
<div class="row">
<span class="row-label">开单日期</span>
<span class="row-value">{{item.dateText}}</span>
</div>
</div>
</div>
<div class="empty" v-if="!list.length">
<span class="empty-text">暂无门诊缴费订单</span>
<div class="btn-primary" @click="goPay">去门诊缴费</div>
</div>
</div>
  </div>
</template>

<script>
import patients from '~/utils/patients.js'

const HOSPITAL_NAME = "普惠互联网医院";

const doctorOfDept = (orders, dept) => {
  const matched = (orders || []).find((item) => item && item.dept === dept && item.doctor);
  return matched ? matched.doctor : "";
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
    this.loadBills();
  },

  onShow() {
    if (this._loaded) this.loadBills();
  },

  loadBills() {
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
        this.apply((data && data.bills) || [], (data && data.orders) || []);
      },
      fail: () => this.apply([], [])
    });
  },

  apply(bills, orders) {
    const list = (bills || [])
      .filter((bill) => bill && bill.bill_id)
      .map((bill) => ({
        key: String(bill.bill_id),
        title: "门诊缴费",
        patient: bill.patient || this._patient || "",
        hospital: bill.hospital || HOSPITAL_NAME,
        dept: bill.dept || "门诊",
        doctor: bill.doctor || doctorOfDept(orders, bill.dept) || "门诊医生",
        dateText: bill.time || ""
      }))
      .sort((a, b) => String(b.dateText || "").localeCompare(String(a.dateText || "")));

    this._loaded = true;
    this.setData({ list });
  },

  openBill(e) {
    const key = e.currentTarget.dataset.key || "";
    if (!key) return;
    const item = (this.data.list || []).find((row) => row.key === key) || {};
    wx.navigateTo({
      url: "/pages/order/billdetail/billdetail?bill_id=" + encodeURIComponent(key)
        + "&patient=" + encodeURIComponent(item.patient || this._patient || "")
    });
  },

  goPay() {
    wx.reLaunch({ url: "/pages/index/index?panel=pay" });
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
  padding: 10px 12px 20px;
  box-sizing: border-box;
}

.card {
  background: #ffffff;
  border-radius: 8px;
  padding: 15px 14px 8px;
  margin-bottom: 10px;
}

.card-head {
  display: flex;
  align-items: center;
  margin-bottom: 6px;
}

.head-icon {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #4aa3f0;
  color: #ffffff;
  font-size: 14px;
  line-height: 26px;
  text-align: center;
  margin-right: 8px;
}

.head-title {
  font-size: 17px;
  font-weight: 700;
  color: #1f2937;
}

.rows {
  padding-top: 2px;
}

.row {
  display: flex;
  align-items: flex-start;
  padding: 6px 0;
}

.row-label {
  width: 80px;
  font-size: 13px;
  color: #9aa4b2;
  letter-spacing: 3px;
  flex-shrink: 0;
}

.row-value {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: #1f2937;
  word-break: break-all;
}

.empty {
  padding: 70px 12px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-text {
  font-size: 13px;
  color: #94a3b8;
  margin-bottom: 16px;
}

.btn-primary {
  background: #0d9488;
  color: #ffffff;
  font-size: 14px;
  padding: 9px 30px;
  border-radius: 20px;
}
</style>

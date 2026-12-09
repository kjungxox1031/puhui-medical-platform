<template>
  <div class="mp-root">
<div class="page" v-if="detail">
<div class="patient-card">
<div class="p-avatar">{{detail.avatarChar}}</div>
<div class="p-main">
<span class="p-name">{{detail.patient}}</span>
<span class="p-no">登记号：{{detail.regNo}}</span>
</div>
<div class="p-toggle" @click="toggleMore">
<span class="p-toggle-text">{{expanded ? '收起信息' : '展示完整信息'}}</span>
<span :class="`p-toggle-arrow ${expanded ? 'p-arrow-up' : ''}`">⌄</span>
</div>
</div>
<div class="p-more" v-if="expanded">
<div class="more-row" v-for="item in detail.moreRows" :key="item.label">
<span class="more-label">{{item.label}}</span>
<span class="more-value">{{item.value}}</span>
</div>
</div>
<div class="rx-card">
<span class="rx-no">{{detail.rxNo}}</span>
<div class="rx-box">
<div class="rx-head">
<span class="rx-tag">{{detail.rxTag}}</span>
<span class="rx-title">{{detail.rxTitle}}</span>
</div>
<span class="rx-item">{{detail.itemName}}</span>
<div class="rx-foot">
<span class="rx-price">¥ {{detail.amount}}</span>
<span class="rx-qty">数量：{{detail.qty}}</span>
</div>
</div>
<div class="sum-row">
<span class="sum-label">金额总计</span>
<span class="sum-value">¥ {{detail.amount}}</span>
</div>
<div class="kv-row" v-for="item in detail.orderRows" :key="item.label">
<span class="kv-label">{{item.label}}</span>
<span class="kv-value">{{item.value}}</span>
</div>
</div>
</div>
  </div>
</template>

<script>
import patients from '~/utils/patients.js'

const HOSPITAL_NAME = "普惠互联网医院";

const pad = (n) => (n < 10 ? "0" + n : String(n));

const digitsOf = (text) => String(text || "").replace(/[^0-9]/g, "");

const rxTypeOf = (bill) => {
  const title = String((bill && bill.title) || "");
  if (title.indexOf("挂号") >= 0) return { tag: "挂", name: "挂号费" };
  if (title.indexOf("问诊") >= 0) return { tag: "问", name: "在线问诊" };
  if (title.indexOf("检查") >= 0) return { tag: "检", name: "检查费" };
  if (title.indexOf("检验") >= 0) return { tag: "验", name: "检验费" };
  return { tag: "西", name: "西药处方" };
};

const rxNoOf = (bill) => {
  const digits = digitsOf(bill && bill.bill_id);
  if (digits.length >= 3) return digits.slice(-3);
  return String((bill && bill.bill_id) || "--");
};

const paySerialOf = (bill) => {
  const idDigits = digitsOf(bill && bill.bill_id).padStart(6, "0").slice(-6);
  const timeDigits = digitsOf((bill && (bill.pay_time || bill.time)) || "").padEnd(14, "0").slice(0, 14);
  return "01" + idDigits + timeDigits + idDigits.slice(0, 4);
};

const statusTextOf = (bill) => {
  const status = String((bill && bill.status) || "");
  if (status === "已缴费" || status === "paid" || status === "已支付") return "已支付-已确认";
  if (status === "待缴费" || status === "unpaid") return "待支付";
  if (status.indexOf("退") >= 0) return "已退款";
  return status || "已支付-已确认";
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    detail: null,
    expanded: false
  
    }
  },

  methods: {
onLoad(options) {
    this._billId = decodeURIComponent(options.bill_id || "");
    this._patient = decodeURIComponent(options.patient || "");
    this.loadBill();
  },

  loadBill() {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const patient = this._patient || (card ? card.name : "");
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(patient),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        const bills = (data && data.bills) || [];
        const orders = (data && data.orders) || [];
        const bill = bills.find((item) => item && String(item.bill_id) === this._billId) || null;
        if (!bill) {
          wx.showToast({ title: "未找到缴费记录", icon: "none" });
          return;
        }
        this.applyBill(bill, orders, patient);
      },
      fail: () => wx.showToast({ title: "加载失败", icon: "none" })
    });
  },

  applyBill(bill, orders, patient) {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const rx = rxTypeOf(bill);
    const doctor = (orders || []).find((item) => item && item.dept === bill.dept && item.doctor);
    const gender = card ? patients.genderFromIdCard(card.idCard) : 0;
    const age = card ? patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard)) : 0;
    const genderText = gender === 1 ? "男" : (gender === 2 ? "女" : "");
    const amount = Number(bill.amount || 0);
    const detail = {
      patient: bill.patient || patient || "就诊人",
      avatarChar: (bill.patient || patient || "患").slice(0, 1),
      regNo: (card && card.cardNo) || "--",
      hospital: bill.hospital || HOSPITAL_NAME,
      rxNo: rxNoOf(bill),
      rxTag: rx.tag,
      rxTitle: rx.name,
      itemName: bill.title || rx.name,
      amount: amount.toFixed(2),
      qty: "1.0",
      moreRows: [
        { label: "就诊医院", value: bill.hospital || HOSPITAL_NAME },
        { label: "就诊科室", value: bill.dept || "门诊" },
        { label: "开单医生", value: (doctor && doctor.doctor) || "门诊医生" },
        { label: "性别年龄", value: [genderText, age ? age + "岁" : ""].filter(Boolean).join(" ") || "--" },
        { label: "手机号码", value: (card && card.phone) || "--" },
        { label: "证件号码", value: (card && card.idCard) || "--" }
      ],
      orderRows: [
        { label: "订单编号", value: String(bill.bill_id || "--") },
        { label: "支付时间", value: String(bill.pay_time || bill.time || "--") },
        { label: "支付流水号", value: paySerialOf(bill) },
        { label: "订单状态", value: statusTextOf(bill) }
      ]
    };
    this.setData({ detail });
  },

  toggleMore() {
    this.setData({ expanded: !this.data.expanded });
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
  padding: 10px 12px 30px;
  box-sizing: border-box;
}

.patient-card {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 9px;
  padding: 13px 13px;
  margin-bottom: 10px;
}

.p-avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: #d9f2ee;
  color: #0f766e;
  font-size: 17px;
  font-weight: 700;
  line-height: 46px;
  text-align: center;
  flex-shrink: 0;
  margin-right: 10px;
}

.p-main {
  flex: 1;
  min-width: 0;
}

.p-name {
  display: block;
  font-size: 17px;
  font-weight: 700;
  color: #1f2937;
}

.p-no {
  display: block;
  font-size: 13px;
  color: #94a3b8;
  margin-top: 4px;
}

.p-toggle {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.p-toggle-text {
  font-size: 12.5px;
  color: #94a3b8;
}

.p-toggle-arrow {
  font-size: 12px;
  color: #94a3b8;
  margin-left: 4px;
  line-height: 1;
}

.p-arrow-up {
  transform: rotate(180deg);
}

.p-more {
  background: #ffffff;
  border-radius: 9px;
  padding: 5px 13px;
  margin: -5px 0 10px;
}

.more-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 7px 0;
}

.more-label {
  font-size: 13px;
  color: #94a3b8;
  flex-shrink: 0;
  margin-right: 12px;
}

.more-value {
  font-size: 13px;
  color: #1f2937;
  text-align: right;
  flex: 1;
  min-width: 0;
  word-break: break-all;
}

.rx-card {
  background: #ffffff;
  border-radius: 9px;
  padding: 14px 13px 8px;
}

.rx-no {
  display: block;
  font-size: 19px;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 10px;
}

.rx-box {
  background: #f7f8fa;
  border-radius: 7px;
  padding: 12px 11px;
}

.rx-head {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.rx-tag {
  width: 22px;
  height: 22px;
  border-radius: 4px;
  background: #2fa895;
  color: #ffffff;
  font-size: 12px;
  line-height: 22px;
  text-align: center;
  margin-right: 7px;
  flex-shrink: 0;
}

.rx-title {
  font-size: 16px;
  font-weight: 700;
  color: #1f2937;
}

.rx-item {
  display: block;
  font-size: 14px;
  color: #1f2937;
  line-height: 21px;
}

.rx-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 5px;
}

.rx-price {
  font-size: 13px;
  color: #6b7280;
}

.rx-qty {
  font-size: 13px;
  color: #6b7280;
}

.sum-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 0 9px;
}

.sum-label {
  font-size: 15px;
  color: #374151;
}

.sum-value {
  font-size: 18px;
  font-weight: 700;
  color: #f43f5e;
}

.kv-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 6px 0;
}

.kv-label {
  font-size: 14px;
  color: #6b7280;
  flex-shrink: 0;
  margin-right: 12px;
}

.kv-value {
  font-size: 14px;
  color: #1f2937;
  text-align: right;
  flex: 1;
  min-width: 0;
  word-break: break-all;
}
</style>

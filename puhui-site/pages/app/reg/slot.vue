<template>
  <div class="mp-root">
<div class="container">
<div class="head-card">
<div class="head-row">
<span class="head-title">{{mode === 'online' ? '在线问诊 · 选择医生' : '第 2 步 · 选择医生与号源'}}</span>
<div class="tag-btn" @click="backToDepts">← 重选科室</div>
</div>
<div class="head-sub">科室：{{dept}}　就诊人：{{patient}}</div>
<div class="step-bar" v-if="mode !== 'online'">
<div class="step-item done">1 选科室</div>
<div class="step-item active">2 选号源</div>
<div class="step-item">3 确认挂号</div>
</div>
</div>
<div class="warn-card" v-if="duplicateOrder">
<div class="warn-title">⚠️ 该科室今日已挂号，不可重复挂号</div>
<div class="warn-text">订单号：{{duplicateOrder.order_id}} · {{duplicateOrder.doctor}} · {{duplicateOrder.status}}</div>
<button class="btn-ghost" @click="viewMyOrders">查看我的预约</button>
</div>
<div class="section">
<div class="sec-title">
<span class="sec-title-text">{{mode === 'online' ? '可问诊医生' : '今日可约号源'}}</span>
<span class="sec-sub">{{slots.length}} 位医生</span>
</div>
<div class="report-card" v-for="(item, index) in slots" :key="item.slot_id">
<div class="rpt-header">
<span class="rpt-title">{{item.doctor}}</span>
<span class="fee">¥{{item.fee}}</span>
</div>
<div class="rpt-meta">{{item.title}}</div>
<div class="slot-type-row" v-if="mode !== 'online'">
<span class="slot-type-tag">线下号源 · 到院就诊</span>
</div>
<div class="slot-row" v-if="mode !== 'online'">
<div :class="`slot-btn ${duplicateOrder || item.am_left <= 0 ? 'slot-disabled' : (pickedSlot && pickedSlot.slot_id === item.slot_id && pickedSlot.period === 'am' ? 'slot-active' : '')}`" :data-index="index" data-period="am" @click="chooseSlot">
{{item.am_label}}（余{{item.am_left}}）
</div>
<div :class="`slot-btn ${duplicateOrder || item.pm_left <= 0 ? 'slot-disabled' : (pickedSlot && pickedSlot.slot_id === item.slot_id && pickedSlot.period === 'pm' ? 'slot-active' : '')}`" :data-index="index" data-period="pm" @click="chooseSlot">
{{item.pm_label}}（余{{item.pm_left}}）
</div>
</div>
<div class="online-row">
<div class="online-info">
<span class="online-title">在线问诊 · 图文会话</span>
<span class="online-desc">¥{{item.online_fee}} · 问诊效期 48 小时，无需到院</span>
</div>
<div :class="`online-btn ${onlineDuplicate ? 'online-disabled' : ''}`" :data-index="index" @click="chooseOnline">{{onlineDuplicate ? '已发起问诊' : (mode === 'online' ? '立即问诊' : '选择在线问诊')}}</div>
</div>
</div>
<div class="empty-tip" v-if="!slots.length">{{loading ? '加载中...' : (mode === 'online' ? '暂无可问诊医生' : '暂无可约号源')}}</div>
</div>
<button v-if="mode !== 'online'" :class="`btn-primary btn-full ${(!pickedSlot || duplicateOrder) ? 'btn-disabled' : ''}`" @click="nextStep">
{{duplicateOrder ? '该科室已挂号，无法重复预约' : (pickedSlot ? ('下一步：确认 ' + pickedSlot.doctor + ' ' + pickedSlot.label) : '请选择上午或下午号源')}}
</button>
<div class="hint-line">{{mode === 'online' ? '选择医生后确认信息并支付，支付成功即可进入图文问诊会话' : '选择号源后需在下一页核对就诊信息并勾选须知，本页不提交挂号'}}</div>
</div>
  </div>
</template>

<script>
const HOSCODE = "1000_0";
import booking from '~/utils/booking.js'

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = (d) => `${d.getMonth() + 1}月${d.getDate()}日 ${pad(d.getHours())}:${pad(d.getMinutes())}`;

const formatDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

const DEPT_DOCTORS = {
  "心内科": [
    { doctor: "李主任", title: "主任医师 · 专家号", fee: 25 },
    { doctor: "陈医师", title: "主治医师 · 普通号", fee: 15 }
  ],
  "消化内科": [
    { doctor: "王医师", title: "主治医师 · 普通号", fee: 15 },
    { doctor: "刘医师", title: "副主任医师 · 专家号", fee: 25 }
  ],
  "骨科": [
    { doctor: "张主任", title: "主任医师 · 专家号", fee: 25 },
    { doctor: "周医师", title: "主治医师 · 普通号", fee: 15 }
  ],
  "皮肤专科": [
    { doctor: "赵医师", title: "特色门诊 · 普通号", fee: 20 }
  ]
};

const buildMockSlots = (dept) => {
  const doctors = DEPT_DOCTORS[dept] || [{ doctor: "值班医师", title: "普通号", fee: 15 }];
  return doctors.map((item, index) => {
    return {
      slot_id: `MOCK-${dept}-${index + 1}`,
      doctor: item.doctor,
      title: item.title,
      fee: item.fee,
      online_fee: booking.ONLINE_FEE,
      am_label: "上午 08:30-11:30",
      am_left: index === 0 ? 6 : 12,
      pm_label: "下午 14:00-17:00",
      pm_left: index === 1 ? 0 : 8
    };
  });
};

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    dept: "",
    depcode: "",
    mode: "booking",
    patient: "",
    user: null,
    account: "",
    slots: [],
    orders: [],
    duplicateOrder: null,
    onlineDuplicate: null,
    pickedSlot: null,
    onlineCreating: false,
    loading: true,
    usingDemo: false
  
    }
  },

  methods: {
onLoad(options) {
    const dept = decodeURIComponent(options.dept || "");
    const depcode = decodeURIComponent(options.depcode || "");
    const mode = options.mode === "online" ? "online" : "booking";
    const autoDoctor = decodeURIComponent(options.doctor || "");
    if (autoDoctor) this._autoDoctor = autoDoctor;
    const patient = decodeURIComponent(options.patient || "") || wx.getStorageSync("med_patient") || "";
    const user = wx.getStorageSync("med_user") || null;
    const account = user ? (user.masked_phone || user.phone || user.nickname || "已实名") : "未登录";
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "预约挂号需要先完成实名登录，请返回首页登录后再选择号源。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
    }
    this.setData({ dept, depcode, mode, patient, user, account });
    this.loadOrders();
    this.loadSlots();
  },

  onShow() {
    if (this._ready) {
      this.loadOrders();
    }
    this._ready = true;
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
    const onlineDuplicate = booking.findDuplicate(orders, { patient, dept: this.data.dept, visitType: "online" });
    this.setData({ orders, duplicateOrder, onlineDuplicate });
  },

  autoPickDoctor() {
    const name = this._autoDoctor;
    if (!name) return;
    this._autoDoctor = "";
    const index = (this.data.slots || []).findIndex((item) => item.doctor === name);
    if (index < 0) return;
    if (this.data.mode === "online") {
      this.chooseOnline({ currentTarget: { dataset: { index } } });
      return;
    }
    const item = this.data.slots[index];
    const period = Number(item.am_left) > 0 ? "am" : (Number(item.pm_left) > 0 ? "pm" : "");
    if (!period) return;
    this.setData({
      pickedSlot: {
        slot_id: item.slot_id,
        doctor: item.doctor,
        title: item.title,
        fee: item.fee,
        period,
        label: period === "am" ? `今天 ${item.am_label}` : `今天 ${item.pm_label}`
      }
    });
  },

  loadDeptDoctors() {
    wx.request({
      url: `${BASE_URL}/api/hosp/department/doctors/${HOSCODE}/${this.data.depcode}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          const slots = list.map((item, index) => ({
            slot_id: `${this.data.depcode}-${index + 1}`,
            doctor: item.docname || "值班医师",
            title: `${item.title || "医师"} · ${item.skill || "在线图文问诊"}`,
            fee: Number(item.amount || 0) || booking.ONLINE_FEE,
            online_fee: booking.ONLINE_FEE,
            am_label: "上午 08:30-11:30",
            am_left: 0,
            pm_label: "下午 14:00-17:00",
            pm_left: Number(item.availableNumber || 0)
          }));
          this.setData({ slots, loading: false, usingDemo: false }, () => this.autoPickDoctor());
          return;
        }
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      },
      fail: () => {
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      }
    });
  },

  loadSlots() {
    this.setData({ slots: [], loading: true, usingDemo: false });
    if (this.data.mode === "online" && this.data.depcode) {
      this.loadDeptDoctors();
      return;
    }
    wx.request({
      url: `${BASE_URL}/api/slots?dept=${encodeURIComponent(this.data.dept)}&depcode=${encodeURIComponent(this.data.depcode)}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          const slots = list.map((item) => Object.assign({}, item, { online_fee: booking.ONLINE_FEE }));
          this.setData({ slots, loading: false, usingDemo: false }, () => this.autoPickDoctor());
          return;
        }
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      },
      fail: () => {
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      }
    });
  },

  chooseSlot(e) {
    if (this.data.duplicateOrder) {
      wx.showToast({ title: "该科室今日已挂号，不可重复预约", icon: "none" });
      return;
    }
    const index = Number(e.currentTarget.dataset.index);
    const period = e.currentTarget.dataset.period;
    const item = this.data.slots[index];
    if (!item) return;
    const left = period === "am" ? Number(item.am_left) : Number(item.pm_left);
    if (left <= 0) {
      wx.showToast({ title: "该时段号源已约满", icon: "none" });
      return;
    }
    const label = period === "am" ? `今天 ${item.am_label}` : `今天 ${item.pm_label}`;
    this.setData({
      pickedSlot: {
        slot_id: item.slot_id,
        doctor: item.doctor,
        title: item.title,
        fee: item.fee,
        period,
        label
      }
    });
  },

  chooseOnline(e) {
    const index = Number(e.currentTarget.dataset.index);
    const item = this.data.slots[index];
    if (!item) return;
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "在线问诊需要先完成实名登录，请返回首页登录后再选择。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (this.data.onlineDuplicate) {
      wx.showToast({ title: "该科室今日已发起在线问诊，不可重复挂号", icon: "none" });
      return;
    }
    wx.showModal({
      title: "选择在线问诊",
      content: `与 ${item.doctor} 进行图文问诊，费用 ¥${booking.ONLINE_FEE}，支付成功后可直接进入会话。`,
      confirmText: "去支付",
      success: (res) => {
        if (res.confirm) {
          this.createOnlineOrder(item);
        }
      }
    });
  },

  createOnlineOrder(item) {
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "在线问诊需要先完成实名登录，请返回首页登录后再选择。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (this.data.onlineCreating) return;
    this.setData({ onlineCreating: true });
    wx.showLoading({ title: "提交问诊", mask: true });
    wx.request({
      url: `${BASE_URL}/api/register`,
      method: "POST",
      header: { "Content-Type": "application/json", token: user.token },
      data: {
        patient: this.data.patient,
        dept: this.data.dept,
        doctor: item.doctor,
        slot_id: item.slot_id,
        period: "online",
        fee: booking.ONLINE_FEE,
        visit_type: "online"
      },
      success: (r) => {
        wx.hideLoading();
        const res = (r && r.data) || {};
        if (res.code === 200) {
          this.resolveOnlineBill(item);
          return;
        }
        this.setData({ onlineCreating: false });
        if (res.code === 401) {
          wx.showModal({
            title: "登录已失效",
            content: "请返回首页重新登录后再发起在线问诊。",
            showCancel: false,
            success: () => wx.navigateBack()
          });
          return;
        }
        wx.showModal({
          title: "问诊下单失败",
          content: (res.message || res.msg) || "请稍后重试",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        this.setData({ onlineCreating: false });
        wx.showModal({
          title: "问诊请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端 /api/register 可用。`,
          showCancel: false
        });
      }
    });
  },

  resolveOnlineBill(item) {
    const user = this.data.user;
    const knownOrderIds = booking.getLocalOrders().map((order) => order.order_id);
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header: { token: user.token },
      success: (r) => {
        const d = r.data && r.data.code === 200 ? r.data.data : null;
        this.finishOnlineOrder(item, booking.pickCreated(d, {
          dept: this.data.dept,
          doctor: item.doctor,
          knownOrderIds
        }));
      },
      fail: () => this.finishOnlineOrder(item, null)
    });
  },

  finishOnlineOrder(item, created) {
    const remote = created || {};
    const now = new Date();
    const order = {
      order_id: remote.order_id || booking.generateOrderId(),
      bill_id: remote.bill_id || "",
      patient: this.data.patient,
      dept: this.data.dept,
      doctor: item.doctor,
      title: "在线图文问诊",
      fee: Number(remote.amount) > 0 ? Number(remote.amount) : booking.ONLINE_FEE,
      slot_id: item.slot_id,
      period: "online",
      label: "在线图文问诊 · 48 小时内回复",
      date: formatDate(now),
      weekday: WEEK_NAMES[now.getDay()],
      time_range: "在线问诊 48 小时内回复",
      hospital: HOSPITAL_NAME,
      status: "待支付",
      pay_status: "unpaid",
      consult_status: "pending",
      visit_type: "online",
      account: this.data.account,
      time: formatNow(now),
      created_at: now.getTime()
    };
    booking.saveLocalOrder(order);
    this.setData({ onlineCreating: false });
    wx.redirectTo({
      url: `/pages/reg/pay/pay?order_id=${encodeURIComponent(order.order_id)}`
    });
  },

  nextStep() {
    if (this.data.duplicateOrder) {
      wx.showToast({ title: "该科室今日已挂号，不可重复预约", icon: "none" });
      return;
    }
    const picked = this.data.pickedSlot;
    if (!picked) {
      wx.showToast({ title: "请先选择上午或下午号源", icon: "none" });
      return;
    }
    wx.navigateTo({
      url: `/pages/reg/confirm/confirm?dept=${encodeURIComponent(this.data.dept)}&patient=${encodeURIComponent(this.data.patient)}&doctor=${encodeURIComponent(picked.doctor)}&title=${encodeURIComponent(picked.title)}&fee=${encodeURIComponent(picked.fee)}&slot_id=${encodeURIComponent(picked.slot_id)}&period=${encodeURIComponent(picked.period)}&label=${encodeURIComponent(picked.label)}`
    });
  },

  backToDepts() {
    wx.navigateBack();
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

.head-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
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

.tag-btn {
  font-size: 11px;
  color: #0f766e;
  background: #f0fdfa;
  border: 0.5px solid #99f6e4;
  padding: 3px 8px;
  border-radius: 12px;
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

.sec-sub {
  font-size: 11px;
  color: #94a3b8;
}

.report-card {
  border: 0.5px solid #e2e8f0;
  border-radius: 7px;
  padding: 9px;
  margin-bottom: 8px;
  background: #fff;
}

.rpt-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.rpt-title {
  font-size: 13.5px;
  font-weight: 700;
  color: #1e293b;
}

.fee {
  font-size: 13px;
  font-weight: 700;
  color: #dc2626;
}

.rpt-meta {
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}

.slot-row {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.slot-btn {
  flex: 1;
  text-align: center;
  padding: 7px 5px;
  border-radius: 6px;
  border: 0.5px solid #cbd5e1;
  font-size: 11.5px;
  background: #f8fafc;
  color: #1e293b;
}

.slot-active {
  background: #f0fdfa;
  border-color: #0d9488;
  color: #0f766e;
  font-weight: 600;
}

.slot-type-row {
  margin-top: 7px;
}

.slot-type-tag {
  font-size: 10.5px;
  color: #1d4ed8;
  background: #eff6ff;
  padding: 2px 7px;
  border-radius: 10px;
}

.online-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 9px;
  padding-top: 8px;
  border-top: 0.5px dashed #e2e8f0;
}

.online-info {
  display: flex;
  flex-direction: column;
}

.online-title {
  font-size: 12px;
  font-weight: 700;
  color: #0f766e;
}

.online-desc {
  font-size: 10.5px;
  color: #94a3b8;
  margin-top: 2px;
}

.online-btn {
  font-size: 11.5px;
  color: #fff;
  background: #0d9488;
  padding: 5px 10px;
  border-radius: 12px;
}

.online-disabled {
  background: #f1f5f9;
  color: #94a3b8;
}

.demo-tip {
  font-size: 10.5px;
  color: #b45309;
  background: #fef3c7;
  border-radius: 5px;
  padding: 5px 8px;
  margin-bottom: 7px;
}

.slot-disabled {
  background: #f1f5f9;
  color: #94a3b8;
  border-color: #e2e8f0;
}

.empty-tip {
  text-align: center;
  color: #94a3b8;
  font-size: 12.5px;
  padding: 15px 0;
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

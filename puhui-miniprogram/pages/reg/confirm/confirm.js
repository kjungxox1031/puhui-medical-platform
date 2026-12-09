const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = () => {
  const now = new Date();
  return `${now.getMonth() + 1}月${now.getDate()}日 ${pad(now.getHours())}:${pad(now.getMinutes())}`;
};

const formatDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

Page({
  data: {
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
  },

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
});
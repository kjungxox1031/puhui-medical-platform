const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");
const patients = require("../../../utils/patients.js");

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const monthDayOf = (dateText) => {
  const matched = String(dateText || "").match(/(\d{4})-(\d{1,2})-(\d{1,2})/);
  if (matched) return Number(matched[2]) + "月" + Number(matched[3]) + "日";
  return String(dateText || "");
};

const periodText = (period) => {
  const value = String(period || "");
  if (value === "am" || value.indexOf("上午") >= 0) return "上午";
  if (value === "pm" || value.indexOf("下午") >= 0) return "下午";
  return "";
};

const weekdayOf = (dateText) => {
  const d = new Date(String(dateText || "").replace(/-/g, "/"));
  if (isNaN(d.getTime())) return "";
  return WEEK_NAMES[d.getDay()];
};

Page({
  data: {
    tabs: [
      { key: "all", name: "全部" },
      { key: "unpaid", name: "待支付" },
      { key: "waiting", name: "待就诊" }
    ],
    activeTab: "all",
    list: []
  },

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
    const cards = orders
      .filter((item) => booking.visitTypeOf(item) === "offline")
      .sort((a, b) => (booking.orderTimestamp(b) || 0) - (booking.orderTimestamp(a) || 0))
      .map((item) => this.toCard(item));
    this._cards = cards;
    this._loaded = true;
    this.filterCards();
  },

  toCard(order) {
    const canceled = booking.isCanceled(order);
    const unpaid = booking.isUnpaid(order);
    let statusText = "挂号成功";
    let statusType = "success";
    if (canceled) {
      statusText = "已取消";
      statusType = "canceled";
    } else if (unpaid) {
      statusText = "待支付";
      statusType = "unpaid";
    }
    const dateText = order.date || order.slot_date || "";
    const timeRange = order.time_range
      || String(order.label || "").replace(/^今天\s*/, "")
      || periodText(order.period);
    const timeText = [monthDayOf(dateText), order.weekday || weekdayOf(dateText), timeRange]
      .filter(Boolean)
      .join(" ");
    return {
      order_id: order.order_id,
      hospital: order.hospital || HOSPITAL_NAME,
      dept: order.dept || "门诊",
      doctor: order.doctor || "值班医师",
      timeText,
      patient: order.patient || "",
      statusText,
      statusType,
      unpaid: unpaid && !canceled,
      waiting: !canceled && !unpaid
    };
  },

  filterCards() {
    const key = this.data.activeTab;
    const all = this._cards || [];
    let list = all;
    if (key === "unpaid") list = all.filter((item) => item.unpaid);
    if (key === "waiting") list = all.filter((item) => item.waiting);
    this.setData({ list });
  },

  switchTab(e) {
    const key = e.currentTarget.dataset.key;
    if (!key || key === this.data.activeTab) return;
    this.setData({ activeTab: key }, () => this.filterCards());
  },

  openDetail(e) {
    const id = e.currentTarget.dataset.id;
    if (!id) return;
    const card = (this._cards || []).find((item) => item.order_id === id) || {};
    wx.navigateTo({
      url: "/pages/order/regdetail/regdetail?order_id=" + encodeURIComponent(id)
        + "&patient=" + encodeURIComponent(card.patient || this._patient || "")
    });
  },

  reorder(e) {
    const patient = e.currentTarget.dataset.patient || "";
    wx.navigateTo({
      url: "/pages/reg/notice/notice?from=booking&patient=" + encodeURIComponent(patient)
    });
  },

  goBooking() {
    wx.navigateTo({ url: "/pages/reg/notice/notice?from=booking" });
  }
});
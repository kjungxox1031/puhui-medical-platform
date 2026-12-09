const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");
const patients = require("../../../utils/patients.js");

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

Page({
  data: {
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
});
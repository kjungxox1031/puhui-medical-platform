const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");
const patients = require("../../../utils/patients.js");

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

Page({
  data: {
    order: null,
    view: null
  },

  onLoad(options) {
    const orderId = decodeURIComponent(options.order_id || "");
    const patient = decodeURIComponent(options.patient || "");
    const local = booking.findLocalOrder(orderId);
    if (local) {
      this.applyOrder(local);
      return;
    }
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
        this.applyOrder(this.normalizeRemote(remote, name));
      },
      fail: () => wx.showToast({ title: "加载失败", icon: "none" })
    });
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
      canChat: !booking.isCanceled(order) && !booking.isUnpaid(order)
    };
  },

  openChat() {
    const order = this.data.order;
    if (!order) return;
    if (!this.data.view.canChat) {
      wx.showToast({ title: this.data.view.statusType === "unpaid" ? "请先完成支付" : "该问诊已取消", icon: "none" });
      return;
    }
    wx.reLaunch({
      url: "/pages/index/index?panel=msg&chat=1&doctor=" + encodeURIComponent(order.doctor || "")
    });
  },

  openRecord() {
    wx.showToast({ title: "暂无病历信息", icon: "none" });
  }
});
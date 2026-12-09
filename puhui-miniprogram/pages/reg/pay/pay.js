const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = () => {
  const d = new Date();
  return `${d.getMonth() + 1}月${d.getDate()}日 ${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

Page({
  data: {
    order: null,
    fee: 0,
    isOnline: false,
    user: null,
    account: "",
    method: "wechat",
    paying: false
  },

  onLoad(options) {
    const user = wx.getStorageSync("med_user") || null;
    const orderId = decodeURIComponent(options.order_id || "");
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showModal({
        title: "订单不存在",
        content: "未找到待支付的挂号订单，请返回重新预约。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (!booking.isUnpaid(order)) {
      this.goNext(order);
      return;
    }
    this.setData({
      order,
      fee: booking.feeOf(order),
      isOnline: booking.visitTypeOf(order) === "online",
      user,
      account: order.account || (user ? (user.masked_phone || user.phone || user.nickname || "") : "")
    });
  },

  chooseMethod(e) {
    const method = e.currentTarget.dataset.method;
    if (!method || this.data.paying) return;
    this.setData({ method });
  },

  pay() {
    if (this.data.paying || !this.data.order) return;
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "支付前需要先完成登录，请返回首页登录后再支付。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    const order = this.data.order;
    if (!order.bill_id) {
      wx.showModal({
        title: "无法支付",
        content: "该订单未在院内系统生成缴费单号，请返回重新预约后再支付。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    this.setData({ paying: true });
    wx.showLoading({ title: "支付中", mask: true });
    wx.request({
      url: `${BASE_URL}/api/pay`,
      method: "POST",
      timeout: 5000,
      header: { "Content-Type": "application/json", token: user.token },
      data: {
        bill_id: order.bill_id || order.order_id,
        order_id: order.order_id,
        fee: this.data.fee
      },
      success: (r) => {
        wx.hideLoading();
        const res = (r && r.data) || {};
        if (res.code === 401) {
          this.setData({ paying: false });
          wx.showModal({
            title: "登录已失效",
            content: "请返回首页重新登录后再支付。",
            showCancel: false,
            success: () => wx.navigateBack()
          });
          return;
        }
        if (res.code === 200) {
          this.finishPay();
          return;
        }
        this.setData({ paying: false });
        wx.showModal({
          title: "支付失败",
          content: (res.message || res.msg) || "支付接口未返回 code=200，请检查后端 /api/pay 返回结构。",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        this.setData({ paying: false });
        wx.showModal({
          title: "支付请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端服务可用。`,
          showCancel: false
        });
      }
    });
  },

  finishPay() {
    const order = this.data.order;
    const online = booking.visitTypeOf(order) === "online";
    const paid = booking.updateLocalOrder(order.order_id, online
      ? { pay_status: "paid", status: "待接诊", consult_status: "pending", pay_time: formatNow() }
      : { pay_status: "paid", status: "已预约", pay_time: formatNow() }) || order;
    this.setData({ paying: false });
    wx.showToast({ title: "支付成功", icon: "success" });
    setTimeout(() => this.goNext(paid), 700);
  },

  goNext(order) {
    if (!order) return;
    if (booking.visitTypeOf(order) === "online") {
      wx.reLaunch({
        url: `/pages/index/index?panel=msg&chat=1&doctor=${encodeURIComponent(order.doctor || "")}&dept=${encodeURIComponent(order.dept || "")}`
      });
      return;
    }
    wx.redirectTo({
      url: `/pages/reg/success/success?order_id=${encodeURIComponent(order.order_id)}`
    });
  },

  cancelPay() {
    if (this.data.paying) return;
    wx.showModal({
      title: "暂不支付",
      content: "订单已保留在「门诊缴费」中，可稍后继续支付。",
      confirmText: "去门诊缴费",
      cancelText: "继续支付",
      success: (res) => {
        if (res.confirm) {
          wx.reLaunch({ url: "/pages/index/index?panel=pay" });
        }
      }
    });
  },

  cancelOrder() {
    if (this.data.paying) return;
    const order = this.data.order;
    wx.showModal({
      title: "取消订单",
      content: `确认取消订单 ${order.order_id} 吗？取消后号源释放，需重新预约。`,
      confirmText: "确认取消",
      confirmColor: "#e11d48",
      success: (res) => {
        if (!res.confirm) return;
        booking.cancelLocalOrder(order.order_id, { reason: "用户在支付页取消订单" });
        wx.showToast({ title: "已取消订单", icon: "success" });
        setTimeout(() => {
          wx.reLaunch({ url: "/pages/index/index?panel=pay" });
        }, 600);
      }
    });
  }
});
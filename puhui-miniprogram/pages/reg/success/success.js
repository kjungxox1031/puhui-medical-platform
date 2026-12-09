const booking = require("../../../utils/booking.js");

Page({
  data: {
    order: null
  },

  onLoad(options) {
    const orderId = decodeURIComponent(options.order_id || "");
    const orders = booking.getLocalOrders();
    const order = orders.find((item) => item.order_id === orderId) || orders[0] || null;
    this.setData({ order });
  },

  goHome() {
    wx.reLaunch({ url: "/pages/index/index" });
  },

  viewOrders() {
    wx.reLaunch({ url: "/pages/index/index?panel=mine" });
  }
});
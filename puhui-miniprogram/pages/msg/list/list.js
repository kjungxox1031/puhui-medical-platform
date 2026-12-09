const MSG_KEY = "med_medical_msgs";
const READ_KEY = "med_medical_read";

Page({
  data: {
    msgs: [],
    unread: 0
  },

  onLoad() {
    this.loadMsgs();
  },

  onShow() {
    this.loadMsgs();
  },

  loadMsgs() {
    const raw = wx.getStorageSync(MSG_KEY) || [];
    const read = wx.getStorageSync(READ_KEY) || {};
    const msgs = (Array.isArray(raw) ? raw : []).map((item) => Object.assign({}, item, {
      read: !!read[item.key]
    }));
    this.setData({
      msgs,
      unread: msgs.filter((item) => !item.read).length
    });
  },

  openDetail(e) {
    const index = Number(e.currentTarget.dataset.index);
    const msg = this.data.msgs[index];
    if (!msg) return;
    const read = wx.getStorageSync(READ_KEY) || {};
    read[msg.key] = true;
    wx.setStorageSync(READ_KEY, read);
    this.loadMsgs();
    wx.navigateTo({
      url: `/pages/msg/detail/detail?order_id=${encodeURIComponent(msg.order_id)}&title=${encodeURIComponent(msg.title)}&desc=${encodeURIComponent(msg.desc)}&time=${encodeURIComponent(msg.time)}&type=${encodeURIComponent(msg.type)}`
    });
  }
});
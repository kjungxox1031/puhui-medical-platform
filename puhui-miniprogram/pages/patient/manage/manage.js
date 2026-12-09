const patients = require("../../../utils/patients.js");

Page({
  data: {
    accountText: "",
    cards: [],
    currentName: "",
    currentCardNo: ""
  },

  onLoad() {
    this._user = wx.getStorageSync("med_user") || null;
    const user = this._user;
    const accountText = user
      ? (user.login_type === "wechat" ? `微信账号 ${user.nickname || ""}` : `手机账号 ${user.masked_phone || user.phone || ""}`)
      : "未登录（游客）";
    this.setData({ accountText });
    this.loadCards();
  },

  onShow() {
    if (this._loaded) this.loadCards();
  },

  loadCards() {
    const user = this._user;
    const list = patients.getProfiles(user);
    const current = patients.getCurrentCard(user);
    this.setData({
      cards: list.map((item) => Object.assign({}, item, {
        maskedIdCard: patients.maskIdCard(item.idCard) || "未填写",
        phoneText: item.phone || "未填写",
        isDefault: !!current && current.cardNo === item.cardNo,
        avatarChar: String(item.name || "患").charAt(0)
      })),
      currentName: current ? current.name : "未绑定",
      currentCardNo: current ? current.cardNo : ""
    });
    this._loaded = true;
  },

  openCard(e) {
    const cardNo = e.currentTarget.dataset.cardno;
    if (!cardNo) return;
    patients.setCurrentCard(this._user, cardNo);
    wx.navigateTo({
      url: `/pages/patient/card/card?cardNo=${encodeURIComponent(cardNo)}`
    });
  },

  addCard() {
    wx.navigateTo({ url: "/pages/patient/form/form?mode=bind" });
  },

  goBack() {
    wx.navigateBack();
  }
});
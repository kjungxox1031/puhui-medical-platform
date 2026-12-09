const patients = require("../../../utils/patients.js");

Page({
  data: {
    logged: false,
    accountText: "未登录",
    phoneText: "未绑定",
    cardCount: 0
  },

  onShow() {
    this.loadAccount();
  },

  loadAccount() {
    const user = wx.getStorageSync("med_user") || null;
    const logged = !!(user && user.token);
    const phone = String((user && (user.phone || user.masked_phone)) || "");
    let accountText = "未登录";
    if (logged) accountText = user.login_type === "wechat" ? `微信授权（${user.nickname || "微信患者"}）` : "手机号登录";
    this.setData({
      logged,
      accountText,
      phoneText: phone ? this.maskPhone(phone) : "未绑定",
      cardCount: patients.getProfiles(user).length
    });
  },

  maskPhone(phone) {
    const value = String(phone || "").trim();
    if (value.length >= 8) return `${value.slice(0, 3)}****${value.slice(-4)}`;
    return value;
  },

  goManage() {
    wx.navigateTo({ url: "/pages/patient/manage/manage" });
  },

  goLogin() {
    wx.reLaunch({ url: "/pages/index/index" });
  },

  logout() {
    wx.showModal({
      title: "退出登录",
      content: "退出后将切换为未登录就诊人，需重新授权微信或手机号登录。",
      success: (res) => {
        if (!res.confirm) return;
        wx.removeStorageSync("med_user");
        const name = patients.getCurrentName(null);
        patients.setCurrentName(null, name);
        wx.showToast({ title: "已退出登录", icon: "success" });
        setTimeout(() => {
          wx.reLaunch({ url: "/pages/index/index" });
        }, 600);
      }
    });
  }
});
const BASE_URL = "http://192.168.5.3:8080";

App({
  globalData: {
    baseUrl: BASE_URL,
    user: null
  },
  onLaunch() {
    this.globalData.user = wx.getStorageSync("med_user") || null;
  }
});
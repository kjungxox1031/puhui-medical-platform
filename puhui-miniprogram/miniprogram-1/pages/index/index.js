const BASE_URL = "http://103.236.91.136:55337";

Page({
  data: {
    currentPatient: "测试患者A",
    user: null,
    showLoginModal: false,
    phoneInput: "",
    codeInput: "",
    activePanel: "reg",
    msgInput: "",
    scrollTop: 9999,
    depts: [
      { name: "心内科", doctor: "李主任", desc: "专家号 ¥25 · 余号充足" },
      { name: "消化内科", doctor: "王医师", desc: "普通号 ¥15 · 余号充足" },
      { name: "骨科", doctor: "张主任", desc: "专家号 ¥25 · 余号紧张" },
      { name: "皮肤专科", doctor: "赵医师", desc: "特色门诊 ¥20 · 余号充足" }
    ],
    reports: [],
    bills: [],
    orders: [],
    consult: { messages: [] }
  },

  onLoad() {
    const savedUser = wx.getStorageSync("med_user") || null;
    this.setData({ user: savedUser }, () => {
      this.loadData();
    });
  },

  handleAuthClick() {
    if (this.data.user && this.data.user.token) {
      wx.showModal({
        title: "提示",
        content: "确定退出当前登录账号吗？",
        success: (res) => {
          if (res.confirm) {
            wx.removeStorageSync("med_user");
            this.setData({ user: null });
          }
        }
      });
    } else {
      this.setData({ showLoginModal: true });
    }
  },

  closeLogin() {
    this.setData({ showLoginModal: false });
  },

  requireLogin() {
    if (!this.data.user || !this.data.user.token) {
      this.setData({ showLoginModal: true });
      return false;
    }
    return true;
  },

  // 调用真实 wx.login 获取微信临时凭证 code 并向后端换取登录态
  loginWechat() {
    wx.login({
      success: (loginRes) => {
        wx.request({
          url: `${BASE_URL}/api/login/wechat`,
          method: "POST",
          header: { "Content-Type": "application/json" },
          data: {
            code: loginRes.code || "WX_MINI_MOCK",
            nickname: "微信患者_" + this.data.currentPatient.slice(-1)
          },
          success: (r) => {
            if (r.data && r.data.code === 200) {
              wx.setStorageSync("med_user", r.data.data);
              this.setData({ user: r.data.data, showLoginModal: false });
              wx.showToast({ title: "微信授权成功", icon: "success" });
            }
          }
        });
      }
    });
  },

  onPhoneInput(e) { this.setData({ phoneInput: e.detail.value }); },
  onCodeInput(e) { this.setData({ codeInput: e.detail.value }); },
  sendSmsTip() { wx.showToast({ title: "测试验证码: 123456", icon: "none" }); },

  loginPhone() {
    wx.request({
      url: `${BASE_URL}/api/login/phone`,
      method: "POST",
      header: { "Content-Type": "application/json" },
      data: { phone: this.data.phoneInput.trim(), sms_code: this.data.codeInput.trim() },
      success: (r) => {
        if (r.data && r.data.code === 200) {
          wx.setStorageSync("med_user", r.data.data);
          this.setData({ user: r.data.data, showLoginModal: false });
          wx.showToast({ title: "手机号登录成功", icon: "success" });
        } else {
          wx.showToast({ title: r.data.msg || "登录失败", icon: "none" });
        }
      }
    });
  },

  loadData() {
    const header = this.data.user && this.data.user.token ? { token: this.data.user.token } : {};
    wx.request({
      url: `${BASE_URL}/api/init`,
      method: "GET",
      header,
      data: { patient: this.data.currentPatient },
      success: (res) => {
        if (res.data && res.data.code === 200) {
          const d = res.data.data;
          this.setData({
            reports: d.reports || [],
            bills: d.bills || [],
            orders: d.orders || [],
            consult: d.consult || { messages: [] },
            scrollTop: 9999
          });
        }
      }
    });
  },

  switchPanel(e) {
    const panel = e.currentTarget.dataset.panel;
    this.setData({ activePanel: panel });
    if (panel === "consult") this.setData({ scrollTop: 9999 });
  },

  switchPatient() {
    const next = this.data.currentPatient === "测试患者A" ? "测试患者B" : "测试患者A";
    this.setData({ currentPatient: next }, () => this.loadData());
  },

  bookDept(e) {
    if (!this.requireLogin()) return;
    const { dept, doctor } = e.currentTarget.dataset;
    wx.showModal({
      title: "确认预约",
      content: `确认为【${this.data.currentPatient}】预约 ${dept}（${doctor}）吗？`,
      success: (res) => {
        if (res.confirm) {
          wx.request({
            url: `${BASE_URL}/api/register`,
            method: "POST",
            header: { "Content-Type": "application/json", token: this.data.user.token },
            data: { patient: this.data.currentPatient, dept, doctor },
            success: (r) => {
              if (r.data && r.data.code === 401) { this.requireLogin(); return; }
              if (r.data && r.data.code === 200) {
                wx.showToast({ title: "挂号成功", icon: "success" });
                this.loadData();
              }
            }
          });
        }
      }
    });
  },

  payBill(e) {
    if (!this.requireLogin()) return;
    const bill_id = e.currentTarget.dataset.id;
    wx.request({
      url: `${BASE_URL}/api/pay`,
      method: "POST",
      header: { "Content-Type": "application/json", token: this.data.user.token },
      data: { bill_id },
      success: (r) => {
        if (r.data && r.data.code === 401) { this.requireLogin(); return; }
        if (r.data && r.data.code === 200) {
          wx.showToast({ title: "门诊缴费成功", icon: "success" });
          this.loadData();
        }
      }
    });
  },

  onInputMsg(e) { this.setData({ msgInput: e.detail.value }); },

  sendConsult() {
    if (!this.requireLogin()) return;
    const text = this.data.msgInput.trim();
    if (!text) return;
    this.setData({ msgInput: "" });
    wx.request({
      url: `${BASE_URL}/api/consult/send`,
      method: "POST",
      header: { "Content-Type": "application/json", token: this.data.user.token },
      data: { patient: this.data.currentPatient, text },
      success: (r) => {
        if (r.data && r.data.code === 401) { this.requireLogin(); return; }
        if (r.data && r.data.code === 200) {
          this.setData({ consult: r.data.data, scrollTop: 9999 });
        }
      }
    });
  }
});
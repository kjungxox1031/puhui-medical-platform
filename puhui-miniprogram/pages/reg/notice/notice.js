Page({
  data: {
    dept: "",
    patient: "",
    from: "",
    agreed: false,
    canConfirm: false
  },

  onLoad(options) {
    const dept = decodeURIComponent(options.dept || "");
    const patient = decodeURIComponent(options.patient || "") || wx.getStorageSync("med_patient") || "";
    const from = options.from || "";
    this.setData({ dept, patient, from });
  },

  toggleAgree() {
    const agreed = !this.data.agreed;
    this.setData({ agreed, canConfirm: agreed });
  },

  confirm() {
    if (!this.data.agreed) {
      wx.showToast({ title: "请先勾选已阅读并同意《预约挂号须知》", icon: "none" });
      return;
    }
    const user = wx.getStorageSync("med_user") || null;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "预约挂号需要先完成实名登录，请返回首页登录后再继续。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    const dept = this.data.dept ? `&dept=${encodeURIComponent(this.data.dept)}` : "";
    wx.redirectTo({
      url: `/pages/reg/choose/choose?patient=${encodeURIComponent(this.data.patient)}${dept}`
    });
  }
});

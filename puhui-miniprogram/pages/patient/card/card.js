const patients = require("../../../utils/patients.js");

Page({
  data: {
    card: null,
    maskedIdCard: "",
    isDefault: false,
    showQr: false
  },

  onLoad(options) {
    this._user = wx.getStorageSync("med_user") || null;
    this._cardNo = (options && options.cardNo) || "";
    this.loadCard();
  },

  onShow() {
    if (this._loaded) this.loadCard();
  },


  loadCard() {
    const user = this._user;
    const card = patients.findByCardNo(user, this._cardNo) || patients.getCurrentCard(user);
    if (!card) {
      wx.showToast({ title: "就诊卡不存在", icon: "none" });
      setTimeout(() => wx.navigateBack(), 800);
      return;
    }
    this._cardNo = card.cardNo;
    const current = patients.getCurrentCard(user);
    this.setData({
      card,
      maskedIdCard: patients.maskIdCard(card.idCard),
      isDefault: !!current && current.cardNo === card.cardNo
    }, () => {
      this._loaded = true;
      if (this.data.showQr) this.drawQr();
    });
  },

  openQr() {
    if (!this.data.card) return;
    this.setData({ showQr: true }, () => {
      wx.nextTick(() => this.drawQr());
    });
  },

  closeQr() {
    this.setData({ showQr: false });
  },

  noop() {},

  drawQr() {
    const cardNo = this.data.card && this.data.card.cardNo;
    if (!cardNo) return;
    wx.createSelectorQuery()
      .select("#cardQr")
      .fields({ node: true, size: true })
      .exec((res) => {
        const item = res && res[0];
        if (!item || !item.node) return;
        const canvas = item.node;
        const ctx = canvas.getContext("2d");
        const dpr = (wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 2) || 2;
        const size = item.width;
        canvas.width = size * dpr;
        canvas.height = size * dpr;
        ctx.scale(dpr, dpr);
        ctx.fillStyle = "#ffffff";
        ctx.fillRect(0, 0, size, size);

        const n = 25;
        const cell = size / n;
        let seed = 0;
        for (let i = 0; i < cardNo.length; i++) {
          seed = (seed * 33 + cardNo.charCodeAt(i)) % 2147483647;
        }
        const nextRandom = () => {
          seed = (seed * 1103515245 + 12345) % 2147483647;
          return seed / 2147483647;
        };
        const inFinder = (x, y) => (x < 8 && y < 8) || (x >= n - 8 && y < 8) || (x < 8 && y >= n - 8);

        ctx.fillStyle = "#111827";
        for (let y = 0; y < n; y++) {
          for (let x = 0; x < n; x++) {
            if (inFinder(x, y)) continue;
            if (nextRandom() > 0.55) ctx.fillRect(x * cell, y * cell, cell, cell);
          }
        }

        const finder = (ox, oy) => {
          ctx.fillStyle = "#111827";
          ctx.fillRect(ox * cell, oy * cell, 7 * cell, 7 * cell);
          ctx.fillStyle = "#ffffff";
          ctx.fillRect((ox + 1) * cell, (oy + 1) * cell, 5 * cell, 5 * cell);
          ctx.fillStyle = "#111827";
          ctx.fillRect((ox + 2) * cell, (oy + 2) * cell, 3 * cell, 3 * cell);
        };
        finder(0, 0);
        finder(n - 7, 0);
        finder(0, n - 7);
      });
  },

  goEdit() {
    wx.navigateTo({
      url: `/pages/patient/form/form?mode=edit&cardNo=${encodeURIComponent(this._cardNo)}`
    });
  },

  unbind() {
    const card = this.data.card;
    if (!card) return;
    wx.showModal({
      title: "解除绑定",
      content: `确定解除「${card.name}」的就诊卡绑定吗？解除后就诊信息将不再保留。`,
      confirmText: "解除绑定",
      confirmColor: "#ef4444",
      success: (res) => {
        if (!res.confirm) return;
        const list = patients.removeProfile(this._user, card.cardNo);
        if (list.length) {
          patients.setCurrentCard(this._user, list[0].cardNo);
        } else {
          wx.removeStorageSync("med_patient");
        }
        wx.showToast({ title: "已解除绑定", icon: "success" });
        setTimeout(() => wx.navigateBack(), 800);
      }
    });
  }
});
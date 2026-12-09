<template>
  <div class="mp-root">
<div class="page">
<div class="qr-card">
<div class="qr-entry" @click="openQr">
<span class="qr-entry-icon">▣</span>
<span class="qr-entry-text">出示就诊码</span>
</div>
<span class="qr-no">登记号：{{card.cardNo}}</span>
</div>
<div class="info-card">
<div class="info-head">
<div class="info-title-wrap">
<span class="info-title">就诊卡信息</span>
<span :class="`info-badge ${card.verified ? 'b-ok' : 'b-none'}`">{{card.verified ? '已实名' : '未实名'}}</span>
</div>
<span class="info-default" v-if="isDefault">默认就诊卡</span>
</div>
<div class="info-row">
<span class="info-label">姓名</span>
<span class="info-value">{{card.name}}</span>
</div>
<div class="info-row">
<span class="info-label">证件类型</span>
<span class="info-value">{{card.idType}}</span>
</div>
<div class="info-row">
<span class="info-label">证件号码</span>
<span class="info-value">{{maskedIdCard || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">出生日期</span>
<span class="info-value">{{card.birthday || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">民族</span>
<span class="info-value">{{card.nation || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">关系</span>
<span class="info-value">{{card.relation || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">联系电话</span>
<span class="info-value">{{card.phone || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">职业</span>
<span class="info-value">{{card.occupation || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">联系地址</span>
<span class="info-value">{{card.region || '未填写'}}</span>
</div>
<div class="info-row">
<span class="info-label">详细地址</span>
<span class="info-value">{{card.address || '未填写'}}</span>
</div>
<div class="info-row last">
<span class="info-label">工作单位</span>
<span class="info-value">{{card.company || '未填写'}}</span>
</div>
</div>
<div class="action-bar">
<div class="btn-unbind" @click="unbind">解除绑定</div>
<div class="btn-edit" @click="goEdit">修改资料</div>
</div>
<div class="qr-mask" v-if="showQr" @click.stop="closeQr">
<div class="qr-panel" @click.stop="noop">
<span class="qr-panel-title">{{card.name}} · 就诊码</span>
<canvas id="cardQr" class="qr-canvas"></canvas>
<span class="qr-no">登记号：{{card.cardNo}}</span>
<span class="qr-panel-close" @click.stop="closeQr">关闭</span>
</div>
</div>
</div>
  </div>
</template>

<script>
import patients from '~/utils/patients.js'

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    card: null,
    maskedIdCard: "",
    isDefault: false,
    showQr: false
  
    }
  },

  methods: {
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
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f7f9;
}

.page {
  padding: 12px 12px 100px;
  box-sizing: border-box;
}

.qr-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px 0 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 12px;
}

.qr-canvas {
  width: 190px;
  height: 190px;
}

.qr-entry {
  width: 190px;
  height: 190px;
  border: 1px dashed #99f6e4;
  border-radius: 10px;
  background: #f0fdfa;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.qr-entry-icon {
  font-size: 44px;
  color: #0d9488;
  line-height: 1;
}

.qr-entry-text {
  margin-top: 10px;
  font-size: 14px;
  font-weight: 700;
  color: #0f766e;
}

.qr-mask {
  position: fixed;
  left: 50%;
  top: 0;
  right: auto;
  bottom: 0;
  background: rgba(15, 23, 42, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 20;
 transform: translateX(-50%); width: 100%; max-width: 480px;}

.qr-panel {
  width: 310px;
  background: #ffffff;
  border-radius: 12px;
  padding: 18px 0 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.qr-panel-title {
  font-size: 15px;
  font-weight: 700;
  color: #111827;
  margin-bottom: 12px;
}

.qr-panel-close {
  margin-top: 13px;
  padding: 5px 22px;
  font-size: 14px;
  font-weight: 700;
  color: #0f766e;
  border: 0.5px solid #99f6e4;
  border-radius: 20px;
}

.qr-no {
  margin-top: 12px;
  font-size: 13px;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

.info-card {
  background: #fff;
  border-radius: 12px;
  padding: 4px 14px 0;
}

.info-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 0 10px;
  border-bottom: 0.5px solid #eef2f6;
}

.info-title-wrap {
  display: flex;
  align-items: center;
}

.info-title {
  font-size: 16px;
  font-weight: 700;
  color: #111827;
}

.info-badge {
  margin-left: 7px;
  font-size: 10px;
  padding: 2px 7px;
  border-radius: 9px;
}

.b-ok {
  background: #fef3c7;
  color: #b45309;
}

.b-none {
  background: #f1f5f9;
  color: #64748b;
}

.info-default {
  font-size: 12px;
  color: #cbd5e1;
}

.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 0.5px solid #f3f6fa;
}

.info-row.last {
  border-bottom: none;
}

.info-label {
  font-size: 13px;
  color: #9ca3af;
  flex-shrink: 0;
}

.info-value {
  font-size: 14px;
  color: #111827;
  text-align: right;
  margin-left: 20px;
  word-break: break-all;
}

.action-bar {
  position: fixed;
  left: 50%;
  right: auto;
  bottom: 0;
  display: flex;
  gap: 14px;
  padding: 10px 16px 20px;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(15, 23, 42, 0.06);
 transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.btn-unbind {
  flex: 1;
  height: 44px;
  line-height: 44px;
  text-align: center;
  font-size: 15px;
  color: #ef4444;
  border: 1px solid #ef4444;
  border-radius: 22px;
  background: #fff;
}

.btn-edit {
  flex: 1;
  height: 44px;
  line-height: 44px;
  text-align: center;
  font-size: 15px;
  color: #0d9488;
  border: 1px solid #0d9488;
  border-radius: 22px;
  background: #fff;
}
</style>

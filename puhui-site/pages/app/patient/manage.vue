<template>
  <div class="mp-root">
<div class="container">
<div class="head-card">
<div class="head-row">
<span class="head-title">就诊人管理</span>
<div class="tag-btn" @click="goBack">‹ 返回</div>
</div>
<div class="head-sub">登录账号：{{accountText}}</div>
<div class="head-sub">当前就诊人：{{currentName}}</div>
<div class="head-sub">本页仅展示当前账号下的就诊卡（{{cards.length}} 张）</div>
</div>
<div :class="`patient-card ${item.isDefault ? 'selected' : ''}`" v-for="item in cards" :key="item.cardNo" :data-cardno="item.cardNo" @click="openCard">
<div class="card-head">
<div class="card-avatar">{{item.avatarChar}}</div>
<div class="card-main">
<div class="card-name-row">
<span class="card-name">{{item.name}}</span>
<span :class="`card-badge ${item.verified ? 'b-ok' : 'b-none'}`">{{item.verified ? '已实名' : '未实名'}}</span>
<span class="card-default" v-if="item.isDefault">默认</span>
</div>
<div class="card-row">
<span class="card-label">登记号</span>
<span class="card-value">{{item.cardNo}}</span>
</div>
<div class="card-row">
<span class="card-label">{{item.idType}}</span>
<span class="card-value">{{item.maskedIdCard}}</span>
</div>
<div class="card-row">
<span class="card-label">联系电话</span>
<span class="card-value">{{item.phoneText}}</span>
</div>
</div>
<span class="card-arrow">›</span>
</div>
</div>
<div class="empty-tip" v-if="!cards.length">暂无就诊卡，请点击下方按钮绑定就诊卡</div>
<div class="add-btn" @click="addCard">添加就诊人（绑定就诊卡）</div>
<div class="tips">
<div class="tips-title">温馨提示</div>
<div class="tips-text">1. 您最多可绑定 5 张就诊卡。</div>
<div class="tips-text">2. 姓名、证件类型、证件号码、出生日期、民族提交后不可修改。</div>
<div class="tips-text">3. 关系、婚姻状态、联系电话、职业、所在地区、详细地址、工作单位可随时修改。</div>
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
    accountText: "",
    cards: [],
    currentName: "",
    currentCardNo: ""
  
    }
  },

  methods: {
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
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f7f9;
  padding-bottom: 20px;
}

.container {
  padding: 12px;
}

.head-card {
  background: linear-gradient(135deg, #0f766e, #0d9488);
  color: #fff;
  padding: 13px;
  border-radius: 9px;
  margin-bottom: 10px;
}

.head-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.head-title {
  font-size: 15px;
  font-weight: 700;
}

.head-sub {
  font-size: 11.5px;
  opacity: 0.92;
  margin-top: 5px;
}

.tag-btn {
  font-size: 11px;
  color: #0f766e;
  background: #f0fdfa;
  border: 0.5px solid #99f6e4;
  padding: 3px 8px;
  border-radius: 12px;
}

.patient-card {
  position: relative;
  background: #fff;
  border-radius: 9px;
  padding: 12px;
  margin-bottom: 8px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.patient-card.selected {
  border-color: #0d9488;
  background: #f0fdfa;
}

.card-head {
  display: flex;
  align-items: flex-start;
}

.card-avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: #e0f2fe;
  color: #0369a1;
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 9px;
  flex-shrink: 0;
}

.card-main {
  flex: 1;
  min-width: 0;
}

.card-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-name {
  font-size: 14.5px;
  font-weight: 700;
  color: #0f172a;
}

.card-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 9px;
}

.card-default {
  font-size: 10px;
  color: #0f766e;
  border: 0.5px solid #99f6e4;
  padding: 1px 6px;
  border-radius: 9px;
}

.b-ok {
  background: #dcfce7;
  color: #15803d;
}

.b-none {
  background: #fef3c7;
  color: #b45309;
}

.card-row {
  display: flex;
  justify-content: space-between;
  margin-top: 6px;
}

.card-label {
  font-size: 11.5px;
  color: #94a3b8;
}

.card-value {
  font-size: 11.5px;
  color: #1e293b;
  max-width: 65%;
  text-align: right;
}

.card-arrow {
  font-size: 16px;
  color: #cbd5e1;
  align-self: center;
  margin-left: 6px;
}

.add-btn {
  text-align: center;
  font-size: 13px;
  color: #fff;
  background: #0d9488;
  border-radius: 6px;
  padding: 11px 0;
  margin-top: 4px;
}

.empty-tip {
  text-align: center;
  color: #94a3b8;
  font-size: 12.5px;
  padding: 15px 0;
}

.tips {
  margin-top: 12px;
  padding: 0 4px;
}

.tips-title {
  font-size: 12px;
  color: #f59e0b;
  font-weight: 700;
}

.tips-text {
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.8;
}
</style>

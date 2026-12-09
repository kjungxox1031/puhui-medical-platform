<template>
  <div class="mp-root">
<div class="container">
<template v-if="activePanel === 'reg'">
<div class="top-bar">
<div class="top-title">普惠互联网医院</div>
<div class="top-sub">在线预约挂号 · 在线问诊 · 门诊缴费 · 智能分诊</div>
</div>
<div class="card-big" v-if="patientProfile && patientProfile.cardNo">
<div class="card-big-main">
<div class="card-big-title">
<span class="card-big-name">{{patientProfile.name}}</span>
<span class="card-big-meta" v-if="profileMeta">{{profileMeta}}</span>
</div>
<div class="card-big-row">
<div class="card-switch" @click="switchPatient">⇄ 切换</div>
<span class="card-big-no">门诊号：{{patientProfile.cardNo}}</span>
</div>
</div>
<div class="card-big-qr" :data-cardno="patientProfile.cardNo" @click.stop="openQr">
<div class="qr-icon">
<div class="qr-corner tl"></div>
<div class="qr-corner tr"></div>
<div class="qr-corner bl"></div>
<div class="qr-block b1"></div>
<div class="qr-block b2"></div>
</div>
<span class="qr-text">出示就诊码</span>
</div>
</div>
<div class="card-big card-big-empty" v-else @click="goBindCard">
<span class="card-big-empty-text">+ 绑定就诊卡</span>
</div>
<div class="auth-bar auth-bar-plain">
<span class="auth-text" v-if="user && user.token">{{user.login_type === 'wechat' ? '🟢 微信已授权 (' + user.nickname + ')' : '📱 手机已绑定 (' + (user.masked_phone || user.phone) + ')'}}</span>
<span class="auth-text" v-else>⚠️ 未登录账号（挂号需先授权微信或手机）</span>
<div class="auth-btn" v-if="!user || !user.token" @click="handleAuthClick">立即登录</div>
</div>
<div class="grid-4">
<div class="grid-item" @click="goBooking">
<div class="icon-box c-green">挂</div>
<span class="grid-text">预约挂号</span>
</div>
<div class="grid-item" @click="goConsult">
<div class="icon-box c-blue">问</div>
<span class="grid-text">在线问诊</span>
</div>
<div class="grid-item" data-panel="pay" @click="switchPanel">
<div class="icon-box c-orange">¥</div>
<span class="grid-text">门诊缴费</span>
</div>
<div class="grid-item" data-panel="triage" @click="switchPanel">
<div class="icon-box c-purple">导</div>
<span class="grid-text">智能分诊</span>
</div>
</div>
<div class="entry-tip">点击「预约挂号」进入独立页面，按「选择科室 → 选择医生与号源 → 确认挂号」完成预约</div>
</template>
<template v-else-if="activePanel === 'guide'">
<div class="panel-head">
<span class="panel-title">导诊</span>
<span class="panel-sub">共 {{guideCards.length}} 条就诊记录</span>
</div>
<div class="guide-card" v-for="item in guideCards" :key="item.order_id">
<div class="guide-head">
<div class="guide-avatar">👩</div>
<span class="guide-patient">{{item.patient}}</span>
<span class="guide-type">{{item.visitType}}</span>
</div>
<div class="guide-body">
<div class="guide-date-row">
<div class="guide-no">
<span class="guide-no-num">{{item.guideNo}}</span>
<span class="guide-no-label">诊号</span>
</div>
<div class="guide-date">
<span class="guide-date-text">{{item.dateText}} {{item.weekdayText}}</span>
<span class="guide-time-text">{{item.timeRange}}</span>
</div>
</div>
<div class="guide-divider"></div>
<div class="guide-row">
<span class="guide-label">医生</span>
<span class="guide-value">{{item.doctor}}{{item.title ? ' · ' + item.title : ''}}</span>
</div>
<div class="guide-row">
<span class="guide-label">科室</span>
<span class="guide-value">{{item.dept}}</span>
</div>
<div class="guide-row">
<span class="guide-label">医院</span>
<span class="guide-value">{{item.hospital}}</span>
</div>
<div class="guide-row">
<span class="guide-label">状态</span>
<span class="guide-value">{{item.status}} · {{item.paid ? '已支付 ¥' + item.fee : '待支付 ¥' + item.fee}}</span>
</div>
</div>
<div class="guide-actions">
<button v-if="!item.paid && item.local" class="btn-primary btn-sm" :data-order="item.order_id" @click="payBill" data-id="">去支付</button>
<button v-if="item.paid && item.local" class="btn-danger btn-sm" :data-order="item.order_id" @click="refundOrder">退号退费</button>
<span v-if="!item.local" class="guide-tip">由医院系统管理，退号请到院办理</span>
</div>
</div>
<div v-if="guideCards.length === 0" class="empty-tip">
暂无就诊记录，完成预约挂号后将在这里显示日期、时间、医生、科室与医院
</div>
<button v-if="guideCards.length === 0" class="btn-primary btn-full" data-panel="reg" @click="switchPanel">去预约挂号</button>
</template>
<template v-else-if="activePanel === 'msg'">
<div :class="`msg-panel ${chatOpen ? 'msg-panel-chat' : ''}`">
<div :class="`panel-head ${chatOpen ? 'panel-head-back' : ''}`">
<div class="panel-back" v-if="chatOpen" @click="closeChat">‹</div>
<span class="panel-title">消息 ({{msgUnread}})</span>
</div>
<template v-if="!chatOpen">
<div class="msg-card" @click="goMedicalList">
<div class="msg-icon">＋</div>
<div class="msg-main">
<div class="msg-title-row">
<span class="msg-title">就医消息</span>
<span class="msg-top-tag">已置顶</span>
</div>
<span class="msg-preview">{{medicalPreview}}</span>
</div>
<div class="msg-side">
<span class="msg-time">{{medicalTime}}</span>
<span class="msg-count">{{medicalMessages.length}}</span>
</div>
</div>
<div class="sec-title session-title">
<span class="sec-title-text">在线问诊</span>
<span class="sec-sub">{{consultSessions.length}} 个会话</span>
</div>
<div class="chat-session" v-for="(item, index) in consultSessions" :key="item.key" :data-index="index" @click="openSession">
<div :class="`session-avatar ${item.online ? 'online' : ''}`">{{item.avatar}}</div>
<div class="session-main">
<div class="session-top">
<span class="session-name">{{item.name}}</span>
<span class="session-time">{{item.time}}</span>
</div>
<div class="session-bottom">
<span class="session-sub">{{item.sub}}</span>
<span :class="`session-status ${item.online ? 'st-online' : ''}`">{{item.status}}</span>
</div>
<span class="session-preview">{{item.preview}}</span>
</div>
</div>
<div class="empty-tip" v-if="consultSessions.length === 0">暂无在线问诊会话，挂号时选择「在线问诊」后将在此生成会话</div>
<div class="list-end">没有更多了</div>
</template>
<template v-else>
<div class="section chat-section">
<div class="sec-title">
<span class="sec-title-text">{{chatDoctor}}</span>
<span :class="`badge ${chatState === 'accepted' ? 'b-ok' : 'b-none'}`">{{chatStateText}}</span>
</div>
<div class="accept-tip" v-if="chatState === 'pending'">
<div class="accept-tip-main">
<span class="accept-tip-title">等待医生接诊</span>
<span class="accept-tip-desc">医生点击接诊后才能发送消息，页面每 5 秒自动刷新接诊状态</span>
</div>
<button class="btn-ghost btn-sm" @click="refreshAcceptState">刷新状态</button>
</div>
<div class="accept-tip accept-tip-warn" v-else-if="chatState === 'finished'">
<div class="accept-tip-main">
<span class="accept-tip-title">本次问诊已结束</span>
<span class="accept-tip-desc">在线问诊自支付起 48 小时内有效，到期后自动关闭。如需继续咨询，请重新发起在线问诊</span>
</div>
</div>
<div class="chat-box chat-box-flex">
<div :id="`msg-${index}`" :class="`msg-row ${item.sender === 'patient' ? 'row-pat' : 'row-doc'}`" v-for="(item, index) in consult.messages" :key="item.key">
<div :class="`msg ${item.sender === 'patient' ? 'msg-pat' : 'msg-doc'}`">
<img v-if="item.type === 'image' && item.image" class="chat-img" :src="item.image" :data-src="item.image" @click="previewConsultImg" />
<div v-else>{{item.text}}</div>
<div class="msg-time">{{item.time}}</div>
</div>
</div>
</div>
<div class="chat-input-row">
<div :class="`img-btn ${!chatSendable ? 'img-btn-disabled' : ''}`" @click="chooseAndSendImage">📷</div>
<input class="chat-input" :disabled="!chatSendable" :value="msgInput" @input="mpEvent('onInputMsg', $event)" :placeholder="chatState === 'pending' ? '医生接诊后才能发送消息' : (chatState === 'finished' ? '本次问诊已结束' : '输入症状描述或追问医生...')" @keyup.enter="mpEvent('sendConsult', $event)" />
<button :class="`btn-primary btn-send ${canSubmit ? 'btn-send-on' : ''}`" @click="sendConsult">发送</button>
</div>
</div>
</template>
</div>
</template>
<template v-else-if="activePanel === 'mine'">
<div class="profile-head">
<div class="profile-main">
<div class="profile-avatar">{{patientProfile.avatarChar || '患'}}</div>
<div class="profile-info">
<span class="profile-name">{{patientProfile.name || '未绑定就诊人'}}</span>
<span class="profile-phone">{{maskedPhone || '未登录账号'}}</span>
</div>
</div>
</div>
<div class="card-big" v-for="item in myCards" :key="item.cardNo">
<div class="card-big-main">
<div class="card-big-title">
<span class="card-big-name">{{item.name}}</span>
<span class="card-big-meta" v-if="item.metaText">{{item.metaText}}</span>
<span class="card-big-current" v-if="item.current">当前</span>
</div>
<div class="card-big-row">
<div class="card-switch" :data-cardno="item.cardNo" @click.stop="switchCard">⇄ 切换</div>
<span class="card-big-no">门诊号：{{item.cardNo}}</span>
</div>
</div>
<div class="card-big-qr" :data-cardno="item.cardNo" @click.stop="openQr">
<div class="qr-icon">
<div class="qr-corner tl"></div>
<div class="qr-corner tr"></div>
<div class="qr-corner bl"></div>
<div class="qr-block b1"></div>
<div class="qr-block b2"></div>
</div>
<span class="qr-text">出示就诊码</span>
</div>
</div>
<div class="mine-card-empty" v-if="!myCards.length" @click="goBindCard">
<span class="mine-empty-title">尚未绑定就诊卡</span>
<span class="mine-empty-sub">绑定后可使用预约挂号、在线问诊与门诊缴费</span>
</div>
<div class="mine-add" @click="goBindCard">+ 添加就诊人（绑定就诊卡）</div>
<div class="mine-section">
<div class="mine-row" @click="goRegList">
<div class="mine-row-icon c-green">挂</div>
<span class="mine-row-name">挂号记录</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row" @click="goBillList">
<div class="mine-row-icon c-orange">¥</div>
<span class="mine-row-name">缴费记录</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row" @click="goConsultList">
<div class="mine-row-icon c-blue">问</div>
<span class="mine-row-name">问诊订单</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row" @click="goMedicalList">
<div class="mine-row-icon c-purple">信</div>
<span class="mine-row-name">就医消息</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row" @click="goPatientCard">
<div class="mine-row-icon c-teal">卡</div>
<span class="mine-row-name">电子就诊卡</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row" @click="goPatientManage">
<div class="mine-row-icon c-gray">人</div>
<span class="mine-row-name">就诊人管理</span>
<span class="mine-row-arrow">›</span>
</div>
<div class="mine-row mine-row-last" @click="goSettings">
<div class="mine-row-icon c-gray">设</div>
<span class="mine-row-name">设置</span>
<span class="mine-row-arrow">›</span>
</div>
</div>
</template>
<template v-else-if="activePanel === 'pay'">
<div class="panel-head panel-head-back">
<span class="panel-back" data-panel="reg" @click="switchPanel">‹</span>
<span class="panel-title">门诊缴费</span>
</div>
<div class="section">
<div class="sec-title">
<span class="sec-title-text">门诊处方与检查缴费</span>
<span class="sec-sub">支持医保/自费</span>
</div>
<div class="report-card bill-row" v-for="item in bills" :key="item.bill_id">
<div class="bill-info">
<div class="bill-title">{{item.title}}</div>
<div class="bill-meta">{{item.dept}} · {{item.time}}{{item.note ? ' · ' + item.note : ''}} · <span class="bold">¥{{item.amount}}</span></div>
</div>
<div class="bill-actions" v-if="item.status === '待缴费'">
<button class="btn-primary btn-sm" :data-id="item.bill_id" :data-order="item.order_id" @click="payBill">{{item.order_id ? '去支付' : '立即缴费'}}</button>
<button v-if="item.order_id" class="btn-ghost btn-sm" :data-order="item.order_id" @click="cancelBill">取消订单</button>
</div>
<span v-else-if="item.status === '已缴费'" class="badge b-ok">已缴费</span>
<span v-else class="badge b-none">已取消</span>
</div>
<div v-if="!bills || bills.length === 0" class="empty-tip">暂无待缴费或已缴费账单，请先完成预约挂号</div>
</div>
</template>
<template v-else-if="activePanel === 'triage'">
<div class="panel-head panel-head-back">
<span class="panel-back" data-panel="reg" @click="switchPanel">‹</span>
<span class="panel-title">智能分诊</span>
</div>
<div class="section">
<div class="sec-title">
<span class="sec-title-text">AI 智能症状导诊</span>
<span class="badge b-ok">规则引擎分诊</span>
</div>
<div class="tag-list">
<div class="sym-tag" v-for="item in ['胸闷心悸','腹痛反酸','关节腰痛','皮肤过敏']" :key="item" :data-sym="item" @click="quickTriage">{{item}}</div>
</div>
<div class="chat-input-row">
<input class="chat-input" :value="triageInput" @input="mpEvent('onTriageInput', $event)" placeholder="或输入具体症状，如：昨晚开始胃痛..." />
<button class="btn-primary" @click="submitTriage">分诊</button>
</div>
<div class="report-card triage-box" v-if="triageResult">
<div class="rpt-header">
<span class="rpt-title" style="color:#0f766e">推荐：{{triageResult.dept}}（{{triageResult.doctor}}）</span>
<button class="btn-primary btn-sm" :data-dept="triageResult.dept" :data-doctor="triageResult.doctor" @click="bookFromTriage">一键挂号</button>
</div>
<div class="conclusion"><span class="bold">导诊建议：</span>{{triageResult.tip}}</div>
</div>
</div>
</template>
<div class="tab-bar" v-if="activePanel !== 'pay' && activePanel !== 'triage'">
<div :class="`tab-item ${activePanel === 'reg' ? 'active' : ''}`" data-panel="reg" @click="switchPanel">
<div class="tab-icon icon-home"></div>
<span class="tab-text">首页</span>
</div>
<div :class="`tab-item ${activePanel === 'guide' ? 'active' : ''}`" data-panel="guide" @click="switchPanel">
<div class="tab-icon icon-guide"></div>
<span class="tab-text">导诊</span>
</div>
<div :class="`tab-item ${activePanel === 'msg' ? 'active' : ''}`" data-panel="msg" @click="switchPanel">
<div class="tab-icon icon-msg"></div>
<span class="tab-text">消息</span>
</div>
<div :class="`tab-item ${activePanel === 'mine' ? 'active' : ''}`" data-panel="mine" @click="switchPanel">
<div class="tab-icon icon-mine"></div>
<span class="tab-text">我的</span>
</div>
</div>
<div class="modal-mask" v-if="showLoginModal">
<div class="modal-box">
<div class="modal-title">患者账号登录 / 实名绑定</div>
<div class="modal-sub">根据互联网医院实名制要求，预约挂号与缴费前请先授权微信号或绑定手机号</div>
<button class="btn-wx" @click="loginWechat">🟢 微信认证授权登录</button>
<div class="wx-hint">授权后可同步微信昵称，用于生成实名就诊人档案</div>
<div class="divider">—— 或使用手机号验证码登录 ——</div>
<input class="form-input" type="tel" inputmode="numeric" maxlength="11" :value="phoneInput" @input="mpEvent('onPhoneInput', $event)" placeholder="请输入11位手机号（如 13800138000）" />
<div class="form-row">
<input class="form-input code-input" type="tel" inputmode="numeric" maxlength="6" :value="codeInput" @input="mpEvent('onCodeInput', $event)" placeholder="请输入短信验证码" />
<button :class="`btn-primary btn-code ${codeCountdown > 0 ? 'btn-disabled' : ''}`" @click="sendSmsTip">{{codeCountdown > 0 ? codeCountdown + 's 后重发' : '获取验证码'}}</button>
</div>
<div class="code-hint" v-if="codeVisible">测试验证码：<span class="code-num">{{smsCode}}</span>，{{codeCountdown}} 秒后失效</div>
<button class="btn-primary btn-full" @click="loginPhone">手机号登录并继续</button>
<div class="modal-close" @click="closeLogin">暂不登录，先逛逛</div>
</div>
</div>
<div class="modal-mask" v-if="showQrModal" @click.stop="closeQr">
<div class="qr-modal" @click.stop="noop">
<div class="qr-modal-head">
<span class="qr-modal-title">{{qrCard.name}}</span>
<span class="qr-modal-close" @click.stop="closeQr">✕</span>
</div>
<canvas id="barCanvas" class="qr-bar"></canvas>
<canvas id="qrCanvas" :class="`qr-code ${qrSizeKey === 'l' ? 'qr-code-l' : (qrSizeKey === 's' ? 'qr-code-s' : 'qr-code-m')}`"></canvas>
<span class="qr-modal-no">门诊号：{{qrCard.cardNo}}</span>
<div class="qr-size-row">
<span :class="`qr-size ${qrSizeKey === 'l' ? 'qr-size-on' : ''}`" data-size="l" @click.stop="changeQrSize">大</span>
<span :class="`qr-size ${qrSizeKey === 'm' ? 'qr-size-on' : ''}`" data-size="m" @click.stop="changeQrSize">中</span>
<span :class="`qr-size ${qrSizeKey === 's' ? 'qr-size-on' : ''}`" data-size="s" @click.stop="changeQrSize">小</span>
</div>
</div>
</div>
</div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'
import patients from '~/utils/patients.js'

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const CONSULT_KEY = "med_consult_msgs";
const LEGACY_GREETING = "您好，我是值班医生，请描述您的症状、持续时间或不适表现。";

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    currentPatient: "",
    patientProfile: null,
    myCards: [],
    maskedPhone: "",
    profileMeta: "",
    user: null,
    showQrModal: false,
    qrCard: null,
    qrSizeKey: "m",
    showLoginModal: false,
    phoneInput: "",
    codeInput: "",
    smsCode: "",
    codeVisible: false,
    codeCountdown: 0,
    activePanel: "reg",
    msgInput: "",
    scrollTop: 9999,
    scrollInto: "",
    depts: [
      { name: "心内科", doctor: "李主任", desc: "专家号 ¥25 · 余号充足" },
      { name: "消化内科", doctor: "王医师", desc: "普通号 ¥15 · 余号充足" },
      { name: "骨科", doctor: "张主任", desc: "专家号 ¥25 · 余号紧张" },
      { name: "皮肤专科", doctor: "赵医师", desc: "特色门诊 ¥20 · 余号充足" }
    ],
    reports: [],
    bills: [],
    orders: [],
    guideCards: [],
    medicalMessages: [],
    medicalPreview: "暂无就医消息",
    medicalTime: "",
    consultSessions: [],
    notifications: [],
    chatOpen: false,
    chatDoctor: "值班医生",
    chatState: "pending",
    chatStateText: "等待医生接诊",
    chatSendable: false,
    canSubmit: false,
    chatOrderId: "",
    msgUnread: 0,
    consult: { messages: [] },
    triageInput: "",
    triageResult: null,
  
    }
  },

  methods: {

  onLoad(options) {
    const savedUser = wx.getStorageSync("med_user") || null;
    const panel = options && options.panel;
    const wantChat = options && options.chat === "1";
    const chatDoctor = decodeURIComponent((options && options.doctor) || "");
    const currentName = patients.getCurrentName(savedUser);
    patients.setCurrentName(savedUser, currentName);
    this.setData({
      user: savedUser,
      currentPatient: currentName,
      activePanel: panel || this.data.activePanel,
      chatOpen: wantChat,
      chatDoctor: wantChat && chatDoctor ? chatDoctor : this.data.chatDoctor,
      chatSendable: wantChat ? true : this.data.chatSendable,
    }, () => {
      this.refreshProfile();
      this.initConsultMessages();
      this.loadData();
    });
  },

  onShow() {
    if (!this._firstShow) {
      this._firstShow = true;
      return;
    }
    const user = wx.getStorageSync("med_user") || null;
    const name = patients.getCurrentName(user);
    patients.setCurrentName(user, name);
    this.setData({ user, currentPatient: name }, () => this.refreshProfile());
    this.loadData();
    if (this.data.chatOpen && this.data.chatSendable) this.startAcceptPolling();
  },

  onHide() {
    this.stopAcceptPolling();
  },

  refreshProfile() {
    const card = patients.getCurrentCard(this.data.user);
    const user = this.data.user;
    const maskedPhone = this.maskPhone((card && card.phone) || (user && (user.phone || user.masked_phone)) || "");
    const myCards = patients.getProfiles(user).map((item) => Object.assign({}, item, {
      avatarChar: String(item.name || "患").charAt(0),
      maskedIdCard: patients.maskIdCard(item.idCard) || "未填写",
      metaText: this.metaTextOf(item),
      current: !!card && item.cardNo === card.cardNo
    }));
    if (!card) {
      this.setData({
        myCards,
        maskedPhone,
        profileMeta: "",
        patientProfile: {
          name: "",
          cardNo: "",
          relation: "",
          verified: false,
          maskedIdCard: "未绑定",
          avatarChar: "患"
        }
      });
      return;
    }
    const metaText = this.metaTextOf(card);
    this.setData({
      myCards,
      maskedPhone,
      profileMeta: metaText,
      patientProfile: Object.assign({}, card, {
        avatarChar: String(card.name || "患").charAt(0),
        maskedIdCard: patients.maskIdCard(card.idCard) || "未填写"
      })
    });
  },

  maskPhone(phone) {
    const value = String(phone || "").trim();
    if (value.length >= 8) return `${value.slice(0, 3)}****${value.slice(-4)}`;
    return value;
  },

  handleAuthClick() {
    if (this.data.user && this.data.user.token) {
      this.goSettings();
      return;
    }
    this.setData({ showLoginModal: true });
  },

  goSettings() {
    wx.navigateTo({ url: "/pages/mine/settings/settings" });
  },

  openCard(e) {
    const cardNo = e.currentTarget.dataset.cardno;
    if (!cardNo) return;
    wx.navigateTo({ url: `/pages/patient/card/card?cardNo=${encodeURIComponent(cardNo)}` });
  },

  metaTextOf(card) {
    if (!card) return "";
    const age = patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard));
    const gender = patients.genderFromIdCard(card.idCard);
    const genderText = gender === 1 ? "男" : (gender === 2 ? "女" : "");
    const ageText = age ? `${age}岁` : "";
    return [genderText, ageText].filter(Boolean).join(" ");
  },

  openQr(e) {
    const cardNo = e.currentTarget.dataset.cardno;
    const cards = this.data.myCards || [];
    const card = cards.filter((item) => item.cardNo === cardNo)[0] || this.data.patientProfile;
    if (!card) return;
    this.setData({ showQrModal: true, qrCard: card, qrSizeKey: "m" }, () => {
      wx.nextTick(() => this.drawQrCode());
    });
  },

  closeQr() {
    this.setData({ showQrModal: false, qrCard: null });
  },

  noop() {},

  changeQrSize(e) {
    const key = e.currentTarget.dataset.size;
    if (!key || key === this.data.qrSizeKey) return;
    this.setData({ qrSizeKey: key }, () => {
      wx.nextTick(() => this.drawQrCode());
    });
  },

  switchCard(e) {
    const cardNo = e.currentTarget.dataset.cardno;
    if (!cardNo) return;
    const current = patients.getCurrentCard(this.data.user);
    if (current && current.cardNo === cardNo) {
      wx.showToast({ title: "已是当前就诊人", icon: "none" });
      return;
    }
    patients.setCurrentCard(this.data.user, cardNo);
    const card = patients.findByCardNo(this.data.user, cardNo);
    this.setData({ currentPatient: card ? card.name : this.data.currentPatient }, () => {
      this.refreshProfile();
      this.initConsultMessages();
      this.loadData();
      wx.showToast({ title: `已切换为${card ? card.name : "当前就诊人"}`, icon: "none" });
    });
  },

  drawQrCode() {
    const card = this.data.qrCard;
    const cardNo = card && card.cardNo;
    if (!cardNo) return;
    this.paintCanvas("#qrCanvas", (ctx, w, h) => this.paintQr(ctx, w, h, cardNo));
    this.paintCanvas("#barCanvas", (ctx, w, h) => this.paintBarcode(ctx, w, h, cardNo));
  },

  paintCanvas(selector, painter) {
    wx.createSelectorQuery()
      .select(selector)
      .fields({ node: true, size: true })
      .exec((res) => {
        const item = res && res[0];
        if (!item || !item.node) return;
        const canvas = item.node;
        const ctx = canvas.getContext("2d");
        const dpr = (wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 2) || 2;
        const width = item.width;
        const height = item.height;
        canvas.width = width * dpr;
        canvas.height = height * dpr;
        ctx.scale(dpr, dpr);
        ctx.fillStyle = "#ffffff";
        ctx.fillRect(0, 0, width, height);
        painter(ctx, width, height);
      });
  },

  paintQr(ctx, width, height, cardNo) {
    const size = Math.min(width, height);
    const n = 25;
    const cell = size / n;
    let seed = 0;
    for (let i = 0; i < cardNo.length; i++) seed = (seed * 33 + cardNo.charCodeAt(i)) % 2147483647;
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
  },

  paintBarcode(ctx, width, height, cardNo) {
    let seed = 0;
    for (let i = 0; i < cardNo.length; i++) seed = (seed * 31 + cardNo.charCodeAt(i)) % 2147483647;
    const nextRandom = () => {
      seed = (seed * 1103515245 + 12345) % 2147483647;
      return seed / 2147483647;
    };
    const top = height * 0.06;
    const barHeight = height * 0.88;
    let x = 6;
    ctx.fillStyle = "#111827";
    while (x < width - 6) {
      const barWidth = 1 + Math.floor(nextRandom() * 3);
      ctx.fillRect(x, top, barWidth, barHeight);
      x += barWidth + 2 + Math.floor(nextRandom() * 4);
    }
  },

  closeLogin() {
    this.clearSmsTimer();
    this.setData({ showLoginModal: false, codeVisible: false, codeCountdown: 0, smsCode: "", codeInput: "" });
  },

  onUnload() {
    this.stopAcceptPolling();
    this.clearSmsTimer();
  },

  requireLogin() {
    if (!this.data.user || !this.data.user.token) {
      this.setData({ showLoginModal: true });
      return false;
    }
    return true;
  },
  onTriageInput(e) { this.setData({ triageInput: e.detail.value }); },

  quickTriage(e) {
    const sym = e.currentTarget.dataset.sym;
    this.setData({ triageInput: sym }, () => this.submitTriage());
  },

  submitTriage() {
    wx.request({
      url: `${BASE_URL}/api/triage`,
      method: "POST",
      header: {
        "Content-Type": "application/json",
        "token": (this.data.user && this.data.user.token) || ""
      },
      data: { symptom: this.data.triageInput.trim() },
      success: (r) => {
        if (r.data && r.data.code === 200) {
          this.setData({ triageResult: r.data.data });
        } else {
          wx.showToast({ title: (r.data && (r.data.message || r.data.msg)) || "请输入症状", icon: "none" });
        }
      }
    });
  },

  bookFromTriage(e) {
    const dept = e.currentTarget.dataset.dept.replace("全科/", "");
    if (!this.requireLogin()) {
      this._pendingDept = dept;
      return;
    }
    this.navigateToNotice(dept);
  },

  navigateToNotice(dept) {
    wx.navigateTo({
      url: `/pages/reg/notice/notice?dept=${encodeURIComponent(dept)}&patient=${encodeURIComponent(this.data.currentPatient)}`
    });
  },

  goBooking() {
    if (!this.requireLogin()) return;
    if (!patients.getProfiles(this.data.user).length) {
      this.goBindCard();
      return;
    }
    wx.navigateTo({
      url: `/pages/reg/notice/notice?from=booking&patient=${encodeURIComponent(this.data.currentPatient)}`
    });
  },

  goConsult() {
    if (!this.requireLogin()) return;
    if (!patients.getProfiles(this.data.user).length) {
      this.goBindCard();
      return;
    }
    wx.navigateTo({
      url: `/pages/reg/dept/dept?mode=online&patient=${encodeURIComponent(this.data.currentPatient)}`
    });
  },

  goBindCard() {
    wx.navigateTo({ url: "/pages/patient/form/form?mode=bind" });
  },

  goPatientCard() {
    if (!this.data.patientProfile || !this.data.patientProfile.cardNo) {
      this.goBindCard();
      return;
    }
    wx.navigateTo({
      url: `/pages/patient/card/card?cardNo=${encodeURIComponent(this.data.patientProfile.cardNo)}`
    });
  },

  goPatientManage() {
    wx.navigateTo({
      url: `/pages/patient/manage/manage?patient=${encodeURIComponent(this.data.currentPatient)}`
    });
  },

  // 微信认证登录：先获取微信用户信息授权，再取临时凭证换取后端登录态
  loginWechat() {
    wx.showLoading({ title: "微信授权中", mask: true });
    wx.getUserProfile({
      desc: "用于互联网医院实名就诊与挂号",
      success: (profileRes) => {
        const info = (profileRes && profileRes.userInfo) || {};
        this.doWechatLogin(info);
      },
      fail: () => {
        wx.hideLoading();
        wx.showToast({ title: "已取消微信授权", icon: "none" });
      }
    });
  },

  doWechatLogin(info) {
    wx.login({
      success: (loginRes) => {
        wx.request({
          url: `${BASE_URL}/api/login/wechat`,
          method: "POST",
          header: { "Content-Type": "application/json" },
          data: {
            code: loginRes.code || "WX_MINI_MOCK",
            nickname: info.nickName || "微信患者",
            avatar_url: info.avatarUrl || ""
          },
          success: (r) => {
            wx.hideLoading();
            if (r.data && r.data.code === 200) {
              this.applyLogin(Object.assign({}, r.data.data, { login_type: "wechat" }), "微信授权成功");
              return;
            }
            if (r.data && typeof r.data.code !== "undefined") {
              wx.showToast({ title: (r.data.message || r.data.msg) || "微信授权失败", icon: "none" });
              return;
            }
            this.applyLogin(this.makeLocalWechatUser(info), "本地模拟微信授权成功");
          },
          fail: () => {
            wx.hideLoading();
            this.applyLogin(this.makeLocalWechatUser(info), "本地模拟微信授权成功");
          }
        });
      },
      fail: () => {
        wx.hideLoading();
        this.applyLogin(this.makeLocalWechatUser(info), "本地模拟微信授权成功");
      }
    });
  },

  onPhoneInput(e) { this.setData({ phoneInput: String(e.detail.value || "").replace(/\D/g, "").slice(0, 11) }); },
  onCodeInput(e) { this.setData({ codeInput: String(e.detail.value || "").replace(/\D/g, "").slice(0, 6) }); },

  makeLocalCode() {
    return String(Math.floor(100000 + Math.random() * 900000));
  },

  makeLocalUser(phone) {
    return {
      token: `LOCAL-PHONE-${Date.now()}`,
      phone,
      masked_phone: `${phone.slice(0, 3)}****${phone.slice(-4)}`,
      nickname: "手机患者",
      login_type: "phone"
    };
  },

  makeLocalWechatUser(info) {
    const info_ = info || {};
    return {
      token: `LOCAL-WX-${Date.now()}`,
      nickname: info_.nickName || "微信患者",
      avatar_url: info_.avatarUrl || "",
      login_type: "wechat"
    };
  },

  applyLogin(user, tip) {
    wx.setStorageSync("med_user", user);
    const name = patients.getCurrentName(user);
    patients.setCurrentName(user, name);
    this.setData({ user, currentPatient: name, showLoginModal: false }, () => {
      this.refreshProfile();
      this.initConsultMessages();
      this.loadData();
    });
    wx.showToast({ title: tip || "登录成功", icon: "success" });
    if (!patients.getProfiles(user).length) {
      this._pendingDept = null;
      this._pendingChat = false;
      wx.navigateTo({ url: "/pages/patient/form/form?mode=bind" });
      return;
    }
    const dept = this._pendingDept;
    this._pendingDept = null;
    if (dept) {
      this.navigateToNotice(dept);
      return;
    }
    if (this._pendingChat) {
      this._pendingChat = false;
      const activeSession = (this.data.consultSessions || []).find((item) => item.online);
      this.setData({
        activePanel: "msg",
        chatOpen: true,
        chatDoctor: activeSession ? activeSession.name : "值班医生"
      });
      this.loadInitData();
    }
  },

  showSmsCode(phone, code) {
    this._smsPhone = phone;
    this._smsCode = String(code);
    this.setData({ smsCode: String(code), codeVisible: true });
    this.startSmsCountdown(8);
  },

  startSmsCountdown(seconds) {
    this.clearSmsTimer();
    this.setData({ codeCountdown: seconds });
    this._smsTimer = setInterval(() => {
      const left = this.data.codeCountdown - 1;
      if (left <= 0) {
        this.clearSmsTimer();
        this.setData({ codeCountdown: 0, codeVisible: false, smsCode: "" });
      } else {
        this.setData({ codeCountdown: left });
      }
    }, 1000);
  },

  clearSmsTimer() {
    if (this._smsTimer) {
      clearInterval(this._smsTimer);
      this._smsTimer = null;
    }
  },

  sendSmsTip() {
    if (this.data.codeCountdown > 0) return;
    const phone = this.data.phoneInput.trim();
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: "请输入正确的手机号", icon: "none" });
      return;
    }
    wx.request({
      url: `${BASE_URL}/api/msm/send/${phone}`,
      method: "GET",
      success: (r) => {
        const data = r.data && r.data.data;
        if (r.data && r.data.code === 200) {
          this.showSmsCode(phone, data || this.makeLocalCode());
          wx.showToast({ title: "验证码已发送", icon: "none" });
        } else if (r.data && typeof r.data.code !== "undefined") {
          wx.showToast({ title: (r.data.message || r.data.msg) || "验证码发送失败", icon: "none" });
        } else {
          this.showSmsCode(phone, this.makeLocalCode());
          wx.showToast({ title: "短信接口异常，已生成本地验证码", icon: "none" });
        }
      },
      fail: () => {
        this.showSmsCode(phone, this.makeLocalCode());
        wx.showToast({ title: "网络异常，已生成本地验证码", icon: "none" });
      }
    });
  },

  loginPhone() {
    const phone = this.data.phoneInput.trim();
    const smsCode = this.data.codeInput.trim();
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: "请输入正确的手机号", icon: "none" });
      return;
    }
    if (!smsCode) {
      wx.showToast({ title: "请输入短信验证码", icon: "none" });
      return;
    }
    if (this._smsPhone && this._smsPhone !== phone) {
      wx.showToast({ title: "手机号与验证码不匹配", icon: "none" });
      return;
    }
    if (this._smsCode && smsCode !== this._smsCode) {
      wx.showToast({ title: "验证码错误或已失效", icon: "none" });
      return;
    }
    wx.request({
      url: `${BASE_URL}/api/login/phone`,
      method: "POST",
      header: { "Content-Type": "application/json" },
      data: { phone, sms_code: smsCode },
      success: (r) => {
        if (r.data && r.data.code === 200) {
          this.applyLogin(r.data.data, "手机号登录成功");
          return;
        }
        if (r.data && typeof r.data.code !== "undefined") {
          wx.showToast({ title: (r.data.message || r.data.msg) || "登录失败", icon: "none" });
          return;
        }
        this.applyLogin(this.makeLocalUser(phone), "本地模拟登录成功");
      },
      fail: () => {
        this.applyLogin(this.makeLocalUser(phone), "本地模拟登录成功");
      }
    });
  },

  loadData() {
    const header = this.data.user && this.data.user.token ? { token: this.data.user.token } : {};
    wx.request({
      url: `${BASE_URL}/api/init`,
      method: "GET",
      header,
      data: Object.assign({ patient: this.data.currentPatient }, this.patientMeta()),
      success: (res) => {
        if (res.data && res.data.code === 200) {
          const d = res.data.data;
          this._remoteBills = d.bills || [];
          this.setData({
            reports: d.reports || []
          }, () => {
            this.applyOrders(d.orders || []);
            this.applyConsultMessages(d.consult);
          });
        }
      },
      fail: () => {
        this._remoteBills = [];
        this.applyOrders([]);
        this.initConsultMessages();
      }
    });
  },

  mergeLocalOrders(remoteOrders) {
    const patient = this.data.currentPatient;
    const remote = booking.normalizeOrders(remoteOrders || [], patient);
    const local = booking.getLocalOrders().filter((item) => item.patient === patient);
    return booking.mergeOrders(remote, local);
  },

  applyOrders(remoteOrders) {
    booking.expireOnlineOrders();
    const orders = this.mergeLocalOrders(remoteOrders);
    const bills = this.mergeBills(this._remoteBills || []);
    const medicalMessages = this.buildMedicalMessages(orders, bills);
    const first = medicalMessages[0] || null;
    this.setData({
      orders,
      guideCards: this.buildGuideCards(orders),
      medicalMessages,
      medicalPreview: first ? first.desc : "暂无就医消息",
      medicalTime: first ? first.time : "",
      consultSessions: this.buildConsultSessions(orders),
      notifications: this.buildNotifications(orders),
      bills
    }, () => {
      this.syncChatState();
    });
  },

  buildLocalBills() {
    const patient = this.data.currentPatient;
    return booking.getLocalOrders()
      .filter((item) => item.patient === patient)
      .map((item) => {
        const canceled = booking.isCanceled(item);
        const unpaid = booking.isUnpaid(item);
        let status = "已缴费";
        if (canceled) status = "已取消";
        else if (unpaid) status = "待缴费";
        return {
          bill_id: `ORDER-${item.order_id}`,
          order_id: item.order_id,
          title: this.isOnlineOrder(item)
            ? `在线问诊 · ${item.dept || "门诊"} ${item.doctor || ""}`
            : `挂号费 · ${item.dept || "门诊"} ${item.doctor || ""}`,
          dept: item.dept || "门诊",
          time: item.cancel_time || item.time || "",
          pay_time: item.pay_time || "",
          amount: booking.feeOf(item),
          status,
          note: canceled ? (item.cancel_reason || "用户主动取消") : "",
          refunded: String(item.pay_status || "") === "refunded",
          local: true
        };
      });
  },

  mergeBills(remoteBills) {
    const local = this.buildLocalBills();
    const localIds = {};
    local.forEach((item) => { localIds[String(item.order_id)] = true; });
    const localBillIds = {};
    booking.getLocalOrders().forEach((order) => {
      if (order.bill_id) localBillIds[String(order.bill_id)] = true;
    });
    const remote = (remoteBills || [])
      .filter((item) => {
        if (String(item.bill_id || "").indexOf("ORDER-") === 0) return false;
        if (item.order_id && localIds[String(item.order_id)]) return false;
        if (item.bill_id && localBillIds[String(item.bill_id)]) return false;
        return true;
      })
      .map((item) => Object.assign({}, item, {
        status: item.status || (String(item.pay_status || "") === "paid" ? "已缴费" : "待缴费")
      }));
    const rank = { "待缴费": 0, "已缴费": 1, "已取消": 2 };
    return local.concat(remote).sort((a, b) => {
      const ra = rank[a.status] === undefined ? 1 : rank[a.status];
      const rb = rank[b.status] === undefined ? 1 : rank[b.status];
      return ra - rb;
    });
  },

  pad2(n) {
    return n < 10 ? `0${n}` : String(n);
  },

  todayText() {
    const d = new Date();
    return `${d.getFullYear()}-${this.pad2(d.getMonth() + 1)}-${this.pad2(d.getDate())}`;
  },

  weekdayOf(dateText) {
    if (!dateText) return "";
    const d = new Date(String(dateText).replace(/-/g, "/"));
    if (isNaN(d.getTime())) return "";
    return WEEK_NAMES[d.getDay()];
  },

  guideNumber(orderId) {
    const str = String(orderId || "");
    let sum = 0;
    for (let i = 0; i < str.length; i += 1) {
      sum += str.charCodeAt(i);
    }
    return (sum % 40) + 1;
  },

  buildGuideCards(orders) {
    return (orders || [])
      .filter((item) => String(item.status || "").indexOf("取消") < 0)
      .map((item) => {
        const dateText = item.date || this.todayText();
        const timeRange = item.time_range
          || String(item.label || "").replace(/^今天\s*/, "")
          || (item.period === "pm" ? "下午 14:00-17:00" : "上午 08:30-11:30");
        const pending = String(item.status || "").indexOf("已预约") >= 0;
        return {
          order_id: item.order_id,
          patient: item.patient || this.data.currentPatient,
          dept: item.dept || "门诊",
          doctor: item.doctor || "值班医师",
          title: item.title || "",
          fee: booking.feeOf(item),
          paid: String(item.pay_status || "") === "paid" || !booking.isUnpaid(item),
          local: !!item.local,
          dateText,
          weekdayText: item.weekday || this.weekdayOf(dateText),
          timeRange,
          hospital: item.hospital || HOSPITAL_NAME,
          guideNo: item.guide_no || this.guideNumber(item.order_id),
          status: item.status || "已预约",
          visitType: this.isOnlineOrder(item) ? "在线问诊" : "线下门诊",
          pending
        };
      });
  },

  isOnlineOrder(order) {
    if (!order) return false;
    if (String(order.visit_type || "") === "online") return true;
    const text = `${order.title || ""}${order.label || ""}${order.time_range || ""}`;
    return text.indexOf("在线问诊") >= 0 || text.indexOf("图文问诊") >= 0;
  },

  parseOrderStamp(order) {
    if (order && order.created_at) return Number(order.created_at);
    const text = String((order && order.time) || "");
    const matched = text.match(/(\d{1,2})月(\d{1,2})日\s*(\d{1,2}):(\d{2})/);
    if (matched) {
      const now = new Date();
      return new Date(
        now.getFullYear(),
        Number(matched[1]) - 1,
        Number(matched[2]),
        Number(matched[3]),
        Number(matched[4])
      ).getTime();
    }
    return new Date().getTime();
  },

  formatStamp(stamp) {
    const d = new Date(stamp);
    return `${d.getMonth() + 1}月${d.getDate()}日 ${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  parseTextStamp(text) {
    const value = String(text || "");
    const matched = value.match(/(\d{1,2})月(\d{1,2})日\s*(\d{1,2}):(\d{2})/);
    if (matched) {
      const now = new Date();
      return new Date(
        now.getFullYear(),
        Number(matched[1]) - 1,
        Number(matched[2]),
        Number(matched[3]),
        Number(matched[4])
      ).getTime();
    }
    const d = new Date(value.replace(/-/g, "/"));
    return isNaN(d.getTime()) ? null : d.getTime();
  },

  parsePayStamp(order, base) {
    const stamp = this.parseTextStamp(order && order.pay_time);
    return stamp || base;
  },

  todayMorningStamp() {
    const d = new Date();
    return new Date(d.getFullYear(), d.getMonth(), d.getDate(), 7, 30, 0).getTime();
  },

  checkinStampOf(orderId) {
    const value = wx.getStorageSync(`med_checkin_${orderId}`);
    return value ? Number(value) : 0;
  },

  buildMedicalMessages(orders, bills) {
    const events = [];
    (orders || []).forEach((order) => {
      if (booking.isCanceled(order)) {
        const stamp = this.parseOrderStamp(order);
        const refunded = String(order.pay_status || "") === "refunded";
        events.push({
          order_id: order.order_id,
          type: "cancel",
          icon: "退",
          title: refunded ? "退号退费成功" : "订单已取消",
          desc: refunded
            ? `订单 ${order.order_id} 已退号，费用 ¥${order.refund_amount !== undefined ? order.refund_amount : (order.fee || 0)} 原路退回`
            : `订单 ${order.order_id} 已取消（${order.cancel_reason || "用户主动取消"}），号源已释放`,
          stamp
        });
        return;
      }
      const base = this.parseOrderStamp(order);
      const online = this.isOnlineOrder(order);
      const fee = booking.feeOf(order);
      const unpaid = booking.isUnpaid(order);
      const paidStamp = this.parsePayStamp(order, base);
      const dateText = order.date || "";
      const hospital = order.hospital || HOSPITAL_NAME;
      events.push({
        order_id: order.order_id,
        type: "order",
        icon: "单",
        title: "预约挂号订单已生成",
        desc: `${online ? "在线图文问诊" : "门诊挂号"} ${order.dept || "门诊"} · ${order.doctor || "医生"}，挂号费 ¥${fee}，订单号 ${order.order_id}${unpaid ? "，待支付" : ""}`,
        stamp: base
      });
      if (unpaid) return;
      events.push({
        order_id: order.order_id,
        type: "book",
        icon: "✓",
        title: online ? "在线问诊开通通知" : "预约成功通知",
        desc: online
          ? `已成功开通 ${order.dept} · ${order.doctor} 在线图文问诊，医生接诊后可发送消息`
          : `已成功预约 ${order.dept} · ${order.doctor}${dateText ? "，就诊日期 " + dateText : ""}，请按时到院就诊`,
        stamp: paidStamp
      });
      events.push({
        order_id: order.order_id,
        type: "guide",
        icon: "导",
        title: "导诊提醒",
        desc: online
          ? `在线问诊无需到院，请在消息中与 ${order.doctor || "医生"} 保持沟通`
          : `请于就诊当日提前 15 分钟到 ${hospital} 分诊台报到候诊`,
        stamp: paidStamp + 60000
      });
      if (!online && dateText && dateText === this.todayText()) {
        events.push({
          order_id: order.order_id,
          type: "arrive",
          icon: "院",
          title: "就诊提醒",
          desc: `今天 ${dateText} 有就诊安排，请前往 ${order.dept || "门诊"} 就诊，到院后使用就诊二维码或就诊卡签到`,
          stamp: Math.max(paidStamp + 120000, this.todayMorningStamp())
        });
      }
      const checkin = this.checkinStampOf(order.order_id);
      if (checkin) {
        events.push({
          order_id: order.order_id,
          type: "checkin",
          icon: "签",
          title: "签到成功提醒",
          desc: `您已在 ${order.dept || "门诊"} 完成签到，请留意叫号屏，前往 ${order.doctor || "医生"} 诊室就诊`,
          stamp: checkin
        });
      }
    });
    (bills || []).forEach((bill) => {
      if (bill.local) return;
      if (String(bill.status || "") !== "已缴费") return;
      const stamp = this.parseTextStamp(bill.pay_time) || this.parseTextStamp(bill.time) || new Date().getTime();
      const title = bill.title || bill.dept || "本次就诊";
      events.push({
        order_id: bill.order_id || bill.bill_id,
        type: "invoice",
        icon: "票",
        title: "电子发票",
        desc: `「${title}」电子发票已开具，可在就诊人管理中查看下载`,
        stamp
      });
    });
    events.sort((a, b) => b.stamp - a.stamp);
    return events.map((item) => ({
      key: `${item.order_id}-${item.type}`,
      order_id: item.order_id,
      type: item.type,
      icon: item.icon,
      title: item.title,
      desc: item.desc,
      time: this.formatStamp(item.stamp)
    }));
  },

  buildConsultSessions(orders) {
    const msgs = (this.data.consult && this.data.consult.messages) || [];
    const last = msgs.length ? msgs[msgs.length - 1] : null;
    const lastText = last ? (last.sender === "patient" ? `我：${last.text}` : last.text) : "";
    return (orders || [])
      .filter((item) => this.isOnlineOrder(item) && String(item.status || "").indexOf("取消") < 0)
      .map((item) => {
        const unpaid = booking.isUnpaid(item);
        const state = this.resolveChatState(item);
        const chatReady = state === "accepted";
        let statusText = "待接诊";
        if (unpaid) statusText = "待支付";
        else if (chatReady) statusText = "接诊中";
        else if (state === "finished") statusText = "已结束";
        return {
          key: item.order_id,
          order_id: item.order_id,
          name: item.doctor || "接诊医生",
          avatar: String(item.doctor || "医").charAt(0),
          sub: `${item.dept || "门诊"} · 在线图文问诊`,
          time: item.time || "",
          fee: booking.feeOf(item),
          status: statusText,
          online: chatReady,
          unpaid,
          acceptState: state,
          preview: unpaid
            ? "支付后医生将开始接诊"
            : (chatReady
              ? (lastText || `${item.dept || "门诊"} 医生已接诊，可直接发送症状描述`)
              : "已提交问诊，等待医生接诊")
        };
      });
  },

  buildNotifications(orders) {
    return (orders || [])
      .filter((item) => !booking.isCanceled(item) && !booking.isUnpaid(item))
      .map((item) => ({
        notif_id: `N-${item.order_id}`,
        title: `${item.dept} 预约成功提醒`,
        content: `${item.patient} 已预约 ${item.doctor}，就诊时间 ${item.date || ""} ${item.time_range || item.label || ""}`,
        time: item.time || ""
      }));
  },

  switchPanel(e) {
    const panel = e.currentTarget.dataset.panel;
    if (!panel) return;
    const chatOpen = e.currentTarget.dataset.chat === "1";
    if (chatOpen && !this.requireLogin()) {
      this._pendingChat = true;
      this.setData({ activePanel: "msg", chatOpen: false });
      return;
    }
    const activeSession = (this.data.consultSessions || []).find((item) => item.online)
      || (this.data.consultSessions || [])[0];
    this.setData({
      activePanel: panel,
      chatOpen,
      chatDoctor: chatOpen ? (activeSession ? activeSession.name : this.data.chatDoctor) : this.data.chatDoctor,
    }, () => {
      if (chatOpen) {
        const order = this.resolveChatTarget(this.data.chatDoctor);
        if (order) this.applyChatState(order);
      } else {
        this.stopAcceptPolling();
      }
    });
    this.loadInitData();
  },

  goRegList() {
    wx.navigateTo({ url: "/pages/order/reglist/reglist" });
  },

  goBillList() {
    wx.navigateTo({ url: "/pages/order/billlist/billlist" });
  },

  goConsultList() {
    wx.navigateTo({ url: "/pages/order/consultlist/consultlist" });
  },

  goMedicalList() {
    wx.setStorageSync("med_medical_msgs", this.data.medicalMessages || []);
    wx.setStorageSync("med_medical_orders", this.data.orders || []);
    wx.navigateTo({
      url: `/pages/msg/list/list?patient=${encodeURIComponent(this.data.currentPatient)}`
    });
  },

  openSession(e) {
    const index = Number(e.currentTarget.dataset.index);
    const session = this.data.consultSessions[index];
    if (!session) return;
    if (session.unpaid) {
      if (!this.requireLogin()) return;
      wx.showActionSheet({
        itemList: ["去支付", "取消该问诊订单"],
        success: (res) => {
          if (res.tapIndex === 0) {
            this.goPayPage(session.order_id);
            return;
          }
          booking.cancelLocalOrder(session.order_id, { reason: "用户取消在线问诊" });
          wx.showToast({ title: "已取消订单", icon: "success" });
          this.loadData();
        }
      });
      return;
    }
    if (!this.requireLogin()) return;
    const order = (this.data.orders || []).find((item) => item.order_id === session.order_id);
    this.setData({ chatOpen: true, chatDoctor: session.name }, () => {
      this.applyChatState(order || { order_id: session.order_id, visit_type: "online", status: "待接诊" });
    });
  },


  closeChat() {
    this.stopAcceptPolling();
    this.setData({ chatOpen: false });
  },

  loadInitData() {
    const header = { "Content-Type": "application/json" };
    if (this.data.user && this.data.user.token) {
      header.token = this.data.user.token;
    }
    const meta = this.patientMeta();
    const query = [
      `patient=${encodeURIComponent(this.data.currentPatient)}`,
      `gender=${encodeURIComponent(meta.gender)}`,
      `age=${encodeURIComponent(meta.age)}`,
      `phone=${encodeURIComponent(meta.phone)}`
    ].join("&");
    wx.request({
      url: `${BASE_URL}/api/init?${query}`,
      header,
      success: (r) => {
        if (r.data && r.data.code === 200 && r.data.data) {
          const d = r.data.data;
          this._remoteBills = d.bills || [];
          this.setData({
            reports: d.reports || []
          }, () => {
            this.applyOrders(d.orders || []);
            this.applyConsultMessages(d.consult);
          });
        }
      },
      fail: (err) => {
        console.warn("loadInitData fail:", err);
        this.applyOrders(this.data.orders);
        this.initConsultMessages();
      }
    });
  },

  switchPatient() {
    const profiles = patients.getProfiles(this.data.user);
    if (!profiles.length) {
      this.goBindCard();
      return;
    }
    if (profiles.length <= 1) {
      wx.showModal({
        title: "暂无其他就诊人",
        content: "当前账号下只有一张就诊卡，可在「我的 - 就诊人管理」中添加家人就诊卡。",
        confirmText: "去添加",
        success: (res) => {
          if (res.confirm) this.goPatientManage();
        }
      });
      return;
    }
    const current = patients.getCurrentCard(this.data.user);
    const currentIndex = current
      ? profiles.findIndex((item) => item.cardNo === current.cardNo)
      : -1;
    const next = profiles[(currentIndex + 1) % profiles.length];
    if (!next) return;
    patients.setCurrentCard(this.data.user, next.cardNo);
    this.setData({ currentPatient: next.name }, () => {
      this.refreshProfile();
      this.initConsultMessages();
      this.loadData();
    });
  },

  payBill(e) {
    if (!this.requireLogin()) return;
    const orderId = e.currentTarget.dataset.order;
    if (orderId) {
      const order = booking.findLocalOrder(orderId);
      if (order && !booking.isUnpaid(order)) {
        this.goOrderDetail(order);
        return;
      }
      this.goPayPage(orderId);
      return;
    }
    const bill_id = e.currentTarget.dataset.id;
    wx.showActionSheet({
      itemList: ["微信支付", "就诊卡余额支付"],
      success: (res) => {
        const payWay = res.tapIndex === 1 ? "就诊卡余额" : "微信支付";
        this.payRemoteBill(bill_id, payWay);
      }
    });
  },

  payRemoteBill(bill_id, payWay) {
    wx.showLoading({ title: "支付中", mask: true });
    wx.request({
      url: `${BASE_URL}/api/pay`,
      method: "POST",
      header: { "Content-Type": "application/json", token: this.data.user.token },
      data: { bill_id, pay_way: payWay },
      success: (r) => {
        wx.hideLoading();
        if (r.data && r.data.code === 401) { this.requireLogin(); return; }
        if (r.data && r.data.code === 200) {
          wx.showToast({ title: "缴费成功", icon: "success" });
          this.loadData();
          return;
        }
        wx.showModal({
          title: "支付失败",
          content: (r.data && (r.data.message || r.data.msg)) || "支付接口未返回 code=200",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        wx.showModal({
          title: "支付请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端服务可用。`,
          showCancel: false
        });
      }
    });
  },

  goPayPage(orderId) {
    if (!orderId) return;
    wx.navigateTo({
      url: `/pages/reg/pay/pay?order_id=${encodeURIComponent(orderId)}`
    });
  },

  goOrderDetail(order) {
    if (!order) return;
    if (booking.visitTypeOf(order) === "online") {
      wx.navigateTo({
        url: `/pages/order/consultdetail/consultdetail?order_id=${encodeURIComponent(order.order_id)}&patient=${encodeURIComponent(order.patient || "")}`
      });
      return;
    }
    wx.navigateTo({
      url: `/pages/order/regdetail/regdetail?order_id=${encodeURIComponent(order.order_id)}&patient=${encodeURIComponent(order.patient || "")}`
    });
  },

  payLocalOrder(orderId) {
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showToast({ title: "订单不存在", icon: "none" });
      return;
    }
    if (!booking.isUnpaid(order)) {
      this.goOrderDetail(order);
      return;
    }
    if (!order.bill_id) {
      wx.showModal({
        title: "无法支付",
        content: "该订单未在院内系统生成缴费单号，请重新预约后再支付。",
        showCancel: false
      });
      return;
    }
    wx.showLoading({ title: "支付中", mask: true });
    wx.request({
      url: `${BASE_URL}/api/pay`,
      method: "POST",
      timeout: 5000,
      header: { "Content-Type": "application/json", token: this.data.user.token },
      data: {
        bill_id: order.bill_id || order.order_id,
        order_id: order.order_id,
        fee: booking.feeOf(order)
      },
      success: (r) => {
        wx.hideLoading();
        const res = (r && r.data) || {};
        if (res.code === 401) { this.requireLogin(); return; }
        if (res.code === 200) {
          this.finishLocalPay(order.order_id);
          return;
        }
        wx.showModal({
          title: "支付失败",
          content: (res.message || res.msg) || "支付接口未返回 code=200，请检查后端 /api/pay 返回结构。",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        wx.showModal({
          title: "支付请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端服务可用。`,
          showCancel: false
        });
      }
    });
  },

  cancelBill(e) {
    if (!this.requireLogin()) return;
    const orderId = e.currentTarget.dataset.order;
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showToast({ title: "订单不存在", icon: "none" });
      return;
    }
    wx.showModal({
      title: "取消支付",
      content: `确认取消订单 ${order.order_id} 吗？取消后该号源将释放，可重新预约。`,
      confirmText: "确认取消",
      confirmColor: "#e11d48",
      success: (res) => {
        if (!res.confirm) return;
        booking.cancelLocalOrder(order.order_id, { reason: "用户取消支付" });
        wx.showToast({ title: "已取消订单", icon: "success" });
        this.loadData();
      }
    });
  },

  refundOrder(e) {
    if (!this.requireLogin()) return;
    const orderId = e.currentTarget.dataset.order;
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showToast({ title: "该订单由医院系统管理，请到院办理退号", icon: "none" });
      return;
    }
    const fee = booking.feeOf(order);
    wx.showModal({
      title: "退号退费",
      content: `确认取消 ${order.dept || "门诊"} ${order.doctor || ""} 的预约并退回 ¥${fee} 吗？退号后号源释放，费用原路退回。`,
      confirmText: "确认退号",
      confirmColor: "#e11d48",
      success: (res) => {
        if (!res.confirm) return;
        const canceled = booking.cancelLocalOrder(order.order_id, { reason: "用户退号退费" });
        wx.showToast({
          title: canceled && canceled.pay_status === "refunded" ? `已退费 ¥${fee}` : "已退号",
          icon: "success"
        });
        if (booking.visitTypeOf(order) === "online" && this.data.chatDoctor === (order.doctor || "")) {
          this.setData({ chatOpen: false });
        }
        this.loadData();
      }
    });
  },

  finishLocalPay(orderId) {
    const order = booking.findLocalOrder(orderId);
    const online = order && booking.visitTypeOf(order) === "online";
    const updated = booking.updateLocalOrder(orderId, online
      ? { pay_status: "paid", status: "待接诊", consult_status: "pending", pay_time: this.nowTimeText() }
      : { pay_status: "paid", status: "已预约", pay_time: this.nowTimeText() });
    wx.showToast({
      title: online ? "支付成功，等待医生接诊" : "支付成功",
      icon: "success"
    });
    this.loadData();
    this.goOrderDetail(updated || order);
  },

  openOrderChat(order) {
    if (!order || booking.visitTypeOf(order) !== "online") return;
    this.setData({
      activePanel: "msg",
      chatOpen: true,
      chatDoctor: order.doctor || "接诊医生",
    }, () => {
      this.applyChatState(order);
      this.scrollToLastMessage((this.data.consult.messages || []).length);
    });
  },

  chatStateLabel(state) {
    const map = {
      pending: "等待医生接诊",
      accepted: "医生已接诊",
      finished: "问诊已结束",
      unpaid: "待支付",
      canceled: "订单已取消",
      none: "暂无接诊医生"
    };
    return map[state] || "等待医生接诊";
  },

  applyChatState(order) {
    const state = this.resolveChatState(order);
    const sendable = state === "accepted";
    this.setData({
      chatState: state,
      chatStateText: this.chatStateLabel(state),
      chatSendable: sendable,
      canSubmit: sendable && this.data.msgInput.trim().length > 0,
      chatOrderId: order ? order.order_id : ""
    }, () => {
      if (state === "pending" || state === "accepted") this.startAcceptPolling();
      else this.stopAcceptPolling();
    });
  },

  // 接诊状态以院内问诊单为准：后端 /api/init 返回的 consult.status 优先于本地订单
  resolveChatState(order) {
    if (!order) return "none";
    const base = booking.acceptStateOf(order);
    if (base === "unpaid" || base === "canceled" || base === "finished") return base;
    // 后端问诊单状态码优先：0 待接诊、1 问诊中、2 已完成、3 已取消
    const code = this._consultStatusCode;
    if (typeof code === "number" && code >= 0 && this._consultOrderId
      && String(order.order_id) === this._consultOrderId) {
      if (code === 1) return "accepted";
      if (code === 2) return "finished";
      if (code === 3) return "canceled";
      if (code === 0) return "pending";
    }
    const remote = String(this._consultStatus || "");
    if (remote) {
      if (remote.indexOf("问诊中") >= 0 || remote.indexOf("已接诊") >= 0) return "accepted";
      if (remote.indexOf("已完成") >= 0) return "finished";
      if (remote.indexOf("已取消") >= 0) return "canceled";
    }
    // 后端还没有本次订单的问诊单时，说明问诊尚未开始，统一展示待接诊
    if (!this._consultNo) return "pending";
    return base;
  },

  syncChatState() {
    if (!this.data.chatOpen) return;
    const id = this.data.chatOrderId;
    const list = this.data.orders || [];
    const order = list.find((item) => item.order_id === id)
      || this.resolveChatTarget(this.data.chatDoctor);
    if (!order) return;
    const state = this.resolveChatState(order);
    if (state === this.data.chatState && order.order_id === id) return;
    this.applyChatState(order);
  },

  resolveChatTarget(doctorName) {
    const list = (this.data.orders || []).filter((item) => booking.visitTypeOf(item) === "online"
      && !booking.isCanceled(item));
    if (!list.length) return null;
    return list.find((item) => (item.doctor || "") === (doctorName || "")) || list[0];
  },

  startAcceptPolling() {
    this.stopAcceptPolling();
    this._acceptTimer = setInterval(() => {
      if (!this.data.chatOpen) {
        this.stopAcceptPolling();
        return;
      }
      this.refreshAcceptState(true);
    }, 5000);
  },

  stopAcceptPolling() {
    if (this._acceptTimer) {
      clearInterval(this._acceptTimer);
      this._acceptTimer = null;
    }
  },

  refreshAcceptState(silent) {
    const isSilent = silent === true;
    const header = {};
    if (this.data.user && this.data.user.token) header.token = this.data.user.token;
    if (!isSilent) wx.showLoading({ title: "刷新中", mask: true });
    wx.request({
      url: `${BASE_URL}/api/init`,
      method: "GET",
      header,
      data: Object.assign({ patient: this.data.currentPatient }, this.patientMeta()),
      success: (r) => {
        if (!isSilent) wx.hideLoading();
        if (!r.data || r.data.code !== 200 || !r.data.data) {
          if (!isSilent) wx.showToast({ title: "后端暂未返回接诊状态", icon: "none" });
          return;
        }
        const d = r.data.data;
        this._remoteBills = d.bills || [];
        this.setData({ reports: d.reports || [] }, () => {
          this.applyOrders(d.orders || []);
          this.applyConsultMessages(d.consult);
        });
      },
      fail: () => {
        if (!isSilent) {
          wx.hideLoading();
          wx.showToast({ title: "刷新失败，请稍后重试", icon: "none" });
        }
      }
    });
  },

  onInputMsg(e) {
    const value = e.detail.value || "";
    this.setData({
      msgInput: value,
      canSubmit: this.data.chatSendable && value.trim().length > 0
    });
  },

  patientMeta() {
    const name = this.data.currentPatient;
    const card = (name ? patients.findProfile(this.data.user, name) : null)
      || patients.getCurrentCard(this.data.user)
      || this.data.patientProfile
      || {};
    const age = patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard));
    const gender = patients.genderFromIdCard(card.idCard);
    return {
      gender: gender ? String(gender) : "",
      age: age ? String(age) : "",
      phone: String(card.phone || "")
    };
  },

  chooseAndSendImage() {
    if (!this.data.user || !this.data.user.token) {
      this.setData({ showLoginModal: true });
      return;
    }
    if (!this.canSendMessage()) return;
    const fs = wx.getFileSystemManager();
    wx.chooseImage({
      count: 1,
      sizeType: ["compressed"],
      sourceType: ["album", "camera"],
      success: (res) => {
        const filePath = res.tempFilePaths && res.tempFilePaths[0];
        if (!filePath) return;
        fs.readFile({
          filePath,
          encoding: "base64",
          success: (fileRes) => {
            const dataUrl = `data:image/jpeg;base64,${fileRes.data}`;
            const optimistic = this.appendConsultMessage(
              { sender: "patient", type: "image", text: "[图片]", image: dataUrl },
              { ephemeral: true }
            );
            wx.request({
              url: `${BASE_URL}/api/consult/send`,
              method: "POST",
              header: {
                "Content-Type": "application/json",
                "token": this.data.user.token
              },
              data: Object.assign({
                patient: this.data.currentPatient,
                text: "[图片]",
                image: dataUrl
              }, this.patientMeta()),
              success: (r) => {
                if (r.data && r.data.code === 200 && r.data.data) {
                  this.applyConsultMessages(r.data.data);
                  this.ensureMessagePersisted(optimistic);
                  return;
                }
                this.dropConsultMessage(optimistic);
                wx.showToast({
                  title: (r.data && (r.data.message || r.data.msg)) || "图片发送失败",
                  icon: "none"
                });
              },
              fail: () => {
                this.dropConsultMessage(optimistic);
                wx.showToast({ title: "网络异常，图片未发送", icon: "none" });
              }
            });
          },
          fail: () => {
            wx.showToast({ title: "读取图片失败", icon: "none" });
          }
        });
      }
    });
  },

  previewConsultImg(e) {
    const src = e.currentTarget.dataset.src;
    if (!src) return;
    wx.previewImage({
      current: src,
      urls: [src]
    });
  },

  triggerPushNotify(pushMsg) {
    if (!pushMsg) return;
    wx.showToast({
      title: pushMsg.title || "新消息提醒",
      icon: "none",
      duration: 2200
    });
  },

  nowTimeText() {
    const d = new Date();
    return `${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  getLocalConsultMessages(patient) {
    const store = wx.getStorageSync(CONSULT_KEY) || {};
    const list = store[patient];
    if (!Array.isArray(list)) return [];
    return list.filter((item) => {
      return !(item && item.sender === "doctor" && String(item.text || "") === LEGACY_GREETING);
    });
  },

  saveLocalConsultMessages(patient, messages) {
    const store = wx.getStorageSync(CONSULT_KEY) || {};
    store[patient] = messages;
    wx.setStorageSync(CONSULT_KEY, store);
  },

  normalizeConsultMessage(item, index) {
    const image = item.image || "";
    const uid = item.uid || "";
    return {
      uid,
      key: item.key || uid || `c-${index}-${item.sender || "d"}-${item.time || ""}`,
      sender: item.sender === "patient" ? "patient" : "doctor",
      text: item.text || (image ? "[图片]" : ""),
      image,
      type: item.type || (image ? "image" : "text"),
      time: item.time || "",
      pending: !!item.pending
    };
  },

  mergeConsultMessages(local, remote) {
    const merged = [];
    const seen = {};
    const optimistic = [];
    const sameContent = (a, b) => a.sender === b.sender
      && a.text === b.text
      && a.image === b.image
      && (!a.time || !b.time || a.time === b.time);
    const sigOf = (msg) => (msg.uid
      ? `uid:${msg.uid}`
      : `${msg.sender}|${msg.text}|${msg.image}|${msg.time}`);
    const looseOf = (msg) => `${msg.sender}|${msg.text}|${msg.image}`;
    const confirmedContent = {};
    (local || []).forEach((item) => {
      const msg = this.normalizeConsultMessage(item, 0);
      if (String(msg.uid).indexOf("m-") !== 0) confirmedContent[looseOf(msg)] = true;
    });

    (local || []).forEach((item) => {
      const msg = this.normalizeConsultMessage(item, merged.length);
      const isTmp = String(msg.uid).indexOf("tmp-") === 0;
      const isLegacyOptimistic = String(msg.uid).indexOf("m-") === 0;
      if (isLegacyOptimistic && confirmedContent[looseOf(msg)]) return;
      const sig = sigOf(msg);
      if (seen[sig]) return;
      seen[sig] = true;
      if (isTmp) optimistic.push(msg);
      merged.push(msg);
    });

    (remote || []).forEach((item) => {
      const msg = this.normalizeConsultMessage(item, merged.length);
      const sig = sigOf(msg);
      if (seen[sig]) return;
      const pos = optimistic.findIndex((p) => sameContent(p, msg));
      if (pos >= 0) {
        const target = optimistic[pos];
        const index = merged.findIndex((x) => x.uid === target.uid);
        if (index >= 0) {
          merged[index] = Object.assign({}, msg, { key: target.key, pending: false });
          seen[sig] = true;
          optimistic.splice(pos, 1);
          return;
        }
      }
      seen[sig] = true;
      merged.push(msg);
    });

    return merged;
  },

  initConsultMessages() {
    const patient = this.data.currentPatient;
    const local = this.getLocalConsultMessages(patient);
    const messages = this.mergeConsultMessages(local, []);
    this.saveLocalConsultMessages(patient, messages);
    this.renderConsultMessages(messages);
  },

  renderConsultMessages(messages) {
    this.setData({ consult: { messages } }, () => {
      this.setData({ consultSessions: this.buildConsultSessions(this.data.orders) });
      this.scrollToLastMessage(messages.length);
    });
  },

  scrollToLastMessage(total) {
    if (!total) return;
    this.setData({ scrollInto: `msg-${total - 1}` });
  },

  applyConsultMessages(data) {
    const remote = Array.isArray(data)
      ? data
      : (data && Array.isArray(data.messages) ? data.messages : []);
    if (!Array.isArray(data)) {
      this._consultStatus = data && data.status ? String(data.status) : "";
      this._consultNo = data && data.consult_no ? String(data.consult_no) : "";
      this._consultOrderId = data && data.order_id ? String(data.order_id) : "";
      this._consultStatusCode = data && data.status_code !== undefined && data.status_code !== null
        ? Number(data.status_code)
        : -1;
      this.syncRemoteConsultState();
    }
    const patient = this.data.currentPatient;
    const local = this.getLocalConsultMessages(patient);
    const messages = this.mergeConsultMessages(local, remote);
    this.saveLocalConsultMessages(patient, messages);
    this.renderConsultMessages(messages);
  },

  // 医生端接诊后，把后端问诊单状态回写到本地订单，保证挂号详情与首页状态一致
  syncRemoteConsultState() {
    const orderId = this._consultOrderId;
    const code = this._consultStatusCode;
    if (!orderId || typeof code !== "number" || code < 0) return;
    const patchMap = {
      0: { consult_status: "pending", status: "待接诊" },
      1: { consult_status: "accepted", status: "问诊中" },
      2: { consult_status: "finished", status: "问诊已结束" },
      3: { consult_status: "canceled", status: "已取消" }
    };
    const patch = patchMap[code];
    if (!patch) return;
    const local = booking.findLocalOrder(orderId);
    if (!local) return;
    if (String(local.consult_status || "") === patch.consult_status
      && String(local.status || "") === patch.status) return;
    booking.updateLocalOrder(orderId, patch);
    const orders = (this.data.orders || []).map((item) => {
      return item.order_id === orderId ? Object.assign({}, item, patch) : item;
    });
    this.setData({
      orders,
      consultSessions: this.buildConsultSessions(orders)
    }, () => {
      this.syncChatState();
    });
  },

  appendConsultMessage(msg, options) {
    const opt = options || {};
    const patient = this.data.currentPatient;
    const prefix = opt.ephemeral ? "tmp" : "m";
    const entry = Object.assign({
      uid: `${prefix}-${Date.now()}-${Math.floor(Math.random() * 900 + 100)}`,
      time: this.nowTimeText(),
      pending: !!opt.ephemeral
    }, msg);
    if (opt.ephemeral) {
      const current = (this.data.consult && this.data.consult.messages) || [];
      const messages = current.concat([this.normalizeConsultMessage(entry, current.length)]);
      this.renderConsultMessages(messages);
      return entry;
    }
    const local = this.getLocalConsultMessages(patient);
    local.push(entry);
    this.saveLocalConsultMessages(patient, local);
    const messages = this.mergeConsultMessages(local, []);
    this.renderConsultMessages(messages);
    return entry;
  },

  persistFailedMessage(entry) {
    if (!entry) return;
    const patient = this.data.currentPatient;
    const local = this.getLocalConsultMessages(patient);
    if (local.some((item) => item.uid === entry.uid)) return;
    const confirmed = Object.assign({}, entry, {
      uid: String(entry.uid || "").replace("tmp-", "m-"),
      pending: false
    });
    local.push(confirmed);
    this.saveLocalConsultMessages(patient, local);
    const messages = this.mergeConsultMessages(local, []);
    this.renderConsultMessages(messages);
  },

  dropConsultMessage(entry) {
    if (!entry) return;
    const current = (this.data.consult && this.data.consult.messages) || [];
    const messages = current.filter((item) => item.uid !== entry.uid);
    if (messages.length === current.length) return;
    this.renderConsultMessages(messages);
  },

  ensureMessagePersisted(entry) {
    if (!entry) return;
    const msgs = (this.data.consult && this.data.consult.messages) || [];
    const exists = msgs.some((item) => item.sender === entry.sender
      && item.text === entry.text
      && item.image === (entry.image || ""));
    if (!exists) this.persistFailedMessage(entry);
  },

  canSendMessage() {
    const state = this.data.chatState;
    if (state === "accepted") return true;
    if (state === "pending") {
      wx.showToast({ title: "医生接诊后才能发送消息", icon: "none" });
      return false;
    }
    if (state === "finished") {
      wx.showToast({ title: "本次问诊已结束，如需继续请重新预约", icon: "none" });
      return false;
    }
    if (state === "unpaid") {
      wx.showToast({ title: "请先完成支付", icon: "none" });
      return false;
    }
    if (state === "canceled") {
      wx.showToast({ title: "订单已取消，无法发起问诊", icon: "none" });
      return false;
    }
    wx.showToast({ title: "暂无可接诊的医生", icon: "none" });
    return false;
  },

  sendConsult() {
    if (!this.requireLogin()) return;
    if (!this.canSendMessage()) return;
    const text = this.data.msgInput.trim();
    if (!text) return;
    this.setData({ msgInput: "", canSubmit: false });
    const optimistic = this.appendConsultMessage({ sender: "patient", text }, { ephemeral: true });
    wx.request({
      url: `${BASE_URL}/api/consult/send`,
      method: "POST",
      header: { "Content-Type": "application/json", token: this.data.user.token },
      data: Object.assign({
        patient: this.data.currentPatient,
        text,
        order_id: this.data.chatOrderId
      }, this.patientMeta()),
      success: (r) => {
        if (r.data && r.data.code === 401) { this.requireLogin(); return; }
        if (r.data && r.data.code === 200 && r.data.data) {
          this.applyConsultMessages(r.data.data);
          this.ensureMessagePersisted(optimistic);
          return;
        }
        this.dropConsultMessage(optimistic);
        wx.showToast({
          title: (r.data && (r.data.message || r.data.msg)) || "发送失败，请稍后重试",
          icon: "none"
        });
      },
      fail: () => {
        this.dropConsultMessage(optimistic);
        wx.showToast({ title: "网络异常，消息未发送", icon: "none" });
      }
    });
  }
}
}

</script>

<style scoped>
.mp-root {
  background: #f4f7f9;
  font-family: -apple-system, BlinkMacSystemFont, "Helvetica Neue", sans-serif;
  padding-bottom: 70px;
}

.container {
  padding: 12px;
}

.top-bar {
  background: #ffffff;
  color: #0d9488;
  padding: 14px 16px 13px;
  border-radius: 0;
  margin: -12px -12px 10px;
  border-bottom: 0.5px solid #eef1f5;
}

.top-title {
  font-size: 17px;
  font-weight: 700;
}

.top-sub {
  font-size: 11px;
  color: #6b7280;
  margin-top: 4px;
}

.auth-bar {
  margin-top: 8px;
  padding-top: 7px;
  border-top: 0.5px dashed #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.auth-text {
  font-size: 11.5px;
  color: #475569;
}

.auth-btn {
  font-size: 11px;
  color: #fff;
  background: #0f766e;
  padding: 3px 9px;
  border-radius: 10px;
}

.grid-4 {
  display: flex;
  justify-content: space-between;
  background: #fff;
  border-radius: 8px;
  padding: 12px 6px;
  margin-bottom: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.grid-item {
  width: 24%;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.icon-box {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 5px;
}

.c-green { background: #10b981; }
.c-blue { background: #3b82f6; }
.c-orange { background: #f59e0b; }
.c-purple { background: #8b5cf6; }
.c-teal { background: #14b8a6; }
.c-gray { background: #94a3b8; }

.grid-text {
  font-size: 12px;
  color: #334155;
}

.section {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.sec-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 9px;
}

.sec-title-text {
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.sec-sub {
  font-size: 11px;
  color: #94a3b8;
}

.dept-grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px;
}

.dept-card {
  width: 47%;
  background: #f8fafc;
  border: 0.5px solid #e2e8f0;
  border-radius: 7px;
  padding: 10px;
  box-sizing: border-box;
}

.dept-name {
  font-size: 14px;
  font-weight: 700;
  color: #0f766e;
}

.dept-desc {
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}

.report-card {
  border: 0.5px solid #e2e8f0;
  border-radius: 7px;
  padding: 9px;
  margin-bottom: 8px;
  background: #fff;
}

.rpt-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.rpt-title {
  font-size: 13.5px;
  font-weight: 700;
  color: #1e293b;
}

.rpt-meta {
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}

.badge {
  font-size: 10.5px;
  padding: 2px 7px;
  border-radius: 10px;
}

.b-ok {
  background: #dcfce7;
  color: #15803d;
}

.b-none {
  background: #fef3c7;
  color: #b45309;
}

.entry-tip {
  margin: 10px 2px 0;
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.7;
}

.card-wrap {
  margin-top: 4px;
}

.med-card {
  background: linear-gradient(135deg, #0ea5e9, #2563eb);
  border-radius: 10px;
  padding: 13px;
  color: #fff;
  box-shadow: 0 4px 11px rgba(37, 99, 235, 0.24);
}

.med-card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.med-card-title {
  font-size: 13px;
  font-weight: 700;
}

.med-card-hospital {
  font-size: 11px;
  opacity: 0.9;
}

.med-card-body {
  display: flex;
  align-items: center;
  margin-top: 13px;
}

.med-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.24);
  border: 1px solid rgba(255, 255, 255, 0.6);
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 10px;
  flex-shrink: 0;
}

.med-main {
  flex: 1;
  min-width: 0;
}

.med-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.med-name {
  font-size: 17px;
  font-weight: 700;
}

.med-badge {
  font-size: 10px;
  padding: 2px 7px;
  border-radius: 9px;
}

.med-id {
  display: block;
  font-size: 11px;
  opacity: 0.9;
  margin-top: 5px;
}

.med-card-empty {
  margin-top: 13px;
  padding: 5px 0;
}

.med-empty-title {
  display: block;
  font-size: 14px;
  font-weight: 700;
}

.med-empty-sub {
  display: block;
  font-size: 11px;
  opacity: 0.88;
  margin-top: 5px;
}

.med-manage {
  margin-top: 13px;
  text-align: center;
  font-size: 12.5px;
  color: #1d4ed8;
  background: rgba(255, 255, 255, 0.92);
  border-radius: 15px;
  padding: 7px 0;
  font-weight: 600;
}

.slot-row {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.slot-btn {
  flex: 1;
  text-align: center;
  padding: 7px 5px;
  border-radius: 6px;
  border: 0.5px solid #cbd5e1;
  font-size: 11.5px;
  background: #f8fafc;
  color: #1e293b;
}

.slot-active {
  background: #f0fdfa;
  border-color: #0d9488;
  color: #0f766e;
  font-weight: 600;
}

.slot-disabled {
  background: #f1f5f9;
  color: #94a3b8;
  border-color: #e2e8f0;
}

.chat-box {
  height: calc(100vh - 260px);
  min-height: 210px;
  background: #f8fafc;
  border-radius: 6px;
  padding: 8px;
  box-sizing: border-box;
  margin-bottom: 8px;
}

.msg-row {
  display: flex;
  margin-bottom: 7px;
}

.row-doc {
  justify-content: flex-start;
}

.row-pat {
  justify-content: flex-end;
}

.msg {
  max-width: 78%;
  padding: 7px 9px;
  border-radius: 7px;
  font-size: 12.5px;
  line-height: 1.6;
  word-break: break-all;
}

.msg-doc {
  background: #e2e8f0;
  color: #0f172a;
}

.msg-pat {
  background: #0d9488;
  color: #fff;
}

.msg-time {
  font-size: 9.5px;
  opacity: 0.7;
  margin-top: 3px;
}

.chat-input-row {
  display: flex;
  gap: 6px;
  align-items: center;
}

.chat-input {
  flex: 1;
  border: 0.5px solid #cbd5e1;
  border-radius: 6px;
  padding: 7px 9px;
  font-size: 12.5px;
  background: #fff;
}

.bill-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.bill-info {
  flex: 1;
  min-width: 0;
}

.bill-title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}

.bill-meta {
  font-size: 11px;
  color: #64748b;
  margin-top: 3px;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.sym-tag {
  background: #f0fdfa;
  color: #0f766e;
  border: 0.5px solid #0d9488;
  padding: 4px 10px;
  border-radius: 16px;
  font-size: 12px;
}

.triage-box {
  background: #f0fdfa;
  border-color: #99f6e4;
  margin-top: 12px;
}

.conclusion {
  background: #fff;
  padding: 7px;
  border-radius: 5px;
  font-size: 12px;
  color: #334155;
  margin-top: 7px;
}

.bold {
  font-weight: 700;
}

.empty-tip {
  text-align: center;
  color: #94a3b8;
  font-size: 12.5px;
  padding: 18px 0;
}

.btn-primary {
  background: #0d9488;
  color: #fff;
  border-radius: 6px;
  font-size: 13px;
  padding: 7px 12px;
  line-height: 1.4;
}

.btn-sm {
  font-size: 11px;
  padding: 5px 9px;
}

.btn-ghost {
  background: #fff;
  color: #64748b;
  border: 0.5px solid #cbd5e1;
  border-radius: 6px;
  font-size: 13px;
  padding: 7px 12px;
  line-height: 1.4;
}

.btn-danger {
  background: #fff;
  color: #e11d48;
  border: 0.5px solid #fecdd3;
  border-radius: 6px;
  font-size: 13px;
  padding: 7px 12px;
  line-height: 1.4;
}

.bill-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.guide-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
}

.guide-tip {
  font-size: 11px;
  color: #94a3b8;
}

.btn-full {
  width: 100%;
  text-align: center;
}

.tab-bar {
  position: fixed;
  left: 50%;
  right: auto;
  bottom: 0;
  background: #fff;
  border-top: 0.5px solid #eef1f5;
  display: flex;
  justify-content: space-around;
  padding: 7px 0 calc(8px + env(safe-area-inset-bottom));
  box-shadow: 0 -1px 6px rgba(0, 0, 0, 0.04);
  z-index: 20;
 transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  color: #c2c7db;
}

.tab-item.active {
  color: #3fbfa9;
}

.tab-text {
  font-size: 11px;
  line-height: 1.2;
}

.tab-icon {
  width: 23px;
  height: 23px;
  position: relative;
}

.icon-home::before {
  content: "";
  position: absolute;
  left: 50%;
  top: 2px;
  transform: translateX(-50%);
  width: 0;
  height: 0;
  border-left: 10.5px solid transparent;
  border-right: 10.5px solid transparent;
  border-bottom: 8.5px solid currentColor;
}

.icon-home::after {
  content: "";
  position: absolute;
  left: 4.5px;
  bottom: 2px;
  width: 14px;
  height: 9.5px;
  border: 1.5px solid currentColor;
  border-top: none;
  border-radius: 0 0 2px 2px;
  box-sizing: border-box;
}

.icon-guide::before {
  content: "";
  position: absolute;
  left: 4px;
  top: 2.5px;
  width: 15px;
  height: 18px;
  border: 1.5px solid currentColor;
  border-radius: 3px;
  box-sizing: border-box;
}

.icon-guide::after {
  content: "";
  position: absolute;
  left: 7.5px;
  top: 7.5px;
  width: 8px;
  height: 1.5px;
  background: currentColor;
  box-shadow: 0 4.5px 0 currentColor, 0 9px 0 currentColor;
}

.icon-msg::before {
  content: "";
  position: absolute;
  left: 2px;
  top: 3.5px;
  width: 19px;
  height: 13px;
  border: 1.5px solid currentColor;
  border-radius: 5px;
  box-sizing: border-box;
}

.icon-msg::after {
  content: "";
  position: absolute;
  left: 6.5px;
  bottom: 2px;
  width: 0;
  height: 0;
  border-left: 6px solid currentColor;
  border-bottom: 5.5px solid transparent;
}

.icon-mine::before {
  content: "";
  position: absolute;
  left: 50%;
  top: 2px;
  transform: translateX(-50%);
  width: 8.5px;
  height: 8.5px;
  border: 1.5px solid currentColor;
  border-radius: 50%;
  box-sizing: border-box;
}

.icon-mine::after {
  content: "";
  position: absolute;
  left: 3.5px;
  bottom: 2px;
  width: 16px;
  height: 8.5px;
  border: 1.5px solid currentColor;
  border-bottom: none;
  border-radius: 9px 9px 0 0;
  box-sizing: border-box;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 99;
  padding: 16px;
 left: 50%; transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.modal-box {
  width: 100%;
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  box-sizing: border-box;
}

.modal-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  text-align: center;
}

.modal-sub {
  font-size: 11.5px;
  color: #64748b;
  text-align: center;
  margin: 6px 0 12px;
}

.btn-wx {
  background: #16a34a;
  color: #fff;
  border-radius: 6px;
  font-size: 14px;
  margin-bottom: 10px;
}

.wx-hint {
  font-size: 10.5px;
  color: #94a3b8;
  text-align: center;
  margin: -4px 0 9px;
}

.divider {
  text-align: center;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 9px;
}

.form-input {
  border: 0.5px solid #cbd5e1;
  border-radius: 6px;
  padding: 8px;
  font-size: 13px;
  margin-bottom: 8px;
  background: #fff;
  width: 100%;
  box-sizing: border-box;
  outline: none;
}

.form-input::-webkit-outer-spin-button,
.form-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

.form-row {
  display: flex;
  gap: 6px;
  align-items: flex-start;
}

.code-input {
  flex: 1;
  width: auto;
  min-width: 0;
}

.btn-code {
  padding: 8px 10px;
  font-size: 12px;
}

.modal-close {
  text-align: center;
  color: #64748b;
  font-size: 12px;
  margin-top: 10px;
}

/* ===== 面板通用头部 ===== */
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 2px 3px 9px;
}

.panel-title {
  font-size: 17px;
  font-weight: 700;
  color: #1e293b;
}

.panel-sub {
  font-size: 11.5px;
  color: #0f766e;
}
.panel-head-back {
  justify-content: flex-start;
  gap: 6px;
}

.panel-back {
  font-size: 18px;
  color: #1e293b;
  line-height: 1;
  padding: 0 4px;
}

/* ===== 导诊卡片 ===== */
.guide-card {
  background: #fff;
  border-radius: 9px;
  padding: 11px;
  margin-bottom: 10px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.05);
}

.guide-head {
  display: flex;
  align-items: center;
  gap: 6px;
}

.guide-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #e6fffb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.guide-patient {
  flex: 1;
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
}

.guide-type {
  font-size: 10.5px;
  color: #3b82f6;
  background: #eef4ff;
  padding: 2.5px 7px;
  border-radius: 10px;
}

.guide-body {
  margin-top: 8px;
  background: #f6f8fb;
  border-radius: 7px;
  padding: 10px;
}

.guide-date-row {
  display: flex;
  align-items: center;
  gap: 9px;
}

.guide-no {
  width: 46px;
  height: 46px;
  border-radius: 5px;
  border: 1px solid #9fe3d8;
  background: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.guide-no-num {
  font-size: 19px;
  font-weight: 700;
  color: #22c3ae;
  line-height: 1.1;
}

.guide-no-label {
  font-size: 9px;
  color: #94a3b8;
}

.guide-date {
  flex: 1;
  min-width: 0;
}

.guide-date-text {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.guide-time-text {
  display: block;
  font-size: 12px;
  color: #64748b;
  margin-top: 3px;
}

.guide-divider {
  height: 0.5px;
  background: #e2e8f0;
  margin: 9px 0 5px;
}

.guide-row {
  display: flex;
  align-items: center;
  padding: 4px 0;
}

.guide-label {
  width: 44px;
  font-size: 12px;
  color: #94a3b8;
  background: #eef1f6;
  border-radius: 4px;
  text-align: center;
  padding: 2px 0;
  margin-right: 8px;
  flex-shrink: 0;
}

.guide-value {
  flex: 1;
  font-size: 12.5px;
  color: #1e293b;
}

/* ===== 消息：就医消息置顶卡 ===== */
.msg-card {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border-radius: 9px;
  padding: 11px;
  margin-bottom: 9px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.05);
}

.msg-icon {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: linear-gradient(135deg, #34d399, #0d9488);
  color: #fff;
  font-size: 21px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.msg-main {
  flex: 1;
  min-width: 0;
}

.msg-title-row {
  display: flex;
  align-items: center;
  gap: 5px;
}

.msg-title {
  font-size: 14.5px;
  font-weight: 700;
  color: #1e293b;
}

.msg-top-tag {
  font-size: 9.5px;
  color: #3b82f6;
  background: #eef4ff;
  padding: 1.5px 5px;
  border-radius: 4px;
}

.msg-preview {
  display: block;
  font-size: 11.5px;
  color: #94a3b8;
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  flex-shrink: 0;
}

.msg-time {
  font-size: 10.5px;
  color: #94a3b8;
}

.msg-count {
  min-width: 17px;
  height: 17px;
  line-height: 17px;
  text-align: center;
  border-radius: 50%;
  background: #f1f5f9;
  color: #64748b;
  font-size: 9.5px;
}

/* ===== 就医消息明细 ===== */
.medical-list {
  background: #fff;
  border-radius: 9px;
  padding: 4px 11px;
  margin-bottom: 9px;
}

.medical-item {
  display: flex;
  gap: 7px;
  padding: 9px 0;
  border-bottom: 0.5px solid #f1f5f9;
}

.medical-item:last-child {
  border-bottom: none;
}

.medical-icon {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: #f0fdfa;
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.medical-main {
  flex: 1;
  min-width: 0;
}

.medical-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.medical-title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}

.medical-time {
  font-size: 10px;
  color: #94a3b8;
}

.medical-desc {
  display: block;
  font-size: 11px;
  color: #64748b;
  margin-top: 3px;
  line-height: 1.5;
}

/* ===== 在线问诊会话列表 ===== */
.session-title {
  margin: 13px 3px 7px;
}

.chat-session {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border-radius: 9px;
  padding: 10px 11px;
  margin-bottom: 7px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.04);
}

.session-avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: #e2e8f0;
  color: #475569;
  font-size: 14px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.session-avatar.online {
  background: linear-gradient(135deg, #5eead4, #0d9488);
  color: #fff;
}

.session-main {
  flex: 1;
  min-width: 0;
}

.session-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.session-name {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
}

.session-time {
  font-size: 10px;
  color: #94a3b8;
}

.session-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 3px;
}

.session-sub {
  max-width: 70%;
  font-size: 11px;
  color: #94a3b8;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-status {
  font-size: 11px;
  color: #94a3b8;
  flex-shrink: 0;
}

.session-status.st-online {
  color: #0d9488;
}

.session-preview {
  display: block;
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.list-end {
  text-align: center;
  font-size: 11px;
  color: #cbd5e1;
  padding: 10px 0 4px;
}

.img-btn {
  width: 34px;
  height: 34px;
  border-radius: 6px;
  background: #f1f5f9;
  border: 0.5px solid #cbd5e1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.img-btn-disabled {
  opacity: 0.4;
}

.accept-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #ecfdf5;
  border: 0.5px solid #a7f3d0;
  border-radius: 7px;
  padding: 9px 10px;
  margin-bottom: 8px;
}

.accept-tip-warn {
  background: #fef2f2;
  border-color: #fecdd3;
}

.accept-tip-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.accept-tip-title {
  font-size: 12.5px;
  font-weight: 600;
  color: #0f766e;
}

.accept-tip-warn .accept-tip-title {
  color: #be123c;
}

.accept-tip-desc {
  font-size: 11px;
  color: #64748b;
  margin-top: 3px;
}

.chat-img {
  width: 130px;
  height: 130px;
  border-radius: 6px;
  display: block;
}

.push-banner {
  background: #ecfeff;
  border: 0.5px solid #0d9488;
  border-radius: 7px;
  padding: 9px 10px;
  margin-bottom: 10px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.push-main {
  flex: 1;
}

.push-title {
  font-size: 12.5px;
  font-weight: 700;
  color: #0f766e;
}

.push-content {
  font-size: 11.5px;
  color: #1e293b;
  margin-top: 3px;
  line-height: 1.45;
}

.push-close {
  font-size: 13px;
  color: #64748b;
  padding: 2px 4px;
}

.step-bar {
  display: flex;
  gap: 6px;
  margin-bottom: 9px;
}

.step-item {
  flex: 1;
  text-align: center;
  font-size: 11px;
  color: #94a3b8;
  background: #f8fafc;
  border: 0.5px solid #e2e8f0;
  border-radius: 12px;
  padding: 4px 0;
}

.step-item.active {
  background: #0d9488;
  border-color: #0d9488;
  color: #fff;
  font-weight: 600;
}

.hint-line {
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.6;
  margin-top: 5px;
}

.btn-disabled {
  background: #94a3b8;
  color: #fff;
}

.code-hint {
  font-size: 11px;
  color: #0f766e;
  background: #f0fdfa;
  border: 0.5px solid #99f6e4;
  border-radius: 5px;
  padding: 5px 7px;
  margin-bottom: 8px;
}

.code-num {
  font-weight: 700;
  letter-spacing: 1px;
}

/* ===== 个人中心（我的） ===== */
.profile-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 5px 3px 12px;
}

.profile-main {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.profile-avatar {
  width: 54px;
  height: 54px;
  border-radius: 50%;
  background: linear-gradient(135deg, #5eead4, #14b8a6);
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 11px;
  flex-shrink: 0;
}

.profile-info {
  flex: 1;
  min-width: 0;
}

.profile-name {
  display: block;
  font-size: 19px;
  font-weight: 700;
  color: #1e293b;
}

.profile-phone {
  display: block;
  font-size: 13px;
  color: #64748b;
  margin-top: 4px;
}


.mine-section {
  background: #fff;
  border-radius: 8px;
  padding: 12px 13px;
  margin-top: 10px;
}


.mine-card-empty {
  border: 0.5px dashed #cbd5e1;
  border-radius: 7px;
  padding: 15px 10px;
  text-align: center;
  margin-bottom: 8px;
}

.mine-empty-title {
  display: block;
  font-size: 13px;
  color: #334155;
}

.mine-empty-sub {
  display: block;
  font-size: 11px;
  color: #94a3b8;
  margin-top: 4px;
}

.mine-add {
  text-align: center;
  font-size: 12.5px;
  color: #0f766e;
  border: 0.5px dashed #99f6e4;
  border-radius: 7px;
  padding: 10px;
}

/* ===== 就诊卡大卡片 ===== */
.card-big {
  display: flex;
  align-items: center;
  background: linear-gradient(135deg, #3fbfa6, #2fa895);
  border-radius: 10px;
  padding: 14px 13px;
  margin-bottom: 10px;
  box-shadow: 0 5px 12px rgba(45, 190, 165, 0.22);
}


.card-big-main {
  flex: 1;
  min-width: 0;
}

.card-big-title {
  display: flex;
  align-items: baseline;
}

.card-big-name {
  font-size: 20px;
  font-weight: 700;
  color: #ffffff;
}

.card-big-meta {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.88);
  margin-left: 8px;
}

.card-big-current {
  font-size: 10px;
  color: #0f766e;
  background: #ffffff;
  border-radius: 8px;
  padding: 1px 6px;
  margin-left: 7px;
}

.card-big-row {
  display: flex;
  align-items: center;
  margin-top: 11px;
}

.card-switch {
  flex-shrink: 0;
  font-size: 12px;
  color: #ffffff;
  border: 0.5px solid rgba(255, 255, 255, 0.75);
  border-radius: 20px;
  padding: 4px 11px;
}

.card-big-no {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.95);
  margin-left: 9px;
  overflow: hidden;
  white-space: nowrap;
}

.card-big-qr {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-left: 8px;
}

.qr-icon {
  position: relative;
  width: 42px;
  height: 42px;
}

.qr-corner {
  position: absolute;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.95);
  box-sizing: border-box;
}

.qr-corner.tl { top: 0; left: 0; }
.qr-corner.tr { top: 0; right: 0; }
.qr-corner.bl { bottom: 0; left: 0; }

.qr-block {
  position: absolute;
  background: rgba(255, 255, 255, 0.95);
}

.qr-block.b1 { width: 7px; height: 7px; right: 3px; bottom: 3px; }
.qr-block.b2 { width: 6px; height: 6px; right: 14px; bottom: 14px; }

.qr-text {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.95);
  margin-top: 5px;
}

/* ===== 我的订单列表 ===== */
.mine-row {
  display: flex;
  align-items: center;
  padding: 11px 0;
  border-bottom: 0.5px solid #f1f5f9;
}

.mine-row-last {
  border-bottom: none;
}

.mine-row-icon {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 13px;
  font-weight: 700;
}

.mine-row-name {
  flex: 1;
  font-size: 13.5px;
  color: #1e293b;
  margin-left: 10px;
}

.mine-row-arrow {
  font-size: 16px;
  color: #cbd5e1;
}

/* ===== 就诊码弹窗 ===== */
.qr-modal {
  width: 92%;
  background: #ffffff;
  border-radius: 12px;
  padding: 15px 15px 12px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.qr-modal-head {
  position: relative;
  width: 100%;
  text-align: center;
}

.qr-modal-title {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}

.qr-modal-close {
  position: absolute;
  top: 0;
  right: 0;
  font-size: 15px;
  color: #64748b;
  padding: 2px 4px;
}

.qr-bar {
  width: 100%;
  height: 75px;
  margin-top: 10px;
}

.qr-code {
  background: #ffffff;
  margin-top: 8px;
}

.qr-code-l { width: 240px; height: 240px; }
.qr-code-m { width: 190px; height: 190px; }
.qr-code-s { width: 140px; height: 140px; }

.qr-modal-no {
  font-size: 14px;
  color: #334155;
  margin-top: 9px;
}

.qr-size-row {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 11px;
}

.qr-size {
  font-size: 15px;
  color: #94a3b8;
  padding: 3px 20px;
}

.qr-size-on {
  color: #14b8a6;
  font-weight: 700;
}

.card-big-empty {
  justify-content: center;
  background: #ffffff;
  border: 0.5px dashed #99f6e4;
  box-shadow: none;
  padding: 17px 13px;
}

.card-big-empty-text {
  font-size: 13.5px;
  color: #0f766e;
  font-weight: 600;
}

.auth-bar-plain {
  background: #ffffff;
  border-radius: 7px;
  border-top: none;
  margin-top: 0;
  padding: 10px 12px;
  margin-bottom: 10px;
}

/* ===== 问诊会话：整页不滚动，仅消息区内部滚动 ===== */
.msg-panel-chat {
  position: fixed;
  left: 50%;
  right: auto;
  top: 0;
  bottom: calc(60px + env(safe-area-inset-bottom));
  background: #f4f7f9;
  padding: 12px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 15;
 transform: translateX(-50%); width: 100%; max-width: 480px;}

.msg-panel-chat .panel-head {
  flex-shrink: 0;
}

.chat-section {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  margin-bottom: 0;
}

.chat-box-flex {
  flex: 1;
  height: 0;
  min-height: 0;
  margin-bottom: 8px;
}

.chat-input-row {
  flex-shrink: 0;
}

/* ===== 发送按钮：无内容置灰，有内容高亮 ===== */
.btn-send {
  background: #cbd5e1;
  color: #ffffff;
}

.btn-send-on {
  background: #0d9488;
  color: #ffffff;
}
</style>
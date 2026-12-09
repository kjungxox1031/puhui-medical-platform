const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../utils/booking.js");
const patients = require("../../utils/patients.js");

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const CONSULT_KEY = "med_consult_msgs";
const LEGACY_GREETING = "您好，我是值班医生，请描述您的症状、持续时间或不适表现。";

Page({
  data: {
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
    consult: { messages: [] }
  },
  triageInput: "", triageResult: null,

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

  onUnload() {
    this.stopAcceptPolling();
    this.clearSmsTimer();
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

  onPhoneInput(e) { this.setData({ phoneInput: e.detail.value }); },
  onCodeInput(e) { this.setData({ codeInput: e.detail.value }); },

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
    const medicalMessages = this.buildMedicalMessages(orders);
    const first = medicalMessages[0] || null;
    this.setData({
      orders,
      guideCards: this.buildGuideCards(orders),
      medicalMessages,
      medicalPreview: first ? first.desc : "暂无就医消息",
      medicalTime: first ? first.time : "",
      consultSessions: this.buildConsultSessions(orders),
      notifications: this.buildNotifications(orders),
      bills: this.mergeBills(this._remoteBills || [])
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

  buildMedicalMessages(orders) {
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
      const dateText = order.date || this.todayText();
      const hospital = order.hospital || HOSPITAL_NAME;
      events.push({
        order_id: order.order_id,
        type: "pay",
        icon: "¥",
        title: unpaid ? "挂号订单待支付" : "预约挂号支付订单",
        desc: unpaid
          ? `挂号费 ¥${fee} 待支付，可在门诊缴费中完成支付，订单号 ${order.order_id}`
          : `挂号费 ¥${fee} 已支付成功，订单号 ${order.order_id}`,
        stamp: base
      });
      events.push({
        order_id: order.order_id,
        type: "book",
        icon: "✓",
        title: online ? "在线问诊开通通知" : "挂号成功通知",
        desc: online
          ? `已成功开通 ${order.dept} · ${order.doctor} 在线图文问诊，可在消息中直接咨询`
          : `已成功预约 ${order.dept} · ${order.doctor}，请按预约时段就诊`,
        stamp: base + 60000
      });
      events.push({
        order_id: order.order_id,
        type: "guide",
        icon: "导",
        title: "导诊提醒",
        desc: online
          ? `在线问诊无需到院，请在消息中与 ${order.doctor} 保持沟通`
          : `请于就诊当日提前 15 分钟到 ${hospital} 分诊台报到候诊`,
        stamp: base + 120000
      });
      events.push({
        order_id: order.order_id,
        type: "visit",
        icon: "诊",
        title: "就诊提醒",
        desc: online
          ? `${dateText} 在线问诊会话有效，可继续发送检查报告图片`
          : `${dateText} 有就诊安排，请携带身份证或电子就诊卡二维码`,
        stamp: base + 180000
      });
      events.push({
        order_id: order.order_id,
        type: "invoice",
        icon: "票",
        title: "电子发票",
        desc: `本次${online ? "在线问诊" : "挂号"}费电子发票已开具，可在就诊人管理中查看下载`,
        stamp: base + 240000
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
    return (orders || []).map((item) => ({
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
            this.payLocalOrder(session.order_id);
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
      this.payLocalOrder(orderId);
      return;
    }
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

  payLocalOrder(orderId) {
    const order = booking.findLocalOrder(orderId);
    if (!order) {
      wx.showToast({ title: "订单不存在", icon: "none" });
      return;
    }
    if (!booking.isUnpaid(order)) {
      this.openOrderChat(order);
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
    wx.showToast({ title: "支付成功", icon: "success" });
    this.loadData();
    if (order && booking.visitTypeOf(order) === "online") {
      setTimeout(() => this.openOrderChat(updated || order), 600);
    }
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
    const sendable = state === "accepted" || state === "pending";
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
                } else {
                  this.persistFailedMessage(optimistic);
                }
              },
              fail: () => {
                this.persistFailedMessage(optimistic);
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
    }
    const patient = this.data.currentPatient;
    const local = this.getLocalConsultMessages(patient);
    const messages = this.mergeConsultMessages(local, remote);
    this.saveLocalConsultMessages(patient, messages);
    this.renderConsultMessages(messages);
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
    // 院内问诊单在患者首条消息时才创建，因此待接诊阶段也允许发送症状描述
    if (state === "accepted" || state === "pending") return true;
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
        } else {
          this.persistFailedMessage(optimistic);
        }
      },
      fail: () => {
        this.persistFailedMessage(optimistic);
      }
    });
  }
});

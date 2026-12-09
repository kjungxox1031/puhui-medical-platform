const BASE_URL = "http://192.168.5.3:8080";
const HOSCODE = "1000_0";
const booking = require("../../../utils/booking.js");

const HOSPITAL_NAME = "普惠互联网医院";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const formatNow = (d) => `${d.getMonth() + 1}月${d.getDate()}日 ${pad(d.getHours())}:${pad(d.getMinutes())}`;

const formatDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

const DEPT_DOCTORS = {
  "心内科": [
    { doctor: "李主任", title: "主任医师 · 专家号", fee: 25 },
    { doctor: "陈医师", title: "主治医师 · 普通号", fee: 15 }
  ],
  "消化内科": [
    { doctor: "王医师", title: "主治医师 · 普通号", fee: 15 },
    { doctor: "刘医师", title: "副主任医师 · 专家号", fee: 25 }
  ],
  "骨科": [
    { doctor: "张主任", title: "主任医师 · 专家号", fee: 25 },
    { doctor: "周医师", title: "主治医师 · 普通号", fee: 15 }
  ],
  "皮肤专科": [
    { doctor: "赵医师", title: "特色门诊 · 普通号", fee: 20 }
  ]
};

const buildMockSlots = (dept) => {
  const doctors = DEPT_DOCTORS[dept] || [{ doctor: "值班医师", title: "普通号", fee: 15 }];
  return doctors.map((item, index) => {
    return {
      slot_id: `MOCK-${dept}-${index + 1}`,
      doctor: item.doctor,
      title: item.title,
      fee: item.fee,
      online_fee: booking.ONLINE_FEE,
      am_label: "上午 08:30-11:30",
      am_left: index === 0 ? 6 : 12,
      pm_label: "下午 14:00-17:00",
      pm_left: index === 1 ? 0 : 8
    };
  });
};

Page({
  data: {
    dept: "",
    depcode: "",
    mode: "booking",
    patient: "",
    user: null,
    account: "",
    slots: [],
    orders: [],
    duplicateOrder: null,
    onlineDuplicate: null,
    pickedSlot: null,
    onlineCreating: false,
    loading: true,
    usingDemo: false
  },

  onLoad(options) {
    const dept = decodeURIComponent(options.dept || "");
    const depcode = decodeURIComponent(options.depcode || "");
    const mode = options.mode === "online" ? "online" : "booking";
    const autoDoctor = decodeURIComponent(options.doctor || "");
    if (autoDoctor) this._autoDoctor = autoDoctor;
    const patient = decodeURIComponent(options.patient || "") || wx.getStorageSync("med_patient") || "";
    const user = wx.getStorageSync("med_user") || null;
    const account = user ? (user.masked_phone || user.phone || user.nickname || "已实名") : "未登录";
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "预约挂号需要先完成实名登录，请返回首页登录后再选择号源。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
    }
    this.setData({ dept, depcode, mode, patient, user, account });
    this.loadOrders();
    this.loadSlots();
  },

  onShow() {
    if (this._ready) {
      this.loadOrders();
    }
    this._ready = true;
  },

  loadOrders() {
    const header = {};
    if (this.data.user && this.data.user.token) {
      header.token = this.data.user.token;
    }
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header,
      success: (r) => {
        const remote = r.data && r.data.code === 200 && r.data.data ? r.data.data.orders : [];
        this.applyOrders(remote);
      },
      fail: () => {
        this.applyOrders([]);
      }
    });
  },

  applyOrders(remoteOrders) {
    const patient = this.data.patient;
    const remote = booking.normalizeOrders(remoteOrders || [], patient);
    const local = booking.getLocalOrders().filter((item) => item.patient === patient);
    const orders = booking.mergeOrders(remote, local);
    const duplicateOrder = booking.findDuplicate(orders, { patient, dept: this.data.dept, visitType: "offline" });
    const onlineDuplicate = booking.findDuplicate(orders, { patient, dept: this.data.dept, visitType: "online" });
    this.setData({ orders, duplicateOrder, onlineDuplicate });
  },

  autoPickDoctor() {
    const name = this._autoDoctor;
    if (!name) return;
    this._autoDoctor = "";
    const index = (this.data.slots || []).findIndex((item) => item.doctor === name);
    if (index < 0) return;
    if (this.data.mode === "online") {
      this.chooseOnline({ currentTarget: { dataset: { index } } });
      return;
    }
    const item = this.data.slots[index];
    const period = Number(item.am_left) > 0 ? "am" : (Number(item.pm_left) > 0 ? "pm" : "");
    if (!period) return;
    this.setData({
      pickedSlot: {
        slot_id: item.slot_id,
        doctor: item.doctor,
        title: item.title,
        fee: item.fee,
        period,
        label: period === "am" ? `今天 ${item.am_label}` : `今天 ${item.pm_label}`
      }
    });
  },

  loadDeptDoctors() {
    wx.request({
      url: `${BASE_URL}/api/hosp/department/doctors/${HOSCODE}/${this.data.depcode}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          const slots = list.map((item, index) => ({
            slot_id: `${this.data.depcode}-${index + 1}`,
            doctor: item.docname || "值班医师",
            title: `${item.title || "医师"} · ${item.skill || "在线图文问诊"}`,
            fee: Number(item.amount || 0) || booking.ONLINE_FEE,
            online_fee: booking.ONLINE_FEE,
            am_label: "上午 08:30-11:30",
            am_left: 0,
            pm_label: "下午 14:00-17:00",
            pm_left: Number(item.availableNumber || 0)
          }));
          this.setData({ slots, loading: false, usingDemo: false }, () => this.autoPickDoctor());
          return;
        }
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      },
      fail: () => {
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      }
    });
  },

  loadSlots() {
    this.setData({ slots: [], loading: true, usingDemo: false });
    if (this.data.mode === "online" && this.data.depcode) {
      this.loadDeptDoctors();
      return;
    }
    wx.request({
      url: `${BASE_URL}/api/slots?dept=${encodeURIComponent(this.data.dept)}&depcode=${encodeURIComponent(this.data.depcode)}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          const slots = list.map((item) => Object.assign({}, item, { online_fee: booking.ONLINE_FEE }));
          this.setData({ slots, loading: false, usingDemo: false }, () => this.autoPickDoctor());
          return;
        }
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      },
      fail: () => {
        this.setData({ slots: buildMockSlots(this.data.dept), loading: false, usingDemo: true }, () => this.autoPickDoctor());
      }
    });
  },

  chooseSlot(e) {
    if (this.data.duplicateOrder) {
      wx.showToast({ title: "该科室今日已挂号，不可重复预约", icon: "none" });
      return;
    }
    const index = Number(e.currentTarget.dataset.index);
    const period = e.currentTarget.dataset.period;
    const item = this.data.slots[index];
    if (!item) return;
    const left = period === "am" ? Number(item.am_left) : Number(item.pm_left);
    if (left <= 0) {
      wx.showToast({ title: "该时段号源已约满", icon: "none" });
      return;
    }
    const label = period === "am" ? `今天 ${item.am_label}` : `今天 ${item.pm_label}`;
    this.setData({
      pickedSlot: {
        slot_id: item.slot_id,
        doctor: item.doctor,
        title: item.title,
        fee: item.fee,
        period,
        label
      }
    });
  },

  chooseOnline(e) {
    const index = Number(e.currentTarget.dataset.index);
    const item = this.data.slots[index];
    if (!item) return;
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "在线问诊需要先完成实名登录，请返回首页登录后再选择。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (this.data.onlineDuplicate) {
      wx.showToast({ title: "该科室今日已发起在线问诊，不可重复挂号", icon: "none" });
      return;
    }
    wx.showModal({
      title: "选择在线问诊",
      content: `与 ${item.doctor} 进行图文问诊，费用 ¥${booking.ONLINE_FEE}，支付成功后可直接进入会话。`,
      confirmText: "去支付",
      success: (res) => {
        if (res.confirm) {
          this.createOnlineOrder(item);
        }
      }
    });
  },

  createOnlineOrder(item) {
    const user = this.data.user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "在线问诊需要先完成实名登录，请返回首页登录后再选择。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    if (this.data.onlineCreating) return;
    this.setData({ onlineCreating: true });
    wx.showLoading({ title: "提交问诊", mask: true });
    wx.request({
      url: `${BASE_URL}/api/register`,
      method: "POST",
      header: { "Content-Type": "application/json", token: user.token },
      data: {
        patient: this.data.patient,
        dept: this.data.dept,
        doctor: item.doctor,
        slot_id: item.slot_id,
        period: "online",
        fee: booking.ONLINE_FEE,
        visit_type: "online"
      },
      success: (r) => {
        wx.hideLoading();
        const res = (r && r.data) || {};
        if (res.code === 200) {
          this.resolveOnlineBill(item);
          return;
        }
        this.setData({ onlineCreating: false });
        if (res.code === 401) {
          wx.showModal({
            title: "登录已失效",
            content: "请返回首页重新登录后再发起在线问诊。",
            showCancel: false,
            success: () => wx.navigateBack()
          });
          return;
        }
        wx.showModal({
          title: "问诊下单失败",
          content: (res.message || res.msg) || "请稍后重试",
          showCancel: false
        });
      },
      fail: (err) => {
        wx.hideLoading();
        this.setData({ onlineCreating: false });
        wx.showModal({
          title: "问诊请求失败",
          content: `${(err && err.errMsg) || "网络异常"}，请确认后端 /api/register 可用。`,
          showCancel: false
        });
      }
    });
  },

  resolveOnlineBill(item) {
    const user = this.data.user;
    const knownOrderIds = booking.getLocalOrders().map((order) => order.order_id);
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header: { token: user.token },
      success: (r) => {
        const d = r.data && r.data.code === 200 ? r.data.data : null;
        this.finishOnlineOrder(item, booking.pickCreated(d, {
          dept: this.data.dept,
          doctor: item.doctor,
          knownOrderIds
        }));
      },
      fail: () => this.finishOnlineOrder(item, null)
    });
  },

  finishOnlineOrder(item, created) {
    const remote = created || {};
    const now = new Date();
    const order = {
      order_id: remote.order_id || booking.generateOrderId(),
      bill_id: remote.bill_id || "",
      patient: this.data.patient,
      dept: this.data.dept,
      doctor: item.doctor,
      title: "在线图文问诊",
      fee: Number(remote.amount) > 0 ? Number(remote.amount) : booking.ONLINE_FEE,
      slot_id: item.slot_id,
      period: "online",
      label: "在线图文问诊 · 48 小时内回复",
      date: formatDate(now),
      weekday: WEEK_NAMES[now.getDay()],
      time_range: "在线问诊 48 小时内回复",
      hospital: HOSPITAL_NAME,
      status: "待支付",
      pay_status: "unpaid",
      consult_status: "pending",
      visit_type: "online",
      account: this.data.account,
      time: formatNow(now),
      created_at: now.getTime()
    };
    booking.saveLocalOrder(order);
    this.setData({ onlineCreating: false });
    wx.redirectTo({
      url: `/pages/reg/pay/pay?order_id=${encodeURIComponent(order.order_id)}`
    });
  },

  nextStep() {
    if (this.data.duplicateOrder) {
      wx.showToast({ title: "该科室今日已挂号，不可重复预约", icon: "none" });
      return;
    }
    const picked = this.data.pickedSlot;
    if (!picked) {
      wx.showToast({ title: "请先选择上午或下午号源", icon: "none" });
      return;
    }
    wx.navigateTo({
      url: `/pages/reg/confirm/confirm?dept=${encodeURIComponent(this.data.dept)}&patient=${encodeURIComponent(this.data.patient)}&doctor=${encodeURIComponent(picked.doctor)}&title=${encodeURIComponent(picked.title)}&fee=${encodeURIComponent(picked.fee)}&slot_id=${encodeURIComponent(picked.slot_id)}&period=${encodeURIComponent(picked.period)}&label=${encodeURIComponent(picked.label)}`
    });
  },

  backToDepts() {
    wx.navigateBack();
  },

  viewMyOrders() {
    wx.reLaunch({ url: "/pages/index/index?panel=mine" });
  }
});

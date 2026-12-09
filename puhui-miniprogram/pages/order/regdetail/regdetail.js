const BASE_URL = "http://192.168.5.3:8080";
const booking = require("../../../utils/booking.js");
const patients = require("../../../utils/patients.js");

const HOSPITAL_NAME = "普惠互联网医院";
const HOSCODE = "1000_0";
const HOSPITAL_ADDRESS = "北京市东城区帅府园1号";
const HOSPITAL_CACHE_KEY = "med_hospital_info";
const WEEK_NAMES = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];

const pad = (n) => (n < 10 ? "0" + n : String(n));

const periodText = (period) => {
  const value = String(period || "");
  if (value === "am" || value.indexOf("上午") >= 0) return "上午";
  if (value === "pm" || value.indexOf("下午") >= 0) return "下午";
  return "";
};

const weekdayOf = (dateText, fallback) => {
  if (fallback) return fallback;
  const d = new Date(String(dateText || "").replace(/-/g, "/"));
  if (isNaN(d.getTime())) return "";
  return WEEK_NAMES[d.getDay()];
};

const monthDayOf = (dateText) => {
  const matched = String(dateText || "").match(/(\d{4})-(\d{1,2})-(\d{1,2})/);
  if (matched) return Number(matched[2]) + "月" + Number(matched[3]) + "日";
  return String(dateText || "");
};

const dayOf = (dateText) => {
  const matched = String(dateText || "").match(/(\d{4})-(\d{1,2})-(\d{1,2})/);
  if (matched) return matched[3];
  return "--";
};

const guideNumber = (orderId) => {
  const str = String(orderId || "");
  let sum = 0;
  for (let i = 0; i < str.length; i += 1) {
    sum += str.charCodeAt(i);
  }
  return (sum % 40) + 1;
};

Page({
  data: {
    order: null,
    view: null,
    patientView: null,
    hospitalInfo: null
  },

  onLoad(options) {
    const orderId = decodeURIComponent(options.order_id || "");
    const patient = decodeURIComponent(options.patient || "");
    this.applyHospitalCache();
    this.loadHospitalInfo();
    const local = booking.findLocalOrder(orderId);
    if (local) {
      this.applyOrder(local);
      return;
    }
    this.loadRemote(orderId, patient);
  },

  applyHospitalCache() {
    const cached = wx.getStorageSync(HOSPITAL_CACHE_KEY);
    if (cached && cached.address) this.setData({ hospitalInfo: cached });
  },

  loadHospitalInfo() {
    wx.request({
      url: BASE_URL + "/api/hosp/hospital/findHospDetail/" + HOSCODE,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        const hospital = (data && data.hospital) || null;
        if (!hospital) return;
        const info = {
          name: hospital.hosname || "",
          address: hospital.address || "",
          phone: hospital.phone || ""
        };
        if (!info.address) return;
        wx.setStorageSync(HOSPITAL_CACHE_KEY, info);
        this.setData({ hospitalInfo: info });
        if (this.data.order) this.setData({ view: this.buildView(this.data.order) });
      }
    });
  },

  loadRemote(orderId, patient) {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const name = patient || (card ? card.name : "");
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(name),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        const remote = ((data && data.orders) || []).find((item) => item && item.order_id === orderId);
        if (!remote) {
          wx.showToast({ title: "未找到挂号记录", icon: "none" });
          return;
        }
        this.applyOrder(this.normalizeRemote(remote, name));
      },
      fail: () => wx.showToast({ title: "加载失败", icon: "none" })
    });
  },

  normalizeRemote(item, patient) {
    return {
      order_id: item.order_id,
      patient,
      dept: item.dept,
      doctor: item.doctor,
      fee: item.fee,
      status: item.status,
      pay_status: item.pay_status,
      visit_type: item.visit_type,
      date: item.slot_date,
      period: item.period,
      time_range: item.period === "pm" ? "下午" : (item.period === "am" ? "上午" : "")
    };
  },

  applyOrder(order) {
    this.setData({
      order,
      view: this.buildView(order),
      patientView: this.buildPatient(order)
    });
  },

  buildView(order) {
    const canceled = booking.isCanceled(order);
    const unpaid = booking.isUnpaid(order);
    let statusText = "挂号成功";
    let statusSub = "请就诊当日准时前往";
    let statusType = "success";
    if (canceled) {
      statusText = "已取消";
      statusSub = "预约号源已取消";
      statusType = "canceled";
    } else if (unpaid) {
      statusText = "待支付";
      statusSub = "请尽快完成缴费，超时将释放号源";
      statusType = "unpaid";
    }
    const dateText = order.date || order.slot_date || "";
    const timeRange = order.time_range
      || String(order.label || "").replace(/^今天\s*/, "")
      || periodText(order.period);
    const fee = booking.feeOf(order);
    const guideNo = order.guide_no || guideNumber(order.order_id);
    const address = "门诊楼 3 楼 " + (order.dept || "门诊") + " 诊区";
    return {
      statusText,
      statusSub,
      statusType,
      hospital: order.hospital || HOSPITAL_NAME,
      dayNum: dayOf(dateText),
      dateText: [monthDayOf(dateText), weekdayOf(dateText, order.weekday)].filter(Boolean).join(" "),
      timeRange,
      doctor: order.doctor || "值班医师",
      dept: order.dept || "门诊",
      guideNo,
      infoRows: this.buildInfoRows(order, dateText, timeRange, guideNo, fee, address)
    };
  },

  buildInfoRows(order, dateText, timeRange, guideNo, fee, address) {
    const campus = order.campus || "";
    const rows = [];
    if (campus) rows.push({ label: "就诊院区", value: campus });
    rows.push({ label: "就诊科室", value: order.dept || "门诊" });
    rows.push({ label: "医生姓名", value: order.doctor || "值班医师" });
    rows.push({ label: "就诊时间", value: dateText || "--" });
    rows.push({ label: "候诊时段", value: timeRange || "--" });
    rows.push({ label: "诊号", value: String(guideNo) });
    rows.push({ label: "金额", value: fee + " 元" });
    rows.push({ label: "就诊地点", value: address });
    rows.push({ label: "医院地址", value: order.address || (this.data.hospitalInfo && this.data.hospitalInfo.address) || HOSPITAL_ADDRESS, link: true });
    rows.push({ label: "订单编号", value: order.order_id || "--" });
    return rows;
  },

  buildPatient(order) {
    const user = wx.getStorageSync("med_user") || null;
    const name = order.patient || "";
    const card = patients.findProfile(user, name) || null;
    let metaText = "";
    if (card) {
      const age = patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard));
      const gender = patients.genderFromIdCard(card.idCard);
      const genderText = gender === 1 ? "男" : (gender === 2 ? "女" : "");
      metaText = [genderText, age ? age + "岁" : ""].filter(Boolean).join(" ");
    }
    const phone = (card && card.phone) || "";
    const maskedPhone = phone.length >= 11
      ? phone.slice(0, 3) + "****" + phone.slice(phone.length - 4)
      : phone;
    return {
      name: name || "就诊人",
      avatarChar: name ? name.slice(0, 1) : "患",
      metaText,
      maskedPhone,
      cardNo: (card && card.cardNo) || ""
    };
  },

  openCard() {
    const cardNo = (this.data.patientView && this.data.patientView.cardNo) || "";
    if (!cardNo) {
      wx.showToast({ title: "未找到就诊卡", icon: "none" });
      return;
    }
    wx.navigateTo({
      url: "/pages/patient/card/card?cardNo=" + encodeURIComponent(cardNo)
    });
  },

  reorder() {
    const patient = (this.data.order && this.data.order.patient) || "";
    wx.navigateTo({
      url: "/pages/reg/notice/notice?from=booking&patient=" + encodeURIComponent(patient)
    });
  },

  goPay() {
    const order = this.data.order;
    if (!order) return;
    if (!booking.findLocalOrder(order.order_id)) {
      wx.reLaunch({ url: "/pages/index/index?panel=pay" });
      return;
    }
    wx.navigateTo({
      url: "/pages/reg/pay/pay?order_id=" + encodeURIComponent(order.order_id)
    });
  },

  cancelOrder() {
    const order = this.data.order;
    if (!order) return;
    wx.showModal({
      title: "取消预约",
      content: "确认取消该预约吗？取消后号源释放。",
      success: (res) => {
        if (!res.confirm) return;
        let updated = booking.cancelLocalOrder(order.order_id, { reason: "用户主动取消" });
        if (!updated) {
          const now = new Date();
          const stamp = (now.getMonth() + 1) + "月" + now.getDate() + "日 " + pad(now.getHours()) + ":" + pad(now.getMinutes());
          updated = Object.assign({}, order, {
            status: "已取消",
            cancel_time: stamp,
            cancel_reason: "用户主动取消",
            pay_status: String(order.pay_status || "") === "paid" ? "refunded" : "closed"
          });
          booking.saveLocalOrder(updated);
        }
        const next = updated || order;
        wx.showToast({ title: "已取消预约", icon: "none" });
        this.setData({
          order: next,
          view: this.buildView(next)
        });
      }
    });
  }
});
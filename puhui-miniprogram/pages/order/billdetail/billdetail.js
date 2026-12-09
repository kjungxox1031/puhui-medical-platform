const BASE_URL = "http://192.168.5.3:8080";
const patients = require("../../../utils/patients.js");

const HOSPITAL_NAME = "普惠互联网医院";

const pad = (n) => (n < 10 ? "0" + n : String(n));

const digitsOf = (text) => String(text || "").replace(/[^0-9]/g, "");

const rxTypeOf = (bill) => {
  const title = String((bill && bill.title) || "");
  if (title.indexOf("挂号") >= 0) return { tag: "挂", name: "挂号费" };
  if (title.indexOf("问诊") >= 0) return { tag: "问", name: "在线问诊" };
  if (title.indexOf("检查") >= 0) return { tag: "检", name: "检查费" };
  if (title.indexOf("检验") >= 0) return { tag: "验", name: "检验费" };
  return { tag: "西", name: "西药处方" };
};

const rxNoOf = (bill) => {
  const digits = digitsOf(bill && bill.bill_id);
  if (digits.length >= 3) return digits.slice(-3);
  return String((bill && bill.bill_id) || "--");
};

const paySerialOf = (bill) => {
  const idDigits = digitsOf(bill && bill.bill_id).padStart(6, "0").slice(-6);
  const timeDigits = digitsOf((bill && (bill.pay_time || bill.time)) || "").padEnd(14, "0").slice(0, 14);
  return "01" + idDigits + timeDigits + idDigits.slice(0, 4);
};

const statusTextOf = (bill) => {
  const status = String((bill && bill.status) || "");
  if (status === "已缴费" || status === "paid" || status === "已支付") return "已支付-已确认";
  if (status === "待缴费" || status === "unpaid") return "待支付";
  if (status.indexOf("退") >= 0) return "已退款";
  return status || "已支付-已确认";
};

Page({
  data: {
    detail: null,
    expanded: false
  },

  onLoad(options) {
    this._billId = decodeURIComponent(options.bill_id || "");
    this._patient = decodeURIComponent(options.patient || "");
    this.loadBill();
  },

  loadBill() {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const patient = this._patient || (card ? card.name : "");
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(patient),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        const bills = (data && data.bills) || [];
        const orders = (data && data.orders) || [];
        const bill = bills.find((item) => item && String(item.bill_id) === this._billId) || null;
        if (!bill) {
          wx.showToast({ title: "未找到缴费记录", icon: "none" });
          return;
        }
        this.applyBill(bill, orders, patient);
      },
      fail: () => wx.showToast({ title: "加载失败", icon: "none" })
    });
  },

  applyBill(bill, orders, patient) {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const rx = rxTypeOf(bill);
    const doctor = (orders || []).find((item) => item && item.dept === bill.dept && item.doctor);
    const gender = card ? patients.genderFromIdCard(card.idCard) : 0;
    const age = card ? patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard)) : 0;
    const genderText = gender === 1 ? "男" : (gender === 2 ? "女" : "");
    const amount = Number(bill.amount || 0);
    const detail = {
      patient: bill.patient || patient || "就诊人",
      avatarChar: (bill.patient || patient || "患").slice(0, 1),
      regNo: (card && card.cardNo) || "--",
      hospital: bill.hospital || HOSPITAL_NAME,
      rxNo: rxNoOf(bill),
      rxTag: rx.tag,
      rxTitle: rx.name,
      itemName: bill.title || rx.name,
      amount: amount.toFixed(2),
      qty: "1.0",
      moreRows: [
        { label: "就诊医院", value: bill.hospital || HOSPITAL_NAME },
        { label: "就诊科室", value: bill.dept || "门诊" },
        { label: "开单医生", value: (doctor && doctor.doctor) || "门诊医生" },
        { label: "性别年龄", value: [genderText, age ? age + "岁" : ""].filter(Boolean).join(" ") || "--" },
        { label: "手机号码", value: (card && card.phone) || "--" },
        { label: "证件号码", value: (card && card.idCard) || "--" }
      ],
      orderRows: [
        { label: "订单编号", value: String(bill.bill_id || "--") },
        { label: "支付时间", value: String(bill.pay_time || bill.time || "--") },
        { label: "支付流水号", value: paySerialOf(bill) },
        { label: "订单状态", value: statusTextOf(bill) }
      ]
    };
    this.setData({ detail });
  },

  toggleMore() {
    this.setData({ expanded: !this.data.expanded });
  }
});
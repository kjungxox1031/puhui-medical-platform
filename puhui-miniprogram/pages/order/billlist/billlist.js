const BASE_URL = "http://192.168.5.3:8080";
const patients = require("../../../utils/patients.js");

const HOSPITAL_NAME = "普惠互联网医院";

const doctorOfDept = (orders, dept) => {
  const matched = (orders || []).find((item) => item && item.dept === dept && item.doctor);
  return matched ? matched.doctor : "";
};

Page({
  data: {
    list: []
  },

  onLoad() {
    this.loadBills();
  },

  onShow() {
    if (this._loaded) this.loadBills();
  },

  loadBills() {
    const user = wx.getStorageSync("med_user") || null;
    const card = patients.getCurrentCard(user);
    const patient = card ? card.name : "";
    this._patient = patient;
    const header = {};
    if (user && user.token) header.token = user.token;
    wx.request({
      url: BASE_URL + "/api/init?patient=" + encodeURIComponent(patient),
      header,
      success: (res) => {
        const data = res.data && res.data.code === 200 ? res.data.data : null;
        this.apply((data && data.bills) || [], (data && data.orders) || []);
      },
      fail: () => this.apply([], [])
    });
  },

  apply(bills, orders) {
    const list = (bills || [])
      .filter((bill) => bill && bill.bill_id)
      .map((bill) => ({
        key: String(bill.bill_id),
        title: "门诊缴费",
        patient: bill.patient || this._patient || "",
        hospital: bill.hospital || HOSPITAL_NAME,
        dept: bill.dept || "门诊",
        doctor: bill.doctor || doctorOfDept(orders, bill.dept) || "门诊医生",
        dateText: bill.time || ""
      }))
      .sort((a, b) => String(b.dateText || "").localeCompare(String(a.dateText || "")));

    this._loaded = true;
    this.setData({ list });
  },

  openBill(e) {
    const key = e.currentTarget.dataset.key || "";
    if (!key) return;
    const item = (this.data.list || []).find((row) => row.key === key) || {};
    wx.navigateTo({
      url: "/pages/order/billdetail/billdetail?bill_id=" + encodeURIComponent(key)
        + "&patient=" + encodeURIComponent(item.patient || this._patient || "")
    });
  },

  goPay() {
    wx.reLaunch({ url: "/pages/index/index?panel=pay" });
  }
});
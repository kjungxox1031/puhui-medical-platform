const TYPE_LABEL = {
  pay: "支付订单",
  book: "挂号通知",
  guide: "导诊提醒",
  visit: "就诊提醒",
  invoice: "电子发票",
  cancel: "退号通知"
};

Page({
  data: {
    title: "",
    desc: "",
    time: "",
    typeLabel: ""
  },

  onLoad(options) {
    const type = decodeURIComponent(options.type || "");
    this.setData({
      title: decodeURIComponent(options.title || ""),
      desc: decodeURIComponent(options.desc || ""),
      time: decodeURIComponent(options.time || ""),
      typeLabel: TYPE_LABEL[type] || "就医消息"
    });
  }
});
const patients = require("../../../utils/patients.js");

const emptyForm = () => ({
  name: "",
  idType: "身份证",
  idCard: "",
  birthday: "",
  nation: "汉族",
  relation: "本人",
  marital: "未婚",
  phone: "",
  occupation: "职员",
  region: "",
  address: "",
  company: ""
});

const indexOfValue = (list, value) => {
  const index = list.indexOf(value);
  return index < 0 ? 0 : index;
};

Page({
  data: {
    isEdit: false,
    cardNo: "",
    form: emptyForm(),
    maskedIdCard: "",
    regionArray: [],
    idTypes: patients.ID_TYPES,
    relations: patients.RELATIONS,
    maritals: patients.MARITALS,
    occupations: patients.OCCUPATIONS,
    nations: patients.NATIONS,
    pickers: {
      idType: 0,
      nation: 0,
      relation: 0,
      marital: 0,
      occupation: 0
    }
  },

  onLoad(options) {
    const user = wx.getStorageSync("med_user") || null;
    this._user = user;
    const mode = (options && options.mode) === "edit" ? "edit" : "bind";
    const cardNo = (options && options.cardNo) || "";
    wx.setNavigationBarTitle({ title: mode === "edit" ? "修改资料" : "绑定就诊卡" });
    if (mode === "edit") {
      const card = patients.findByCardNo(user, cardNo) || patients.getCurrentCard(user);
      if (!card) {
        wx.showToast({ title: "就诊卡不存在", icon: "none" });
        setTimeout(() => wx.navigateBack(), 800);
        return;
      }
      this.setData({
        isEdit: true,
        cardNo: card.cardNo,
        maskedIdCard: patients.maskIdCard(card.idCard),
        form: {
          name: card.name,
          idType: card.idType,
          idCard: card.idCard,
          birthday: card.birthday,
          nation: card.nation,
          relation: card.relation,
          marital: card.marital,
          phone: card.phone,
          occupation: card.occupation,
          region: card.region,
          address: card.address,
          company: card.company
        },
        pickers: {
          idType: indexOfValue(patients.ID_TYPES, card.idType),
          nation: indexOfValue(patients.NATIONS, card.nation),
          relation: indexOfValue(patients.RELATIONS, card.relation),
          marital: indexOfValue(patients.MARITALS, card.marital),
          occupation: indexOfValue(patients.OCCUPATIONS, card.occupation)
        }
      });
      return;
    }
    const form = emptyForm();
    form.phone = (user && user.phone) || "";
    this.setData({ form });
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field;
    if (!field) return;
    const value = e.detail.value;
    this.setData({ [`form.${field}`]: value });
    if (field === "idCard") {
      this.setData({ "form.birthday": patients.birthdayFromIdCard(value) });
    }
  },

  onRegionChange(e) {
    const value = e.detail.value || [];
    const region = value.filter((item) => !!item).join("");
    this.setData({ regionArray: value, "form.region": region });
  },

  onPick(e) {
    const field = e.currentTarget.dataset.field;
    const listName = e.currentTarget.dataset.list;
    if (!field || !listName) return;
    const index = Number(e.detail.value);
    const value = this.data[listName][index];
    this.setData({
      [`form.${field}`]: value,
      [`pickers.${field}`]: index
    });
  },

  validate(form) {
    const name = String(form.name || "").trim();
    const idCard = String(form.idCard || "").trim();
    const phone = String(form.phone || "").trim();
    if (!name) {
      wx.showToast({ title: "请填写姓名", icon: "none" });
      return null;
    }
    if (!idCard) {
      wx.showToast({ title: "请填写证件号码", icon: "none" });
      return null;
    }
    if (form.idType === "身份证" && !/^[0-9]{17}[0-9Xx]$/.test(idCard)) {
      wx.showToast({ title: "请填写正确的身份证号码", icon: "none" });
      return null;
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: "请填写正确的联系电话", icon: "none" });
      return null;
    }
    const region = String(form.region || "").trim();
    const address = String(form.address || "").trim();
    if (!region) {
      wx.showToast({ title: "请选择所在地区", icon: "none" });
      return null;
    }
    if (!address) {
      wx.showToast({ title: "请填写详细地址", icon: "none" });
      return null;
    }
    return { name, idCard, phone };
  },

  submit() {
    const user = this._user;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "绑定就诊卡需要先登录账号，请返回首页登录后再绑定。",
        showCancel: false,
        confirmText: "返回首页",
        success: () => wx.navigateBack()
      });
      return;
    }
    const form = this.data.form;

    if (this.data.isEdit) {
      const phone = String(form.phone || "").trim();
      if (!/^1[3-9]\d{9}$/.test(phone)) {
        wx.showToast({ title: "请填写正确的联系电话", icon: "none" });
        return;
      }
      const region = String(form.region || "").trim();
      const address = String(form.address || "").trim();
      if (!region) {
        wx.showToast({ title: "请选择所在地区", icon: "none" });
        return;
      }
      if (!address) {
        wx.showToast({ title: "请填写详细地址", icon: "none" });
        return;
      }
      const updated = patients.updateProfile(user, this.data.cardNo, {
        relation: form.relation,
        marital: form.marital,
        phone,
        occupation: form.occupation,
        region: String(form.region || "").trim(),
        address: String(form.address || "").trim(),
        company: String(form.company || "").trim()
      });
      if (!updated) {
        wx.showToast({ title: "就诊卡不存在", icon: "none" });
        return;
      }
      wx.showToast({ title: "资料已修改", icon: "success" });
      setTimeout(() => wx.navigateBack(), 800);
      return;
    }

    const base = this.validate(form);
    if (!base) return;

    const list = patients.getProfiles(user);
    if (list.length >= 5) {
      wx.showToast({ title: "最多绑定 5 张就诊卡", icon: "none" });
      return;
    }
    const existed = list.find((item) => item.idCard === base.idCard);
    if (existed) {
      wx.showToast({ title: "该证件号码已绑定就诊卡", icon: "none" });
      return;
    }
    const card = patients.addProfile(user, {
      name: base.name,
      idType: form.idType,
      idCard: base.idCard,
      birthday: form.birthday || patients.birthdayFromIdCard(base.idCard),
      nation: form.nation,
      relation: form.relation,
      marital: form.marital,
      phone: base.phone,
      occupation: form.occupation,
      region: String(form.region || "").trim(),
      address: String(form.address || "").trim(),
      company: String(form.company || "").trim(),
      verified: true
    });
    patients.setCurrentCard(user, card.cardNo);
    wx.showToast({ title: "就诊卡绑定成功", icon: "success" });
    setTimeout(() => wx.navigateBack(), 800);
  }
});

<template>
  <div class="mp-root">
<div class="page">
<div class="card">
<div class="card-head">
<span class="card-title">基础信息</span>
<div class="card-warn">
<span class="warn-icon">!</span>
<span class="warn-text">提交后不能修改</span>
</div>
</div>
<div class="row" v-if="!isEdit">
<span class="row-label">姓名<span class="req">*</span></span>
<input class="row-input" :value="form.name" data-field="name" @input="mpEvent('onInput', $event)" placeholder="请输入真实姓名" />
</div>
<div class="row" v-else>
<span class="row-label">姓名</span>
<span class="row-value muted">{{form.name}}</span>
</div>
<mp-picker v-if="!isEdit" mode="selector" :range="idTypes" :value="pickers.idType" field="idType" list="idTypes" @change="onPick">
<div class="row">
<span class="row-label">证件类型</span>
<div class="row-right">
<span class="row-value">{{form.idType}}</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<div class="row" v-else>
<span class="row-label">证件类型</span>
<span class="row-value muted">{{form.idType}}</span>
</div>
<div class="row" v-if="!isEdit">
<span class="row-label">证件号码<span class="req">*</span></span>
<input class="row-input" :value="form.idCard" data-field="idCard" @input="mpEvent('onInput', $event)" placeholder="请输入证件号码" />
</div>
<div class="row" v-else>
<span class="row-label">证件号码</span>
<span class="row-value muted">{{maskedIdCard || '未填写'}}</span>
</div>
<div class="row">
<span class="row-label">出生日期</span>
<span class="row-value muted">{{form.birthday || (isEdit ? '未填写' : '填写证件号码后自动生成')}}</span>
</div>
<mp-picker v-if="!isEdit" mode="selector" :range="nations" :value="pickers.nation" field="nation" list="nations" @change="onPick">
<div class="row last">
<span class="row-label">民族</span>
<div class="row-right">
<span class="row-value">{{form.nation}}</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<div class="row last" v-else>
<span class="row-label">民族</span>
<span class="row-value muted">{{form.nation}}</span>
</div>
</div>
<div class="card">
<div class="card-head">
<span class="card-title">其他信息</span>
</div>
<mp-picker mode="selector" :range="relations" :value="pickers.relation" field="relation" list="relations" @change="onPick">
<div class="row">
<span class="row-label">关系</span>
<div class="row-right">
<span class="row-value">{{form.relation}}</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<mp-picker mode="selector" :range="maritals" :value="pickers.marital" field="marital" list="maritals" @change="onPick">
<div class="row">
<span class="row-label">婚姻状态</span>
<div class="row-right">
<span class="row-value">{{form.marital}}</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<div class="row">
<span class="row-label">联系电话<span class="req">*</span></span>
<input class="row-input" type="tel" inputmode="numeric" maxlength="11" :value="form.phone" data-field="phone" @input="mpEvent('onInput', $event)" placeholder="请输入联系电话" />
</div>
<mp-picker mode="selector" :range="occupations" :value="pickers.occupation" field="occupation" list="occupations" @change="onPick">
<div class="row">
<span class="row-label">职业</span>
<div class="row-right">
<span class="row-value">{{form.occupation}}</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<mp-picker mode="region" :value="regionArray" @change="onRegionChange">
<div class="row">
<span class="row-label">所在地区<span class="req">*</span></span>
<div class="row-right">
<span class="row-value" v-if="form.region">{{form.region}}</span>
<span class="row-value muted" v-else>请选择省-市-区-街道</span>
<span class="row-arrow">›</span>
</div>
</div>
</mp-picker>
<div class="row">
<span class="row-label">详细地址<span class="req">*</span></span>
<input class="row-input" :value="form.address" data-field="address" @input="mpEvent('onInput', $event)" placeholder="请输入详细地址（必填）" />
</div>
<div class="row last">
<span class="row-label">工作单位</span>
<input class="row-input" :value="form.company" data-field="company" @input="mpEvent('onInput', $event)" placeholder="请输入工作单位" />
</div>
</div>
<div class="footer-space"></div>
<div class="submit-bar">
<div class="submit-btn" @click="submit">提交</div>
</div>
</div>
  </div>
</template>

<script>
import patients from '~/utils/patients.js'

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

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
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
  
    }
  },

  methods: {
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
        regionArray: card.region ? [card.region] : [],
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
    const value = field === "phone"
      ? String(e.detail.value || "").replace(/\D/g, "").slice(0, 11)
      : e.detail.value;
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

.card {
  background: #fff;
  border-radius: 12px;
  padding: 4px 14px 0;
  margin-bottom: 12px;
}

.card-head {
  display: flex;
  align-items: center;
  padding: 12px 0 9px;
  border-bottom: 0.5px solid #eef2f6;
}

.card-title {
  font-size: 16px;
  font-weight: 700;
  color: #111827;
}

.card-warn {
  display: flex;
  align-items: center;
  margin-left: 8px;
}

.warn-icon {
  width: 14px;
  height: 14px;
  line-height: 14px;
  text-align: center;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  background: #f59e0b;
  border-radius: 50%;
  margin-right: 4px;
}

.warn-text {
  font-size: 12px;
  color: #f59e0b;
}

.row {
  display: flex;
  align-items: center;
  min-height: 52px;
  border-bottom: 0.5px solid #eef2f6;
}

.row.last {
  border-bottom: none;
}

.row-label {
  width: 80px;
  flex-shrink: 0;
  font-size: 14px;
  color: #4b5563;
}

.row-input {
  flex: 1;
  font-size: 14px;
  color: #111827;
  text-align: right;
}

.ph {
  color: #cbd5e1;
  font-size: 13px;
}

.row-right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.row-value {
  font-size: 14px;
  color: #111827;
  text-align: right;
  word-break: break-all;
}

.row-value.muted {
  color: #9ca3af;
}

.row-arrow {
  font-size: 15px;
  color: #cbd5e1;
  margin-left: 5px;
}

.footer-space {
  height: 10px;
}

.submit-bar {
  position: fixed;
  left: 50%;
  right: auto;
  bottom: 0;
  padding: 10px 16px 20px;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(15, 23, 42, 0.06);
 transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.submit-btn {
  height: 46px;
  line-height: 46px;
  text-align: center;
  font-size: 16px;
  color: #fff;
  background: #0d9488;
  border-radius: 23px;
}
.req {
  color: #ef4444;
  font-size: 13px;
  margin-left: 2px;
}
</style>
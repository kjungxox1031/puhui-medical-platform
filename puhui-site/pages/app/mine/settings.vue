<template>
  <div class="mp-root">
<div class="page">
<div class="group">
<div class="row">
<span class="label">登录方式</span>
<span class="value">{{accountText}}</span>
</div>
<div class="row">
<span class="label">绑定手机号</span>
<span class="value">{{phoneText}}</span>
</div>
<div class="row last">
<span class="label">已绑定就诊卡</span>
<span class="value">{{cardCount}} 张</span>
</div>
</div>
<div class="group">
<div class="row last" @click="goManage">
<span class="label">就诊人管理</span>
<span class="arrow">›</span>
</div>
</div>
<div class="logout" v-if="logged" @click="logout">退出登录</div>
<div class="login-btn" v-else @click="goLogin">立即登录</div>
<div class="tips">退出登录后可随时重新授权微信或手机号登录，就诊卡与历史订单不会丢失。</div>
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
    logged: false,
    accountText: "未登录",
    phoneText: "未绑定",
    cardCount: 0
  
    }
  },

  methods: {
onShow() {
    this.loadAccount();
  },

  loadAccount() {
    const user = wx.getStorageSync("med_user") || null;
    const logged = !!(user && user.token);
    const phone = String((user && (user.phone || user.masked_phone)) || "");
    let accountText = "未登录";
    if (logged) accountText = user.login_type === "wechat" ? `微信授权（${user.nickname || "微信患者"}）` : "手机号登录";
    this.setData({
      logged,
      accountText,
      phoneText: phone ? this.maskPhone(phone) : "未绑定",
      cardCount: patients.getProfiles(user).length
    });
  },

  maskPhone(phone) {
    const value = String(phone || "").trim();
    if (value.length >= 8) return `${value.slice(0, 3)}****${value.slice(-4)}`;
    return value;
  },

  goManage() {
    wx.navigateTo({ url: "/pages/patient/manage/manage" });
  },

  goLogin() {
    wx.reLaunch({ url: "/pages/index/index" });
  },

  logout() {
    wx.showModal({
      title: "退出登录",
      content: "退出后将切换为未登录就诊人，需重新授权微信或手机号登录。",
      success: (res) => {
        if (!res.confirm) return;
        wx.removeStorageSync("med_user");
        const name = patients.getCurrentName(null);
        patients.setCurrentName(null, name);
        wx.showToast({ title: "已退出登录", icon: "success" });
        setTimeout(() => {
          wx.reLaunch({ url: "/pages/index/index" });
        }, 600);
      }
    });
  }
}
}
</script>

<style scoped>
.mp-root {
  background: #f4f5f7;
}

.page {
  padding: 12px;
}

.group {
  background: #fff;
  border-radius: 7px;
  padding: 0 13px;
  margin-bottom: 10px;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 0;
  border-bottom: 0.5px solid #f0f1f3;
}

.row.last {
  border-bottom: none;
}

.label {
  font-size: 13.5px;
  color: #1e293b;
}

.value {
  font-size: 12.5px;
  color: #64748b;
}

.arrow {
  font-size: 16px;
  color: #cbd5e1;
}

.logout {
  margin-top: 16px;
  text-align: center;
  font-size: 14px;
  color: #e5484d;
  background: #fff;
  border-radius: 7px;
  padding: 13px 0;
}

.login-btn {
  margin-top: 16px;
  text-align: center;
  font-size: 14px;
  color: #fff;
  background: #14b8a6;
  border-radius: 7px;
  padding: 13px 0;
}

.tips {
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.6;
  padding: 12px 4px;
}
</style>

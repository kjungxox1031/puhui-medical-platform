<template>
  <div class="mp-root">
<div class="page">
<div class="msg-item" v-for="(item, index) in msgs" :key="item.key" :data-index="index" @click="openDetail">
<div class="msg-head">
<span class="msg-title">{{item.title}}</span>
<div class="msg-detail">
<div class="msg-dot" v-if="!item.read"></div>
<span class="msg-detail-text">详情></span>
</div>
</div>
<span class="msg-desc">{{item.desc}}</span>
<span class="msg-time">{{item.time}}</span>
</div>
<div class="empty-tip" v-if="!msgs.length">暂无就医消息，完成预约挂号后将在这里收到通知</div>
</div>
  </div>
</template>

<script>
const MSG_KEY = "med_medical_msgs";
const READ_KEY = "med_medical_read";

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    msgs: [],
    unread: 0
  
    }
  },

  methods: {
onLoad() {
    this.loadMsgs();
  },

  onShow() {
    this.loadMsgs();
  },

  loadMsgs() {
    const raw = wx.getStorageSync(MSG_KEY) || [];
    const read = wx.getStorageSync(READ_KEY) || {};
    const msgs = (Array.isArray(raw) ? raw : []).map((item) => Object.assign({}, item, {
      read: !!read[item.key]
    }));
    this.setData({
      msgs,
      unread: msgs.filter((item) => !item.read).length
    });
  },

  openDetail(e) {
    const index = Number(e.currentTarget.dataset.index);
    const msg = this.data.msgs[index];
    if (!msg) return;
    const read = wx.getStorageSync(READ_KEY) || {};
    read[msg.key] = true;
    wx.setStorageSync(READ_KEY, read);
    this.loadMsgs();
    wx.navigateTo({
      url: `/pages/msg/detail/detail?order_id=${encodeURIComponent(msg.order_id)}&title=${encodeURIComponent(msg.title)}&desc=${encodeURIComponent(msg.desc)}&time=${encodeURIComponent(msg.time)}&type=${encodeURIComponent(msg.type)}`
    });
  }
}
}
</script>

<style scoped>
.page {
  min-height: calc(100vh - 44px);
  background: #f4f5f7;
  padding: 10px 12px 20px;
  box-sizing: border-box;
}

.msg-item {
  background: #fff;
  border-radius: 5px;
  padding: 13px 14px 10px;
  margin-bottom: 10px;
}

.msg-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.msg-title {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a1a;
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.msg-detail {
  display: flex;
  align-items: center;
  margin-left: 8px;
  flex-shrink: 0;
}

.msg-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #e5484d;
  margin-right: 6px;
}

.msg-detail-text {
  font-size: 12px;
  color: #9aa3ad;
}

.msg-desc {
  display: block;
  font-size: 13.5px;
  line-height: 1.65;
  color: #333;
  margin-top: 9px;
}

.msg-time {
  display: block;
  text-align: right;
  font-size: 12px;
  color: #b9c0c8;
  margin-top: 8px;
}

.empty-tip {
  text-align: center;
  font-size: 12px;
  color: #9aa3ad;
  padding: 60px 20px;
  line-height: 1.6;
}
</style>

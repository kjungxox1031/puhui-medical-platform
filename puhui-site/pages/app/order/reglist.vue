<template>
  <div class="page">
    <div class="tabs">
      <div
        v-for="item in tabs"
        :key="item.key"
        :class="['tab', activeTab === item.key ? 'tab-on' : '']"
        @click="switchTab(item.key)"
      >
        <span class="tab-text">{{ item.name }}</span>
        <div v-if="activeTab === item.key" class="tab-line"></div>
      </div>
    </div>

    <div v-for="item in list" :key="item.order_id" class="card" @click="openDetail(item.order_id, item.patient)">
      <div class="card-head">
        <div class="hospital">
          <div class="hospital-dot"></div>
          <span class="hospital-name">{{ item.hospital }}</span>
          <span class="hospital-arrow">›</span>
        </div>
        <span :class="['status', 'status-' + item.statusType]">{{ item.statusText }}</span>
      </div>
      <div class="info-box">
        <span class="info-line">就诊科室：{{ item.dept }}</span>
        <span class="info-line">就诊医生：{{ item.doctor }}</span>
        <span class="info-line">就诊时间：{{ item.timeText }}</span>
        <span class="info-line">就诊人：{{ item.patient }}</span>
      </div>
      <div class="card-foot">
        <div class="btn-reorder" @click.stop="reorder(item.patient)">再次预约</div>
      </div>
    </div>

    <div v-if="!list.length" class="empty">
      <span class="empty-text">暂无挂号记录</span>
      <div class="btn-primary" @click="goBooking">去预约挂号</div>
    </div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'
import patients from '~/utils/patients.js'
import { getStorageSync } from '~/utils/store.js'

const BASE_URL = ''
const HOSPITAL_NAME = '普惠互联网医院'
const WEEK_NAMES = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

const monthDayOf = (dateText) => {
  const matched = String(dateText || '').match(/(\d{4})-(\d{1,2})-(\d{1,2})/)
  if (matched) return Number(matched[2]) + '月' + Number(matched[3]) + '日'
  return String(dateText || '')
}

const periodText = (period) => {
  const value = String(period || '')
  if (value === 'am' || value.indexOf('上午') >= 0) return '上午'
  if (value === 'pm' || value.indexOf('下午') >= 0) return '下午'
  return ''
}

const weekdayOf = (dateText) => {
  const d = new Date(String(dateText || '').replace(/-/g, '/'))
  if (isNaN(d.getTime())) return ''
  return WEEK_NAMES[d.getDay()]
}

export default {
  layout: 'mobile',
  inject: {
    mp: { default: null }
  },
  data () {
    return {
      tabs: [
        { key: 'all', name: '全部' },
        { key: 'unpaid', name: '待支付' },
        { key: 'waiting', name: '待就诊' }
      ],
      activeTab: 'all',
      list: []
    }
  },
  mounted () {
    if (this.mp) this.mp.setTitle('挂号记录')
    this.loadOrders()
  },
  methods: {
    loadOrders () {
      const user = getStorageSync('med_user') || null
      const card = patients.getCurrentCard(user)
      const patient = card ? card.name : ''
      this._patient = patient
      const header = {}
      if (user && user.token) header.token = user.token
      fetch(BASE_URL + '/api/init?patient=' + encodeURIComponent(patient), { headers: header })
        .then((res) => res.json())
        .then((res) => {
          const data = res && res.code === 200 ? res.data : null
          this.applyOrders((data && data.orders) || [], patient)
        })
        .catch(() => this.applyOrders([], patient))
    },
    applyOrders (remoteOrders, patient) {
      const remote = booking.normalizeOrders(remoteOrders || [], patient)
      const orders = booking.mergeOrders(remote, booking.getLocalOrders())
      const cards = orders
        .filter((item) => booking.visitTypeOf(item) === 'offline')
        .sort((a, b) => (booking.orderTimestamp(b) || 0) - (booking.orderTimestamp(a) || 0))
        .map((item) => this.toCard(item))
      this._cards = cards
      this._loaded = true
      this.filterCards()
    },
    toCard (order) {
      const canceled = booking.isCanceled(order)
      const unpaid = booking.isUnpaid(order)
      let statusText = '挂号成功'
      let statusType = 'success'
      if (canceled) {
        statusText = '已取消'
        statusType = 'canceled'
      } else if (unpaid) {
        statusText = '待支付'
        statusType = 'unpaid'
      }
      const dateText = order.date || order.slot_date || ''
      const timeRange = order.time_range
        || String(order.label || '').replace(/^今天\s*/, '')
        || periodText(order.period)
      const timeText = [monthDayOf(dateText), order.weekday || weekdayOf(dateText), timeRange]
        .filter(Boolean)
        .join(' ')
      return {
        order_id: order.order_id,
        hospital: order.hospital || HOSPITAL_NAME,
        dept: order.dept || '门诊',
        doctor: order.doctor || '值班医师',
        timeText,
        patient: order.patient || '',
        statusText,
        statusType,
        unpaid: unpaid && !canceled,
        waiting: !canceled && !unpaid
      }
    },
    filterCards () {
      const key = this.activeTab
      const all = this._cards || []
      let list = all
      if (key === 'unpaid') list = all.filter((item) => item.unpaid)
      if (key === 'waiting') list = all.filter((item) => item.waiting)
      this.list = list
    },
    switchTab (key) {
      if (!key || key === this.activeTab) return
      this.activeTab = key
      this.filterCards()
    },
    openDetail (id, patient) {
      if (!id) return
      const card = (this._cards || []).find((item) => item.order_id === id) || {}
      window.location.href = '/app/order/regdetail?order_id=' + encodeURIComponent(id)
        + '&patient=' + encodeURIComponent(card.patient || this._patient || '')
    },
    reorder (patient) {
      window.location.href = '/app/reg/notice?from=booking&patient=' + encodeURIComponent(patient || '')
    },
    goBooking () {
      window.location.href = '/app/reg/notice?from=booking'
    }
  }
}
</script>

<style scoped>
.page {
  min-height: calc(100vh - 44px);
  padding-bottom: 20px;
  box-sizing: border-box;
  background: #f4f5f7;
}

.tabs {
  display: flex;
  align-items: center;
  background: #ffffff;
  padding: 0 12px;
}

.tab {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 13px 0 9px;
  cursor: pointer;
}

.tab-text {
  font-size: 15px;
  color: #64748b;
}

.tab-on .tab-text {
  color: #0d9488;
  font-weight: 600;
}

.tab-line {
  width: 28px;
  height: 3px;
  border-radius: 2px;
  background: #0d9488;
  margin-top: 6px;
}

.card {
  background: #ffffff;
  border-radius: 8px;
  margin: 10px 12px 0;
  padding: 12px;
  cursor: pointer;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hospital {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.hospital-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #d7dde5;
  margin-right: 6px;
  flex-shrink: 0;
}

.hospital-name {
  font-size: 15px;
  color: #1f2937;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hospital-arrow {
  font-size: 15px;
  color: #94a3b8;
  margin-left: 4px;
}

.status {
  font-size: 13px;
  margin-left: 8px;
  flex-shrink: 0;
}

.status-success {
  color: #0d9488;
}

.status-unpaid {
  color: #f59e0b;
}

.status-canceled {
  color: #94a3b8;
}

.info-box {
  background: #f5f6f8;
  border-radius: 5px;
  padding: 11px 10px 3px;
  margin-top: 10px;
}

.info-line {
  display: block;
  font-size: 13px;
  color: #6b7280;
  line-height: 23px;
}

.card-foot {
  display: flex;
  justify-content: flex-end;
  padding-top: 10px;
}

.btn-reorder {
  font-size: 13px;
  color: #374151;
  border: 0.5px solid #d7dde5;
  border-radius: 20px;
  padding: 6px 17px;
}

.empty {
  padding: 60px 12px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-text {
  font-size: 13px;
  color: #94a3b8;
  margin-bottom: 16px;
}

.btn-primary {
  background: #0d9488;
  color: #ffffff;
  font-size: 14px;
  padding: 9px 30px;
  border-radius: 20px;
  cursor: pointer;
}
</style>
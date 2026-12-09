<template>
  <div v-if="view" class="page">
    <div :class="['status-head', 'status-' + view.statusType]">
      <div class="status-row">
        <div class="status-icon">{{ statusIcon }}</div>
        <span class="status-text">{{ view.statusText }}</span>
      </div>
      <span class="status-sub">{{ view.statusSub }}</span>
    </div>

    <div class="ticket">
      <div class="ticket-head">
        <span class="ticket-hospital">{{ view.hospital }}</span>
        <span class="ticket-arrow">›</span>
      </div>
      <div class="ticket-main">
        <div :class="['no-box', view.statusType === 'success' ? 'no-box-on' : '']">
          <span class="no-num">{{ view.dayNum }}</span>
          <span class="no-label">诊号</span>
        </div>
        <div class="ticket-mid">
          <span class="ticket-date">{{ view.dateText }}</span>
          <span class="ticket-time">{{ view.timeRange }}</span>
        </div>
        <div class="ticket-doctor">
          <span class="doctor-name">{{ view.doctor }}</span>
          <span class="doctor-dept">{{ view.dept }}</span>
        </div>
      </div>
      <div class="ticket-dash"></div>
      <div class="ticket-patient" @click="openCard">
        <div class="patient-avatar">{{ patientView.avatarChar }}</div>
        <div class="patient-info">
          <span class="patient-name">{{ patientView.name }}</span>
          <span class="patient-meta">{{ patientMeta }}</span>
        </div>
        <div class="patient-qr">
          <div class="qr-corner tl"></div>
          <div class="qr-corner tr"></div>
          <div class="qr-corner bl"></div>
          <div class="qr-block b1"></div>
          <div class="qr-block b2"></div>
        </div>
        <span class="patient-arrow">›</span>
      </div>
    </div>

    <div class="info-card">
      <span class="info-title">预约信息</span>
      <div v-for="item in view.infoRows" :key="item.label" class="info-row">
        <span class="info-label">{{ item.label }}</span>
        <span :class="['info-value', item.link ? 'info-link' : '']">{{ item.value }}</span>
      </div>
    </div>

    <div class="foot">
      <template v-if="view.statusType === 'unpaid'">
        <div class="btn-ghost" @click="cancelOrder">取消预约</div>
        <div class="btn-main" @click="goPay">去支付</div>
      </template>
      <template v-else-if="canCheckin">
        <div class="btn-ghost" @click="reorder">再次预约</div>
        <div class="btn-main" @click="doCheckin">到院签到</div>
      </template>
      <div v-else-if="checkinAt" class="foot-col">
        <div class="checkin-tip">已签到 {{checkinText}}，请留意叫号</div>
        <div class="btn-main" @click="reorder">再次预约</div>
      </div>
      <div v-else class="btn-main" @click="reorder">再次预约</div>
    </div>
  </div>
</template>

<script>
import booking from '~/utils/booking.js'
import patients from '~/utils/patients.js'
import { getStorageSync, setStorageSync } from '~/utils/store.js'

const BASE_URL = ''
const HOSPITAL_NAME = '普惠互联网医院'
const HOSCODE = '1000_0'
const HOSPITAL_ADDRESS = '北京市东城区帅府园1号'
const HOSPITAL_CACHE_KEY = 'med_hospital_info'
const WEEK_NAMES = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

const pad = (n) => (n < 10 ? '0' + n : String(n))

const periodText = (period) => {
  const value = String(period || '')
  if (value === 'am' || value.indexOf('上午') >= 0) return '上午'
  if (value === 'pm' || value.indexOf('下午') >= 0) return '下午'
  return ''
}

const weekdayOf = (dateText, fallback) => {
  if (fallback) return fallback
  const d = new Date(String(dateText || '').replace(/-/g, '/'))
  if (isNaN(d.getTime())) return ''
  return WEEK_NAMES[d.getDay()]
}

const monthDayOf = (dateText) => {
  const matched = String(dateText || '').match(/(\d{4})-(\d{1,2})-(\d{1,2})/)
  if (matched) return Number(matched[2]) + '月' + Number(matched[3]) + '日'
  return String(dateText || '')
}

const dayOf = (dateText) => {
  const matched = String(dateText || '').match(/(\d{4})-(\d{1,2})-(\d{1,2})/)
  if (matched) return matched[3]
  return '--'
}

const guideNumber = (orderId) => {
  const str = String(orderId || '')
  let sum = 0
  for (let i = 0; i < str.length; i += 1) {
    sum += str.charCodeAt(i)
  }
  return (sum % 40) + 1
}

export default {
  layout: 'mobile',
  inject: {
    mp: { default: null }
  },
  data () {
    return {
      order: null,
      view: null,
      patientView: null,
      hospitalInfo: null,
      checkinAt: 0
    }
  },
  computed: {
    statusIcon () {
      const type = this.view ? this.view.statusType : ''
      if (type === 'canceled') return '✕'
      if (type === 'unpaid') return '!'
      return '✓'
    },
    canCheckin () {
      const view = this.view
      if (!view || view.statusType !== 'success') return false
      if (this.order && (this.order.visit_type === 'online')) return false
      const dateText = String((this.order && (this.order.date || this.order.slot_date)) || '')
      const today = this.todayText()
      if (!dateText || dateText !== today) return false
      return !this.checkinAt
    },
    checkinText () {
      if (!this.checkinAt) return ''
      const d = new Date(this.checkinAt)
      return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
    },
    patientMeta () {
      const pv = this.patientView || {}
      const meta = pv.metaText || ''
      const phone = pv.maskedPhone || ''
      if (meta && phone) return meta + '  ' + phone
      return meta || phone
    }
  },
  mounted () {
    if (this.mp) this.mp.setTitle('挂号详情')
    const query = this.$route.query || {}
    const orderId = decodeURIComponent(query.order_id || '')
    const patient = decodeURIComponent(query.patient || '')
    this.applyHospitalCache()
    this.loadHospitalInfo()
    const local = booking.findLocalOrder(orderId)
    if (local) {
      this.applyOrder(local)
      return
    }
    this.loadRemote(orderId, patient)
  },
  methods: {
    applyHospitalCache () {
      const cached = getStorageSync(HOSPITAL_CACHE_KEY)
      if (cached && cached.address) this.hospitalInfo = cached
    },
    loadHospitalInfo () {
      fetch(BASE_URL + '/api/hosp/hospital/findHospDetail/' + HOSCODE)
        .then((res) => res.json())
        .then((res) => {
          const data = res && res.code === 200 ? res.data : null
          const hospital = (data && data.hospital) || null
          if (!hospital) return
          const info = {
            name: hospital.hosname || '',
            address: hospital.address || '',
            phone: hospital.phone || ''
          }
          if (!info.address) return
          setStorageSync(HOSPITAL_CACHE_KEY, info)
          this.hospitalInfo = info
          if (this.order) this.view = this.buildView(this.order)
        })
        .catch(() => {})
    },
    loadRemote (orderId, patient) {
      const user = getStorageSync('med_user') || null
      const card = patients.getCurrentCard(user)
      const name = patient || (card ? card.name : '')
      const header = {}
      if (user && user.token) header.token = user.token
      fetch(BASE_URL + '/api/init?patient=' + encodeURIComponent(name), { headers: header })
        .then((res) => res.json())
        .then((res) => {
          const data = res && res.code === 200 ? res.data : null
          const remote = ((data && data.orders) || []).find((item) => item && item.order_id === orderId)
          if (!remote) {
            if (this.mp) this.mp.showToast('未找到挂号记录')
            return
          }
          this.applyOrder(this.normalizeRemote(remote, name))
        })
        .catch(() => {
          if (this.mp) this.mp.showToast('加载失败')
        })
    },
    normalizeRemote (item, patient) {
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
        time_range: item.period === 'pm' ? '下午' : (item.period === 'am' ? '上午' : '')
      }
    },
    applyOrder (order) {
      this.order = order
      this.view = this.buildView(order)
      this.patientView = this.buildPatient(order)
      const stored = getStorageSync('med_checkin_' + order.order_id)
      this.checkinAt = stored ? Number(stored) : 0
    },
    todayText () {
      const d = new Date()
      return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
    },
    doCheckin () {
      const order = this.order
      if (!order || !this.canCheckin) return
      const stamp = new Date().getTime()
      setStorageSync('med_checkin_' + order.order_id, stamp)
      this.checkinAt = stamp
      if (this.mp) this.mp.showToast('签到成功，请留意叫号')
    },
    buildView (order) {
      const canceled = booking.isCanceled(order)
      const unpaid = booking.isUnpaid(order)
      let statusText = '挂号成功'
      let statusSub = '请就诊当日准时前往'
      let statusType = 'success'
      if (canceled) {
        statusText = '已取消'
        statusSub = '预约号源已取消'
        statusType = 'canceled'
      } else if (unpaid) {
        statusText = '待支付'
        statusSub = '请尽快完成缴费，超时将释放号源'
        statusType = 'unpaid'
      }
      const dateText = order.date || order.slot_date || ''
      const timeRange = order.time_range
        || String(order.label || '').replace(/^今天\s*/, '')
        || periodText(order.period)
      const fee = booking.feeOf(order)
      const guideNo = order.guide_no || guideNumber(order.order_id)
      const address = '门诊楼 3 楼 ' + (order.dept || '门诊') + ' 诊区'
      return {
        statusText,
        statusSub,
        statusType,
        hospital: order.hospital || HOSPITAL_NAME,
        dayNum: dayOf(dateText),
        dateText: [monthDayOf(dateText), weekdayOf(dateText, order.weekday)].filter(Boolean).join(' '),
        timeRange,
        doctor: order.doctor || '值班医师',
        dept: order.dept || '门诊',
        guideNo,
        infoRows: this.buildInfoRows(order, dateText, timeRange, guideNo, fee, address)
      }
    },
    buildInfoRows (order, dateText, timeRange, guideNo, fee, address) {
      const campus = order.campus || ''
      const rows = []
      if (campus) rows.push({ label: '就诊院区', value: campus })
      rows.push({ label: '就诊科室', value: order.dept || '门诊' })
      rows.push({ label: '医生姓名', value: order.doctor || '值班医师' })
      rows.push({ label: '就诊时间', value: dateText || '--' })
      rows.push({ label: '候诊时段', value: timeRange || '--' })
      rows.push({ label: '诊号', value: String(guideNo) })
      rows.push({ label: '金额', value: fee + ' 元' })
      rows.push({ label: '就诊地点', value: address })
      rows.push({
        label: '医院地址',
        value: order.address || (this.hospitalInfo && this.hospitalInfo.address) || HOSPITAL_ADDRESS,
        link: true
      })
      rows.push({ label: '订单编号', value: order.order_id || '--' })
      return rows
    },
    buildPatient (order) {
      const user = getStorageSync('med_user') || null
      const name = order.patient || ''
      const card = patients.findProfile(user, name) || null
      let metaText = ''
      if (card) {
        const age = patients.ageFromBirthday(card.birthday || patients.birthdayFromIdCard(card.idCard))
        const gender = patients.genderFromIdCard(card.idCard)
        const genderText = gender === 1 ? '男' : (gender === 2 ? '女' : '')
        metaText = [genderText, age ? age + '岁' : ''].filter(Boolean).join(' ')
      }
      const phone = (card && card.phone) || ''
      const maskedPhone = phone.length >= 11
        ? phone.slice(0, 3) + '****' + phone.slice(phone.length - 4)
        : phone
      return {
        name: name || '就诊人',
        avatarChar: name ? name.slice(0, 1) : '患',
        metaText,
        maskedPhone,
        cardNo: (card && card.cardNo) || ''
      }
    },
    openCard () {
      const cardNo = (this.patientView && this.patientView.cardNo) || ''
      if (!cardNo) {
        if (this.mp) this.mp.showToast('未找到就诊卡')
        return
      }
      window.location.href = '/app/patient/card?cardNo=' + encodeURIComponent(cardNo)
    },
    reorder () {
      const patient = (this.order && this.order.patient) || ''
      window.location.href = '/app/reg/notice?from=booking&patient=' + encodeURIComponent(patient)
    },
    goPay () {
      const order = this.order
      if (!order) return
      if (!booking.findLocalOrder(order.order_id)) {
        window.location.href = '/app?panel=pay'
        return
      }
      window.location.href = '/app/reg/pay?order_id=' + encodeURIComponent(order.order_id)
    },
    cancelOrder () {
      const order = this.order
      if (!order) return
      const confirmed = window.confirm('确认取消该预约吗？取消后号源释放。')
      if (!confirmed) return
      let updated = booking.cancelLocalOrder(order.order_id, { reason: '用户主动取消' })
      if (!updated) {
        const now = new Date()
        const stamp = (now.getMonth() + 1) + '月' + now.getDate() + '日 ' + pad(now.getHours()) + ':' + pad(now.getMinutes())
        updated = Object.assign({}, order, {
          status: '已取消',
          cancel_time: stamp,
          cancel_reason: '用户主动取消',
          pay_status: String(order.pay_status || '') === 'paid' ? 'refunded' : 'closed'
        })
        booking.saveLocalOrder(updated)
      }
      const next = updated || order
      if (this.mp) this.mp.showToast('已取消预约')
      this.order = next
      this.view = this.buildView(next)
    }
  }
}
</script>

<style scoped>
.page {
  min-height: calc(100vh - 44px);
  padding-bottom: 80px;
  box-sizing: border-box;
  background: #f4f5f7;
}

.status-head {
  padding: 18px 16px 45px;
  background: linear-gradient(160deg, #e9f7f5 0%, #f4fbfa 60%, #f4f5f7 100%);
}

.status-row {
  display: flex;
  align-items: center;
}

.status-icon {
  width: 23px;
  height: 23px;
  border-radius: 50%;
  color: #ffffff;
  font-size: 13px;
  line-height: 23px;
  text-align: center;
  margin-right: 8px;
  background: #0d9488;
}

.status-canceled .status-icon {
  background: #ef4444;
}

.status-unpaid .status-icon {
  background: #f59e0b;
}

.status-text {
  font-size: 19px;
  font-weight: 700;
  color: #1f2937;
}

.status-sub {
  display: block;
  font-size: 13px;
  color: #94a3b8;
  margin-top: 6px;
  padding-left: 31px;
}

.ticket {
  margin: -30px 12px 0;
  background: #ffffff;
  border-radius: 9px;
  padding: 13px 12px 0;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.05);
}

.ticket-head {
  display: flex;
  align-items: center;
}

.ticket-hospital {
  font-size: 15px;
  color: #1f2937;
  font-weight: 600;
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ticket-arrow {
  font-size: 15px;
  color: #94a3b8;
  margin-left: 4px;
}

.ticket-main {
  display: flex;
  align-items: center;
  padding: 13px 0 12px;
}

.no-box {
  width: 54px;
  height: 54px;
  border: 1px solid #d7dde5;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.no-box-on {
  border-color: #f97316;
}

.no-num {
  font-size: 20px;
  font-weight: 700;
  color: #94a3b8;
  line-height: 23px;
}

.no-box-on .no-num {
  color: #f97316;
}

.no-label {
  font-size: 10px;
  color: #94a3b8;
  margin-top: 2px;
}

.no-box-on .no-label {
  color: #f97316;
}

.ticket-mid {
  flex: 1;
  min-width: 0;
  padding: 0 10px;
  border-right: 0.5px solid #eef1f5;
}

.ticket-date {
  display: block;
  font-size: 16px;
  font-weight: 700;
  color: #1f2937;
}

.ticket-time {
  display: block;
  font-size: 12px;
  color: #94a3b8;
  margin-top: 5px;
}

.ticket-doctor {
  padding-left: 10px;
  flex-shrink: 0;
}

.doctor-name {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
}

.doctor-dept {
  display: block;
  font-size: 11px;
  color: #94a3b8;
  margin-top: 5px;
}

.ticket-dash {
  height: 0;
  border-top: 1px dashed #e5e9ef;
  margin: 0 -12px;
}

.ticket-patient {
  display: flex;
  align-items: center;
  padding: 11px 0 13px;
  cursor: pointer;
}

.patient-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: #d9f2ee;
  color: #0f766e;
  font-size: 15px;
  font-weight: 700;
  line-height: 38px;
  text-align: center;
  margin-right: 9px;
  flex-shrink: 0;
}

.patient-info {
  flex: 1;
  min-width: 0;
}

.patient-name {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}

.patient-meta {
  display: block;
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.patient-qr {
  position: relative;
  width: 23px;
  height: 23px;
  margin-right: 5px;
  flex-shrink: 0;
}

.qr-corner {
  position: absolute;
  width: 9px;
  height: 9px;
  border: 1.5px solid #4b5563;
  border-radius: 1.5px;
}

.qr-corner.tl {
  top: 0;
  left: 0;
}

.qr-corner.tr {
  top: 0;
  right: 0;
}

.qr-corner.bl {
  bottom: 0;
  left: 0;
}

.qr-block {
  position: absolute;
  width: 4px;
  height: 4px;
  background: #4b5563;
  border-radius: 1px;
}

.qr-block.b1 {
  top: 9.5px;
  left: 3px;
}

.qr-block.b2 {
  bottom: 3px;
  right: 4px;
}

.patient-arrow {
  font-size: 15px;
  color: #94a3b8;
  flex-shrink: 0;
}

.info-card {
  background: #ffffff;
  border-radius: 9px;
  margin: 10px 12px 0;
  padding: 13px 12px 5px;
}

.info-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 6px;
}

.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 8px 0;
}

.info-label {
  font-size: 13px;
  color: #94a3b8;
  flex-shrink: 0;
  margin-right: 12px;
}

.info-value {
  font-size: 13px;
  color: #1f2937;
  text-align: right;
  flex: 1;
  min-width: 0;
  word-break: break-all;
}

.info-link {
  color: #0d9488;
}

.foot {
  position: fixed;
  left: 50%;
  transform: translateX(-50%);
  bottom: 0;
  width: 100%;
  max-width: 480px;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  padding: 9px 12px;
  box-sizing: border-box;
  background: #ffffff;
  box-shadow: 0 -1px 6px rgba(15, 23, 42, 0.06);
  z-index: 50;
}

.foot-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.checkin-tip {
  font-size: 12px;
  color: #12a996;
  text-align: right;
}

.btn-ghost {
  font-size: 14px;
  color: #374151;
  border: 0.5px solid #d7dde5;
  border-radius: 20px;
  padding: 8px 20px;
  margin-right: 10px;
  cursor: pointer;
}

.btn-main {
  font-size: 14px;
  color: #ffffff;
  background: #0d9488;
  border-radius: 20px;
  padding: 8px 22px;
  cursor: pointer;
}
</style>
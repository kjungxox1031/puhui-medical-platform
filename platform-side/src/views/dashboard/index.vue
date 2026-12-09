<template>
  <div class="app-container dashboard-container">
    <div class="welcome-bar">
      <div class="welcome-text">
        <div class="welcome-title">{{ greeting }}，{{ identity.displayName }}</div>
        <div class="welcome-sub">
          {{ todayText }} · 数据实时统计，仅供参考
        </div>
      </div>
    </div>

    <div class="kpi-row">
      <div v-for="card in kpiCards" :key="card.key" class="kpi-col">
        <div :class="card.tone" class="kpi-card" @click="go(card.path)">
          <div class="kpi-head">
            <span class="kpi-label">{{ card.label }}</span>
            <i :class="card.icon" class="kpi-icon"/>
          </div>
          <div class="kpi-value">
            {{ card.value }}<span class="kpi-unit">{{ card.unit }}</span>
          </div>
          <div :class="card.trendClass" class="kpi-extra">{{ card.extra }}</div>
        </div>
      </div>
    </div>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="14">
        <el-card shadow="never" class="panel">
          <div slot="header" class="panel-header">
            <span class="panel-title">近 7 日预约趋势</span>
            <span class="panel-tip">统计口径：就诊日期</span>
          </div>
          <div v-loading="trendLoading" class="chart-box">
            <div ref="trendChart" class="chart"/>
            <div v-if="!trendLoading && weekTotal === 0" class="chart-empty">近 7 日暂无预约数据</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="never" class="panel">
          <div slot="header" class="panel-header">
            <span class="panel-title">科室预约分布 Top 10</span>
            <span class="panel-tip">累计预约量</span>
          </div>
          <div v-loading="depLoading" class="chart-box">
            <div ref="depChart" class="chart"/>
            <div v-if="!depLoading && depLabels.length === 0" class="chart-empty">暂无科室预约数据</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="bottom-row">
      <el-col :span="16">
        <el-card shadow="never" class="panel">
          <div slot="header" class="panel-header">
            <span class="panel-title">最新预约</span>
            <router-link to="/order/orderInfo/list" class="panel-link">查看全部 <i class="el-icon-arrow-right"/></router-link>
          </div>
          <el-table v-loading="orderLoading" :data="recentOrders" :show-header="true" size="small">
            <el-table-column prop="outTradeNo" label="预约单号" min-width="150" show-overflow-tooltip/>
            <el-table-column prop="patientName" label="就诊人" width="90"/>
            <el-table-column prop="hosname" label="医院" min-width="130" show-overflow-tooltip/>
            <el-table-column prop="depname" label="科室" width="100"/>
            <el-table-column label="就诊日期" width="130">
              <template slot-scope="scope">
                {{ scope.row.reserveDate }} {{ scope.row.reserveTime === 0 ? '上午' : '下午' }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template slot-scope="scope">
                <el-tag :type="statusType(scope.row.orderStatus)" size="mini" effect="plain">
                  {{ statusText(scope.row.orderStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <template slot="empty">
              <span class="table-empty">暂无预约记录</span>
            </template>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" class="panel">
          <div slot="header" class="panel-header">
            <span class="panel-title">快捷入口</span>
          </div>
          <div class="quick-grid">
            <div v-for="item in quickEntries" :key="item.path" class="quick-item" @click="go(item.path)">
              <i :class="item.icon" class="quick-icon"/>
              <span class="quick-label">{{ item.label }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import echarts from 'echarts'
import { mapGetters } from 'vuex'
import statisticsApi from '@/api/orderStatistics'
import orderInfoApi from '@/api/orderInfo'
import hospitalApi from '@/api/hosp'
import doctorApi from '@/api/doctor'
import userInfoApi from '@/api/userInfo'
import consultationApi from '@/api/consultation'
import { getLoginIdentity } from '@/api/systemAdmin'

const DAY = 24 * 60 * 60 * 1000

function pad(value) {
  return value < 10 ? '0' + value : String(value)
}

function formatDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const ORDER_STATUS_TEXT = {
  '-1': '取消预约',
  0: '待支付',
  1: '已支付',
  2: '已取号'
}

const ORDER_STATUS_TYPE = {
  '-1': 'info',
  0: 'warning',
  1: 'success',
  2: ''
}

export default {
  name: 'Dashboard',
  data() {
    return {
      trendLoading: false,
      depLoading: false,
      orderLoading: false,
      weekLabels: [],
      weekCounts: [],
      weekTotal: 0,
      prevWeekTotal: 0,
      depLabels: [],
      depCounts: [],
      recentOrders: [],
      hospitalTotal: 0,
      doctorTotal: 0,
      userTotal: 0,
      pendingConsult: 0,
      trendChart: null,
      depChart: null,
      quickEntries: [
        { label: '预约挂号', icon: 'el-icon-tickets', path: '/order/orderInfo/list' },
        { label: '医生管理', icon: 'el-icon-user', path: '/doctor/list' },
        { label: '医院列表', icon: 'el-icon-office-building', path: '/hospSet/hosp/list' },
        { label: '医院设置', icon: 'el-icon-setting', path: '/hospSet/list' },
        { label: '用户列表', icon: 'el-icon-s-custom', path: '/user/userInfo/list' },
        { label: '认证审批', icon: 'el-icon-document-checked', path: '/user/userInfo/authList' },
        { label: '预约统计', icon: 'el-icon-data-line', path: '/dashboard/statistics' },
        { label: '数据字典', icon: 'el-icon-notebook-2', path: '/cmn/list' }
      ]
    }
  },
  computed: {
    ...mapGetters([
      'name',
      'roles'
    ]),
    identity() {
      return getLoginIdentity(this.name, this.roles)
    },
    greeting() {
      const hour = new Date().getHours()
      if (hour < 9) return '早上好'
      if (hour < 12) return '上午好'
      if (hour < 14) return '中午好'
      if (hour < 18) return '下午好'
      return '晚上好'
    },
    todayText() {
      const now = new Date()
      const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][now.getDay()]
      return `${formatDate(now)} ${week}`
    },
    trendRate() {
      if (this.prevWeekTotal === 0) {
        return this.weekTotal === 0 ? 0 : null
      }
      return Math.round(((this.weekTotal - this.prevWeekTotal) / this.prevWeekTotal) * 100)
    },
    kpiCards() {
      return [
        {
          key: 'consult',
          label: '待接诊问诊',
          value: this.pendingConsult,
          unit: '单',
          icon: 'el-icon-chat-dot-round',
          tone: 'tone-red',
          path: '/consultation/list',
          extra: this.pendingConsult > 0 ? '有患者等待接诊，请及时处理' : '暂无待接诊问诊请求',
          trendClass: this.pendingConsult > 0 ? 'trend-alert' : 'trend-flat'
        },
        {
          key: 'order',
          label: '近 7 日预约量',
          value: this.weekTotal,
          unit: '单',
          icon: 'el-icon-s-order',
          tone: 'tone-blue',
          path: '/dashboard/statistics',
          extra: this.trendExtraText,
          trendClass: this.trendRateClass
        },
        {
          key: 'hospital',
          label: '接入医院',
          value: this.hospitalTotal,
          unit: '家',
          icon: 'el-icon-office-building',
          tone: 'tone-green',
          path: '/hospSet/hosp/list',
          extra: '已完成接入的医院总数',
          trendClass: ''
        },
        {
          key: 'doctor',
          label: '在册医生',
          value: this.doctorTotal,
          unit: '人',
          icon: 'el-icon-user',
          tone: 'tone-orange',
          path: '/doctor/list',
          extra: '各医院上报的医生总数',
          trendClass: ''
        },
        {
          key: 'user',
          label: '平台用户',
          value: this.userTotal,
          unit: '人',
          icon: 'el-icon-s-custom',
          tone: 'tone-purple',
          path: '/user/userInfo/list',
          extra: '已注册就诊用户总数',
          trendClass: ''
        }
      ]
    },
    trendExtraText() {
      if (this.trendRate === null) {
        return '较上周新增，暂无对比基数'
      }
      if (this.trendRate > 0) {
        return `较上周上升 ${this.trendRate}%`
      }
      if (this.trendRate < 0) {
        return `较上周下降 ${Math.abs(this.trendRate)}%`
      }
      return '与上周持平'
    },
    trendRateClass() {
      if (this.trendRate === null || this.trendRate === 0) {
        return 'trend-flat'
      }
      return this.trendRate > 0 ? 'trend-up' : 'trend-down'
    }
  },
  watch: {
    'sidebar.opened'() {
      setTimeout(this.resizeCharts, 350)
    }
  },
  mounted() {
    window.addEventListener('resize', this.resizeCharts)
    this.fetchAll()
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeCharts)
    if (this.trendChart) {
      this.trendChart.dispose()
      this.trendChart = null
    }
    if (this.depChart) {
      this.depChart.dispose()
      this.depChart = null
    }
  },
  methods: {
    fetchAll() {
      this.fetchTrend()
      this.fetchDepartment()
      this.fetchRecentOrders()
      this.fetchCounts()
    },

    fetchTrend() {
      this.trendLoading = true
      const today = new Date()
      const begin = formatDate(new Date(today.getTime() - 13 * DAY))
      const end = formatDate(today)
      return statisticsApi.getCountMap({
        reserveDateBegin: begin,
        reserveDateEnd: end,
        dimension: 'date'
      }).then(response => {
        const data = response.data || {}
        const rawLabels = data.dateList || []
        const rawCounts = data.countList || []
        const series = []
        for (let i = 0; i < 14; i++) {
          const date = formatDate(new Date(today.getTime() - (13 - i) * DAY))
          const index = rawLabels.indexOf(date)
          series.push({
            date,
            count: index === -1 ? 0 : Number(rawCounts[index]) || 0
          })
        }
        const prevWeek = series.slice(0, 7)
        const currentWeek = series.slice(7)
        this.prevWeekTotal = prevWeek.reduce((sum, item) => sum + item.count, 0)
        this.weekTotal = currentWeek.reduce((sum, item) => sum + item.count, 0)
        this.weekLabels = currentWeek.map(item => item.date.slice(5))
        this.weekCounts = currentWeek.map(item => item.count)
        this.$nextTick(() => this.renderTrend())
      }).catch(() => {
        this.weekLabels = []
        this.weekCounts = []
        this.weekTotal = 0
        this.prevWeekTotal = 0
        this.$nextTick(() => this.renderTrend())
      }).then(() => {
        this.trendLoading = false
      })
    },

    fetchDepartment() {
      this.depLoading = true
      return statisticsApi.getCountMap({ dimension: 'dep' }).then(response => {
        const data = response.data || {}
        const labels = data.dateList || []
        const counts = data.countList || []
        const list = labels.map((label, index) => ({
          label,
          count: Number(counts[index]) || 0
        })).sort((a, b) => b.count - a.count).slice(0, 10).reverse()
        this.depLabels = list.map(item => item.label)
        this.depCounts = list.map(item => item.count)
        this.$nextTick(() => this.renderDepartment())
      }).catch(() => {
        this.depLabels = []
        this.depCounts = []
        this.$nextTick(() => this.renderDepartment())
      }).then(() => {
        this.depLoading = false
      })
    },

    fetchRecentOrders() {
      this.orderLoading = true
      return orderInfoApi.getPageList(1, 6, {}).then(response => {
        this.recentOrders = (response.data && response.data.records) || []
      }).catch(() => {
        this.recentOrders = []
      }).then(() => {
        this.orderLoading = false
      })
    },

    fetchCounts() {
      hospitalApi.getPageList(1, 1, {}).then(response => {
        this.hospitalTotal = (response.data && response.data.totalElements) || 0
      }).catch(() => {})

      doctorApi.getPageList(1, 1, {}).then(response => {
        this.doctorTotal = (response.data && response.data.totalElements) || 0
      }).catch(() => {})

      userInfoApi.getPageList(1, 1, {}).then(response => {
        this.userTotal = (response.data && response.data.total) || 0
      }).catch(() => {})

      consultationApi.pendingCount().then(response => {
        this.pendingConsult = Number(response.data) || 0
      }).catch(() => {})
    },

    renderTrend() {
      const el = this.$refs.trendChart
      if (!el) return
      if (this.trendChart) {
        this.trendChart.dispose()
      }
      this.trendChart = echarts.init(el)
      this.trendChart.setOption({
        grid: { top: 24, left: 40, right: 24, bottom: 32 },
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'line' }
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: this.weekLabels,
          axisLine: { lineStyle: { color: '#dcdfe6' }},
          axisLabel: { color: '#909399' }
        },
        yAxis: {
          type: 'value',
          minInterval: 1,
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#909399' },
          splitLine: { lineStyle: { color: '#f2f3f5' }}
        },
        series: [{
          name: '预约量',
          type: 'line',
          smooth: true,
          symbolSize: 6,
          data: this.weekCounts,
          itemStyle: { color: '#409eff' },
          lineStyle: { width: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(64,158,255,0.35)' },
              { offset: 1, color: 'rgba(64,158,255,0.02)' }
            ])
          }
        }]
      })
    },

    renderDepartment() {
      const el = this.$refs.depChart
      if (!el) return
      if (this.depChart) {
        this.depChart.dispose()
      }
      this.depChart = echarts.init(el)
      this.depChart.setOption({
        grid: { top: 16, left: 8, right: 40, bottom: 16, containLabel: true },
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' }
        },
        xAxis: {
          type: 'value',
          minInterval: 1,
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#909399' },
          splitLine: { lineStyle: { color: '#f2f3f5' }}
        },
        yAxis: {
          type: 'category',
          data: this.depLabels,
          axisLine: { lineStyle: { color: '#dcdfe6' }},
          axisTick: { show: false },
          axisLabel: { color: '#606266' }
        },
        series: [{
          name: '预约量',
          type: 'bar',
          barMaxWidth: 16,
          data: this.depCounts,
          label: { show: true, position: 'right', color: '#606266' },
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: '#79bbff' },
              { offset: 1, color: '#409eff' }
            ])
          }
        }]
      })
    },

    resizeCharts() {
      if (this.trendChart) {
        this.trendChart.resize()
      }
      if (this.depChart) {
        this.depChart.resize()
      }
    },

    statusText(status) {
      return ORDER_STATUS_TEXT[status] || '未知状态'
    },

    statusType(status) {
      const type = ORDER_STATUS_TYPE[status]
      return type === undefined ? 'info' : type
    },

    go(path) {
      this.$router.push(path)
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.dashboard-container {
  .welcome-bar {
    display: flex;
    align-items: center;
    padding: 18px 24px;
    background: linear-gradient(90deg, #eaf3ff 0%, #ffffff 70%);
    border-radius: 4px;
    margin-bottom: 16px;
    .welcome-title {
      font-size: 20px;
      font-weight: 600;
      color: #303133;
      line-height: 28px;
    }
    .welcome-sub {
      font-size: 13px;
      color: #909399;
      line-height: 20px;
      margin-top: 4px;
    }
  }

  .kpi-row {
    display: flex;
    flex-wrap: wrap;
    margin-bottom: 0;
    .kpi-col {
      flex: 1 1 0;
      min-width: 190px;
      padding-right: 16px;
      margin-bottom: 16px;
      &:last-child {
        padding-right: 0;
      }
    }
    .kpi-card {
      padding: 18px 20px;
      border-radius: 4px;
      background: #fff;
      border: 1px solid #ebeef5;
      cursor: pointer;
      transition: all 0.2s;
      &:hover {
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
        transform: translateY(-2px);
      }
      .kpi-head {
        display: flex;
        align-items: center;
        justify-content: space-between;
        .kpi-label {
          font-size: 14px;
          color: #909399;
        }
        .kpi-icon {
          font-size: 20px;
        }
      }
      .kpi-value {
        margin-top: 10px;
        font-size: 28px;
        font-weight: 600;
        color: #303133;
        line-height: 36px;
        .kpi-unit {
          margin-left: 4px;
          font-size: 13px;
          font-weight: 400;
          color: #909399;
        }
      }
      .kpi-extra {
        margin-top: 6px;
        font-size: 12px;
        color: #909399;
        line-height: 18px;
      }
      .trend-up {
        color: #f56c6c;
      }
      .trend-down {
        color: #67c23a;
      }
      .trend-flat {
        color: #909399;
      }
      .trend-alert {
        color: #f56c6c;
        font-weight: 600;
      }
    }
    .tone-red {
      border-top: 3px solid #f56c6c;
      .kpi-icon { color: #f56c6c; }
    }
    .tone-blue {
      border-top: 3px solid #409eff;
      .kpi-icon { color: #409eff; }
    }
    .tone-green {
      border-top: 3px solid #67c23a;
      .kpi-icon { color: #67c23a; }
    }
    .tone-orange {
      border-top: 3px solid #e6a23c;
      .kpi-icon { color: #e6a23c; }
    }
    .tone-purple {
      border-top: 3px solid #8e7cf0;
      .kpi-icon { color: #8e7cf0; }
    }
  }

  .panel {
    margin-bottom: 16px;
    .panel-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      .panel-title {
        font-size: 15px;
        font-weight: 600;
        color: #303133;
      }
      .panel-tip {
        font-size: 12px;
        color: #909399;
      }
      .panel-link {
        font-size: 13px;
        color: #409eff;
        text-decoration: none;
      }
    }
  }

  .chart-row .chart-box {
    position: relative;
    height: 300px;
    .chart {
      width: 100%;
      height: 100%;
    }
    .chart-empty {
      position: absolute;
      left: 0;
      top: 0;
      width: 100%;
      height: 100%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 13px;
      color: #c0c4cc;
      background: #fff;
      pointer-events: none;
    }
  }

  .bottom-row .panel {
    height: 100%;
  }

  .quick-grid {
    display: flex;
    flex-wrap: wrap;
    .quick-item {
      width: 50%;
      padding: 14px 0;
      display: flex;
      flex-direction: column;
      align-items: center;
      cursor: pointer;
      border-radius: 4px;
      transition: background 0.2s;
      &:hover {
        background: #f5f7fa;
      }
      .quick-icon {
        font-size: 22px;
        color: #409eff;
      }
      .quick-label {
        margin-top: 8px;
        font-size: 13px;
        color: #606266;
      }
    }
  }

  .table-empty {
    font-size: 13px;
    color: #c0c4cc;
  }
}
</style>

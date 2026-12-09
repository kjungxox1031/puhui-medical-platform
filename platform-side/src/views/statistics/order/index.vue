<template>
  <div class="app-container">
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item label="医院">
        <el-input v-model="searchObj.hosname" placeholder="如：协和" clearable style="width: 170px"/>
      </el-form-item>
      <el-form-item label="就诊日期">
        <el-date-picker
          v-model="searchObj.reserveDateBegin"
          type="date"
          placeholder="开始日期"
          value-format="yyyy-MM-dd"
          style="width: 150px"/>
      </el-form-item>
      <el-form-item label="至">
        <el-date-picker
          v-model="searchObj.reserveDateEnd"
          type="date"
          placeholder="截止日期"
          value-format="yyyy-MM-dd"
          style="width: 150px"/>
      </el-form-item>
      <el-form-item label="统计维度">
        <el-radio-group v-model="dimension" size="small" @change="showChart()">
          <el-radio-button label="date">按日期</el-radio-button>
          <el-radio-button label="hos">按医院</el-radio-button>
          <el-radio-button label="dep">按科室</el-radio-button>
          <el-radio-button label="title">按职称</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-button type="primary" :loading="loading" icon="el-icon-search" @click="showChart()">查询</el-button>
      <el-button icon="el-icon-refresh" @click="resetData()">重置</el-button>
      <el-button icon="el-icon-download" :disabled="!tableData.length" @click="exportCsv()">导出 CSV</el-button>
    </el-form>

    <el-row :gutter="16" class="summary-row">
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-label">总挂号量</div>
          <div class="summary-value">{{ totalCount }}<span class="unit">单</span></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-label">{{ dimensionLabel }}峰值</div>
          <div class="summary-value">{{ peak.count }}<span class="unit">单</span></div>
          <div class="summary-extra">{{ peak.label || '-' }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-label">{{ dimensionLabel }}平均</div>
          <div class="summary-value">{{ average }}<span class="unit">单</span></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-label">统计项数</div>
          <div class="summary-value">{{ tableData.length }}<span class="unit">项</span></div>
        </div>
      </el-col>
    </el-row>

    <div v-loading="loading" class="chart-container" :style="{ height: chartHeight + 'px' }">
      <div v-if="labels.length" ref="chart" class="chart"/>
      <div v-else class="empty-tip">暂无统计数据，请调整筛选条件后查询</div>
    </div>

    <el-table
      v-if="tableData.length"
      :data="tableData"
      stripe
      border
      max-height="420"
      style="width: 100%; margin-top: 10px;">

      <el-table-column label="序号" width="70" align="center">
        <template slot-scope="scope">
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>

      <el-table-column :label="dimensionLabel" min-width="180">
        <template slot-scope="scope">
          {{ scope.row.label || '未分类' }}
        </template>
      </el-table-column>

      <el-table-column prop="count" label="挂号量（单）" width="130" align="right"/>

      <el-table-column label="占比" width="220" align="center">
        <template slot-scope="scope">
          <el-progress
            :percentage="Number(scope.row.percent)"
            :stroke-width="10"
            :show-text="false"/>
          <span class="percent-text">{{ scope.row.percent }}%</span>
        </template>
      </el-table-column>

      <el-table-column v-if="dimension === 'date'" label="环比" width="120" align="center">
        <template slot-scope="scope">
          <span :class="chainClass(scope.row)">{{ scope.row.chain }}</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import echarts from 'echarts'
import { mapGetters } from 'vuex'
import statisticsApi from '@/api/orderStatistics'

const DIMENSION_LABEL = {
  date: '日期',
  hos: '医院',
  dep: '科室',
  title: '职称'
}

function formatDate(date) {
  const pad = num => (num < 10 ? '0' + num : '' + num)
  return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
}

function defaultSearch() {
  const end = new Date()
  const begin = new Date(end.getTime() - 6 * 24 * 3600 * 1000)
  return {
    hosname: '',
    reserveDateBegin: formatDate(begin),
    reserveDateEnd: formatDate(end)
  }
}

export default {

  data() {
    return {
      searchObj: defaultSearch(),
      dimension: 'date',
      loading: false,
      chart: null,
      labels: [],
      counts: []
    }
  },

  computed: {
    ...mapGetters(['sidebar']),

    dimensionLabel() {
      return DIMENSION_LABEL[this.dimension] || '日期'
    },

    totalCount() {
      return this.counts.reduce((sum, item) => sum + (item || 0), 0)
    },

    average() {
      if (!this.counts.length) {
        return 0
      }
      return (this.totalCount / this.counts.length).toFixed(1)
    },

    peak() {
      if (!this.labels.length) {
        return { label: '', count: 0 }
      }
      let index = 0
      this.counts.forEach((item, i) => {
        if ((item || 0) > (this.counts[index] || 0)) {
          index = i
        }
      })
      return { label: this.labels[index], count: this.counts[index] || 0 }
    },

    tableData() {
      const total = this.totalCount
      return this.labels.map((label, index) => {
        const count = this.counts[index] || 0
        const percent = total ? (count / total * 100).toFixed(1) : '0.0'
        let chain = '-'
        if (this.dimension === 'date' && index > 0) {
          const prev = this.counts[index - 1] || 0
          if (prev > 0) {
            const rate = ((count - prev) / prev * 100).toFixed(1)
            chain = (rate > 0 ? '+' : '') + rate + '%'
          }
        }
        return { label, count, percent, chain, rate: chain === '-' ? 0 : parseFloat(chain) }
      })
    },

    chartHeight() {
      if (this.dimension === 'date') {
        return 420
      }
      return Math.min(720, Math.max(360, this.labels.length * 28 + 90))
    }
  },

  watch: {
    sidebar() {
      this.$nextTick(() => this.resizeChart())
    }
  },

  mounted() {
    window.addEventListener('resize', this.resizeChart)
    this.showChart()
  },

  beforeDestroy() {
    window.removeEventListener('resize', this.resizeChart)
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },

  methods: {
    showChart() {
      if (this.searchObj.reserveDateBegin && this.searchObj.reserveDateEnd &&
        this.searchObj.reserveDateBegin > this.searchObj.reserveDateEnd) {
        this.$message.error('开始日期不能晚于截止日期')
        return
      }
      this.loading = true
      const params = Object.assign({}, this.searchObj, { dimension: this.dimension })
      statisticsApi.getCountMap(params).then(response => {
        const data = response.data || {}
        let labels = data.dateList || []
        let counts = data.countList || []
        if (this.dimension === 'date') {
          const filled = this.fillDateSeries(labels, counts)
          labels = filled.labels
          counts = filled.counts
        }
        this.labels = labels
        this.counts = counts
        this.loading = false
        this.$nextTick(() => this.renderChart())
      }).catch(error => {
        this.loading = false
        this.labels = []
        this.counts = []
        if (error && error.message) {
          this.$message.error(error.message)
        }
      })
    },

    // 补全日期区间内没有挂号记录的日期，保证折线连续、环比为真实日环比
    fillDateSeries(labels, counts) {
      const begin = this.searchObj.reserveDateBegin
      const end = this.searchObj.reserveDateEnd
      if (!begin || !end) {
        return { labels, counts }
      }
      const start = new Date(begin.replace(/-/g, '/'))
      const stop = new Date(end.replace(/-/g, '/'))
      const days = Math.round((stop - start) / 86400000) + 1
      if (days <= 0 || days > 92) {
        return { labels, counts }
      }
      const countMap = {}
      labels.forEach((label, index) => {
        countMap[label] = counts[index] || 0
      })
      const fullLabels = []
      const fullCounts = []
      for (let i = 0; i < days; i++) {
        const date = new Date(start.getTime() + i * 86400000)
        const key = formatDate(date)
        fullLabels.push(key)
        fullCounts.push(countMap[key] || 0)
      }
      return { labels: fullLabels, counts: fullCounts }
    },

    renderChart() {
      if (!this.$refs.chart) {
        return
      }
      if (this.chart) {
        this.chart.dispose()
      }
      this.chart = echarts.init(this.$refs.chart)
      this.chart.setOption(this.dimension === 'date' ? this.lineOption() : this.barOption())
    },

    lineOption() {
      return {
        title: {
          text: this.dimensionLabel + '挂号量统计',
          left: 'center',
          textStyle: { fontSize: 15, fontWeight: 'normal' }
        },
        tooltip: {
          trigger: 'axis'
        },
        grid: {
          left: 50,
          right: 30,
          top: 60,
          bottom: 60
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: this.labels,
          axisLabel: { rotate: this.labels.length > 15 ? 45 : 0 }
        },
        yAxis: {
          type: 'value',
          minInterval: 1,
          name: '挂号量（单）'
        },
        dataZoom: this.labels.length > 31 ? [{
          type: 'slider',
          start: 0,
          end: (31 / this.labels.length) * 100,
          height: 16,
          bottom: 12
        }] : [],
        series: [{
          name: this.dimensionLabel + '挂号量',
          type: 'line',
          smooth: true,
          symbolSize: 7,
          data: this.counts,
          areaStyle: { opacity: 0.15 },
          label: {
            show: this.labels.length <= 15,
            position: 'top'
          }
        }]
      }
    },

    barOption() {
      return {
        title: {
          text: this.dimensionLabel + '挂号量排行',
          left: 'center',
          textStyle: { fontSize: 15, fontWeight: 'normal' }
        },
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' }
        },
        grid: {
          left: 130,
          right: 60,
          top: 60,
          bottom: this.labels.length > 15 ? 60 : 30
        },
        xAxis: {
          type: 'value',
          minInterval: 1,
          name: '挂号量（单）'
        },
        yAxis: {
          type: 'category',
          data: this.labels,
          axisLabel: {
            formatter: value => (value && value.length > 8 ? value.substring(0, 8) + '…' : value)
          }
        },
        dataZoom: this.labels.length > 15 ? [{
          type: 'slider',
          yAxisIndex: 0,
          start: 0,
          end: (15 / this.labels.length) * 100,
          width: 14,
          right: 12
        }] : [],
        series: [{
          name: this.dimensionLabel + '挂号量',
          type: 'bar',
          barMaxWidth: 22,
          data: this.counts,
          itemStyle: {
            color: '#409eff',
            borderRadius: [0, 4, 4, 0]
          },
          label: {
            show: true,
            position: 'right'
          }
        }]
      }
    },

    resizeChart() {
      if (this.chart) {
        this.chart.resize()
      }
    },

    chainClass(row) {
      if (row.chain === '-') {
        return ''
      }
      return row.rate > 0 ? 'chain-up' : (row.rate < 0 ? 'chain-down' : '')
    },

    resetData() {
      this.searchObj = defaultSearch()
      this.dimension = 'date'
      this.showChart()
    },

    exportCsv() {
      const headers = this.dimension === 'date'
        ? ['日期', '挂号量', '占比(%)', '环比']
        : [this.dimensionLabel, '挂号量', '占比(%)']
      const lines = [headers.join(',')]
      this.tableData.forEach(row => {
        const label = (row.label || '未分类').replace(/,/g, '，')
        if (this.dimension === 'date') {
          lines.push([label, row.count, row.percent, row.chain].join(','))
        } else {
          lines.push([label, row.count, row.percent].join(','))
        }
      })
      const csv = '\uFEFF' + lines.join('\r\n')
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = '挂号量统计_' + this.dimensionLabel + '_' + formatDate(new Date()) + '.csv'
      link.click()
      URL.revokeObjectURL(url)
      this.$message.success('已导出 ' + this.tableData.length + ' 条统计记录')
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.summary-row {
  margin-bottom: 12px;
  .summary-card {
    background: #f7f9fc;
    border: 1px solid #e8eef5;
    border-radius: 4px;
    padding: 14px 18px;
    .summary-label {
      font-size: 13px;
      color: #8492a6;
      margin-bottom: 6px;
    }
    .summary-value {
      font-size: 24px;
      font-weight: 600;
      color: #303133;
      .unit {
        font-size: 12px;
        font-weight: normal;
        color: #8492a6;
        margin-left: 4px;
      }
    }
    .summary-extra {
      font-size: 12px;
      color: #909399;
      margin-top: 4px;
    }
  }
}
.chart-container {
  position: relative;
  width: 100%;
  border: 1px solid #e8eef5;
  border-radius: 4px;
  .chart {
    width: 100%;
    height: 100%;
  }
  .empty-tip {
    position: absolute;
    top: 50%;
    left: 0;
    right: 0;
    transform: translateY(-50%);
    text-align: center;
    color: #909399;
    font-size: 14px;
  }
}
.percent-text {
  display: inline-block;
  margin-top: 4px;
  font-size: 12px;
  color: #606266;
}
.chain-up {
  color: #f56c6c;
  font-weight: 600;
}
.chain-down {
  color: #67c23a;
  font-weight: 600;
}
</style>
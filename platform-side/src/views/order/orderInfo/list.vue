<template>
  <div class="app-container">
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item>
        <el-input v-model="searchObj.hosname" placeholder="医院名称"/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.outTradeNo" placeholder="预约单号"/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.patientName" placeholder="就诊人名称"/>
      </el-form-item>
      <el-form-item>
        <el-date-picker
          v-model="searchObj.createTimeBegin"
          type="date"
          placeholder="选择开始日期"
          value-format="yyyy-MM-dd"/>
      </el-form-item>
      <el-form-item>
        <el-date-picker
          v-model="searchObj.createTimeEnd"
          type="date"
          placeholder="选择截止日期"
          value-format="yyyy-MM-dd"/>
      </el-form-item>
      <el-form-item>
        <el-date-picker
          v-model="searchObj.reserveDate"
          type="date"
          placeholder="就诊日期"
          value-format="yyyy-MM-dd"/>
      </el-form-item>
      <el-form-item>
        <el-select v-model="searchObj.orderStatus" placeholder="预约状态" class="v-select patient-select">
          <el-option
            v-for="item in statusList"
            :key="item.status"
            :label="item.comment"
            :value="item.status"/>
        </el-select>
      </el-form-item>
      <el-button type="primary" icon="el-icon-search" @click="fetchData()">查询</el-button>
      <el-button type="default" @click="resetData()">清空</el-button>
    </el-form>
    <!-- 列表 -->
    <el-table
      v-loading="listLoading"
      :data="list"
      border
      fit
      highlight-current-row>
      <el-table-column
        label="序号"
        width="60"
        align="center">
        <template slot-scope="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column prop="outTradeNo" label="预约单号" width="160"/>
      <el-table-column prop="hosname" label="医院名称" width="160"/>
      <el-table-column prop="depname" label="科室名称" width="160"/>
      <el-table-column prop="title" label="医生职称"/>
      <el-table-column label="安排时间" width="130">
        <template slot-scope="scope">
          {{ scope.row.reserveDate }} {{ scope.row.reserveTime === 0 ? '上午' : '下午' }}
        </template>
      </el-table-column>
      <el-table-column prop="patientName" label="就诊人"/>
      <el-table-column prop="number" label="预约号序" width="80"/>
      <el-table-column prop="amount" label="挂号费" width="70"/>
      <el-table-column prop="param.orderStatusString" label="预约状态"/>
      <el-table-column prop="createTime" label="创建时间" width="156"/>
      <el-table-column label="操作" width="100" align="center">
        <template slot-scope="scope">
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-view"
            @click="handleDetail(scope.row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页组件 -->
    <el-pagination
      :current-page="page"
      :total="total"
      :page-size="limit"
      :page-sizes="[5, 10, 20, 30, 40, 50, 100]"
      style="padding: 30px 0; text-align: center;"
      layout="sizes, prev, pager, next, jumper, ->, total, slot"
      @current-change="fetchData"
      @size-change="changeSize"
    />
    <!-- 预约挂号详情弹窗 -->
    <el-dialog :visible.sync="detailVisible" title="预约挂号详情" width="720px">
      <div class="detail-row"><span class="detail-label">预约单号：</span>{{ detail.outTradeNo }}</div>
      <div class="detail-row"><span class="detail-label">医院科室：</span>{{ detail.hosname }} / {{ detail.depname }}</div>
      <div class="detail-row"><span class="detail-label">医生职称：</span>{{ detail.title }}</div>
      <div class="detail-row">
        <span class="detail-label">就诊时间：</span>{{ detail.reserveDate }}
        {{ detail.reserveTime === 0 ? '上午' : '下午' }}
      </div>
      <div class="detail-row">
        <span class="detail-label">就诊人：</span>{{ detail.patientName }}（{{ phoneVisible ? detail.patientPhone : maskPhone(detail.patientPhone) }}）
        <el-button
          v-if="detail.patientPhone"
          type="text"
          size="mini"
          class="phone-toggle"
          @click="togglePhone(detail)">{{ phoneVisible ? '隐藏号码' : '显示完整号码' }}</el-button>
      </div>
      <div class="detail-row"><span class="detail-label">预约号序：</span>{{ detail.number }}</div>
      <div class="detail-row"><span class="detail-label">取号时间：</span>{{ detail.fetchTime || '-' }}</div>
      <div class="detail-row"><span class="detail-label">取号地点：</span>{{ detail.fetchAddress || '-' }}</div>
      <div class="detail-row"><span class="detail-label">挂号费：</span>{{ detail.amount ? '￥' + detail.amount : '-' }}</div>
      <div class="detail-row"><span class="detail-label">退号截止：</span>{{ detail.quitTime }}</div>
      <div class="detail-row">
        <span class="detail-label">预约状态：</span>
        <el-tag>{{ detail.param ? detail.param.orderStatusString : '' }}</el-tag>
      </div>
      <div class="detail-row"><span class="detail-label">下单时间：</span>{{ detail.createTime }}</div>
      <span slot="footer">
        <el-button @click="detailVisible = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>
<script>
import orderInfoApi from '@/api/orderInfo'
import { maskPhone } from '@/utils'

export default {
  data() {
    return {
      listLoading: true, // 数据是否正在加载
      list: null, // banner列表
      total: 0, // 数据库中的总记录数
      page: 1, // 默认页码
      limit: 10, // 每页记录数
      searchObj: {}, // 查询表单对象
      statusList: [], // 预约状态字典
      detailVisible: false, // 详情弹窗是否显示
      detail: {}, // 当前预约挂号详情
      phoneVisible: false // 是否显示完整手机号
    }
  },
  // 生命周期函数：内存准备完毕，页面尚未渲染
  created() {
    this.fetchData()
    this.getStatusList()
  },
  methods: {
    maskPhone,

    togglePhone(row) {
      this.phoneVisible = !this.phoneVisible
      if (!this.phoneVisible || !row || !row.patientPhone) {
        return
      }
      this.$message({
        message: '已显示完整手机号，该查看操作已记录',
        type: 'warning',
        duration: 2000
      })
      console.info('[audit] patient-phone-reveal', {
        operator: (this.$store && this.$store.getters && this.$store.getters.name) || 'unknown',
        target: row.patientName,
        outTradeNo: row.outTradeNo,
        time: new Date().toISOString()
      })
    },
    // 当页码发生改变的时候
    changeSize(size) {
      console.log(size)
      this.limit = size
      this.fetchData(1)
    },
    // 加载banner列表数据
    fetchData(page = 1) {
      console.log('翻页。。。' + page)
      // 异步获取远程数据（ajax）
      this.page = page
      orderInfoApi.getPageList(this.page, this.limit, this.searchObj).then(
        response => {
          this.list = response.data.records
          this.total = response.data.total
          // 数据加载并绑定成功
          this.listLoading = false
        }
      )
    },
    getStatusList() {
      orderInfoApi.getStatusList().then(response => {
        this.statusList = response.data
      })
    },
    // 预约挂号详情
    handleDetail(row) {
      orderInfoApi.getOrderInfo(row.id).then(response => {
        this.detail = response.data || {}
        this.phoneVisible = false
        this.detailVisible = true
      })
    },
    // 重置查询表单
    resetData() {
      console.log('重置查询表单')
      this.searchObj = {}
      this.fetchData()
    }
  }
}
</script>
<style scoped>
.detail-row {
  line-height: 30px;
  font-size: 14px;
}
.detail-label {
  display: inline-block;
  width: 90px;
  color: #909399;
}
.phone-toggle {
  margin-left: 8px;
  padding: 0;
  font-size: 12px;
}
</style>

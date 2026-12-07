<template>
  <div class="app-container">
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item label="医院">
        <el-select v-model="searchObj.hoscode" placeholder="请选择医院" filterable clearable>
          <el-option v-for="item in hospitalList" :key="item.hoscode"
                     :label="item.hosname" :value="item.hoscode"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.depname" placeholder="科室名称" clearable/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.docname" placeholder="医生姓名" clearable/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.patientName" placeholder="就诊人姓名" clearable/>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchObj.status" placeholder="请选择" clearable>
          <el-option v-for="item in statusList" :key="item.value"
                     :label="item.label" :value="item.value"/>
        </el-select>
      </el-form-item>
      <el-button type="primary" icon="el-icon-search" @click="fetchData(1)">查询</el-button>
      <el-button @click="resetData()">清空</el-button>
    </el-form>

    <el-table v-loading="listLoading" :data="list" stripe style="width: 100%">
      <el-table-column label="序号" width="60" align="center">
        <template slot-scope="scope">{{ (page - 1) * limit + scope.$index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="consultNo" label="问诊单号" width="190"/>
      <el-table-column prop="hosname" label="医院" width="170" show-overflow-tooltip/>
      <el-table-column prop="depname" label="科室" width="120"/>
      <el-table-column prop="docname" label="医生" width="100"/>
      <el-table-column prop="patientName" label="就诊人" width="100"/>
      <el-table-column prop="symptom" label="病情描述" show-overflow-tooltip/>
      <el-table-column label="问诊费" width="90" align="center">
        <template slot-scope="scope">{{ scope.row.amount ? '￥' + scope.row.amount : '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="statusTag(scope.row.status)">{{ statusName(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170"/>
      <el-table-column label="操作" width="220" align="center">
        <template slot-scope="scope">
          <el-button type="primary" size="mini" @click="handleDetail(scope.row)">处理</el-button>
          <el-button v-if="scope.row.status !== 2" type="success" size="mini"
                     @click="handleComplete(scope.row)">完成</el-button>
          <el-button type="danger" size="mini" @click="handleRemove(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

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

    <el-dialog title="问诊单详情" :visible.sync="dialogVisible" width="760px">
      <div class="detail-row"><span class="detail-label">问诊单号：</span>{{ current.consultNo }}</div>
      <div class="detail-row"><span class="detail-label">医院科室：</span>{{ current.hosname }} / {{ current.depname }}</div>
      <div class="detail-row"><span class="detail-label">接诊医生：</span>{{ current.docname }} {{ current.title }}</div>
      <div class="detail-row">
        <span class="detail-label">就诊人：</span>{{ current.patientName }}
        （{{ current.gender === 1 ? '男' : '女' }}，{{ current.age }} 岁，{{ current.patientPhone }}）
      </div>
      <div class="detail-row"><span class="detail-label">问诊费用：</span>{{ current.amount ? '￥' + current.amount : '-' }}</div>
      <div class="detail-row"><span class="detail-label">当前状态：</span>
        <el-tag :type="statusTag(current.status)">{{ statusName(current.status) }}</el-tag>
      </div>
      <div class="detail-row"><span class="detail-label">提交时间：</span>{{ current.createTime }}</div>

      <el-form label-width="90px" style="margin-top: 16px;">
        <el-form-item label="病情描述">
          <div class="detail-text">{{ current.symptom || '无' }}</div>
        </el-form-item>
        <el-form-item label="病情图片" v-if="current.imageList && current.imageList.length">
          <img v-for="(img, index) in current.imageList" :key="index" :src="img" class="detail-img"/>
        </el-form-item>
        <el-form-item label="医生回复">
          <el-input v-model="current.reply" :rows="4" type="textarea" placeholder="请输入回复内容"/>
        </el-form-item>
        <el-form-item label="取消原因" v-if="current.status === 3">
          <el-input v-model="current.cancelReason" disabled/>
        </el-form-item>
      </el-form>

      <span slot="footer">
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button type="danger" @click="handleCancel(current)">取消问诊</el-button>
        <el-button type="success" @click="handleComplete(current)">完成问诊</el-button>
        <el-button type="primary" @click="saveReply()">保存回复</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import consultationApi from '@/api/consultation'
import hospApi from '@/api/hosp'

export default {
  data() {
    return {
      listLoading: true,
      list: [],
      total: 0,
      page: 1,
      limit: 10,
      searchObj: {},
      hospitalList: [],
      statusList: [
        { value: 0, label: '待接诊' },
        { value: 1, label: '问诊中' },
        { value: 2, label: '已完成' },
        { value: 3, label: '已取消' }
      ],
      dialogVisible: false,
      current: {}
    }
  },

  created() {
    this.fetchHospitalList()
  },

  methods: {
    fetchHospitalList() {
      hospApi.getPageList(1, 100, {}).then(response => {
        this.hospitalList = response.data.content || []
        this.fetchData(1)
      }).catch(() => {
        this.fetchData(1)
      })
    },

    fetchData(page = 1) {
      this.page = page
      this.listLoading = true
      consultationApi.getPageList(this.page, this.limit, this.searchObj).then(response => {
        this.list = response.data.content || []
        this.total = response.data.totalElements || 0
        this.listLoading = false
      }).catch(() => {
        this.listLoading = false
      })
    },

    changeSize(size) {
      this.limit = size
      this.fetchData(1)
    },

    resetData() {
      this.searchObj = {}
      this.fetchData(1)
    },

    statusName(status) {
      const item = this.statusList.find(ele => ele.value === status)
      return item ? item.label : '-'
    },

    statusTag(status) {
      if (status === 0) return 'warning'
      if (status === 1) return ''
      if (status === 2) return 'success'
      return 'info'
    },

    handleDetail(row) {
      consultationApi.getById(row.id).then(response => {
        if (!response.data) {
          this.$message.error('问诊单不存在')
          return
        }
        this.current = response.data
        this.dialogVisible = true
      })
    },

    saveReply() {
      if (!this.current.reply) {
        this.$message.error('请输入回复内容')
        return
      }
      consultationApi.reply(this.current.id, this.current.reply).then(() => {
        this.$message.success('回复成功')
        this.dialogVisible = false
        this.fetchData(this.page)
      })
    },

    handleComplete(row) {
      this.$confirm('确认将该问诊单标记为已完成吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        consultationApi.complete(row.id).then(() => {
          this.$message.success('操作成功')
          this.dialogVisible = false
          this.fetchData(this.page)
        })
      }).catch(() => {})
    },

    handleCancel(row) {
      this.$prompt('请输入取消原因', '取消问诊', {
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      }).then(({ value }) => {
        consultationApi.cancel(row.id, value).then(() => {
          this.$message.success('已取消')
          this.dialogVisible = false
          this.fetchData(this.page)
        })
      }).catch(() => {})
    },

    handleRemove(row) {
      this.$confirm('确认删除该问诊记录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        consultationApi.remove(row.id).then(() => {
          this.$message.success('删除成功')
          this.fetchData(this.page)
        })
      }).catch(() => {})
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
.detail-text {
  white-space: pre-wrap;
  line-height: 22px;
}
.detail-img {
  width: 90px;
  height: 90px;
  object-fit: cover;
  margin-right: 8px;
  border-radius: 4px;
}
</style>
<template>
  <div class="app-container">
    <el-alert
      v-if="pendingCount > 0"
      :title="'当前有 ' + pendingCount + ' 条待接诊问诊请求，请及时接诊处理'"
      :closable="false"
      type="warning"
      show-icon
      class="pending-alert"/>

    <el-form :inline="true" class="demo-form-inline">
      <el-form-item label="医院">
        <el-select
          v-model="searchObj.hoscode"
          placeholder="请选择医院"
          filterable
          clearable
          class="filter-select">
          <el-option
            v-for="item in hospitalList"
            :key="item.hoscode"
            :label="item.hosname"
            :value="item.hoscode"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.depname" placeholder="科室名称" clearable class="filter-input"/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.docname" placeholder="医生姓名" clearable class="filter-input"/>
      </el-form-item>
      <el-form-item>
        <el-input v-model="searchObj.patientName" placeholder="就诊人姓名" clearable class="filter-input"/>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchObj.status" placeholder="请选择" clearable class="filter-select">
          <el-option
            v-for="item in statusList"
            :key="item.value"
            :label="item.label"
            :value="item.value"/>
        </el-select>
      </el-form-item>
      <el-button type="primary" icon="el-icon-search" @click="fetchData(1)">查询</el-button>
      <el-button @click="resetData()">清空</el-button>
    </el-form>

    <el-table v-loading="listLoading" :data="list" stripe style="width: 100%">
      <el-table-column label="序号" width="55" align="center">
        <template slot-scope="scope">{{ (page - 1) * limit + scope.$index + 1 }}</template>
      </el-table-column>
      <el-table-column label="问诊单号" width="180">
        <template slot-scope="scope">
          <span class="col-no">{{ scope.row.consultNo }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="hosname" label="医院" width="125" show-overflow-tooltip/>
      <el-table-column prop="depname" label="科室" width="100"/>
      <el-table-column prop="docname" label="医生" width="80"/>
      <el-table-column prop="patientName" label="就诊人" width="80"/>
      <el-table-column prop="symptom" label="病情描述" min-width="110" show-overflow-tooltip/>
      <el-table-column label="问诊费" width="70" align="center">
        <template slot-scope="scope">{{ scope.row.amount ? '￥' + scope.row.amount : '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80" align="center">
        <template slot-scope="scope">
          <el-tag :type="statusTag(scope.row.status)" size="mini">{{ statusName(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="剩余有效期" width="105" align="center">
        <template slot-scope="scope">
          <span :class="remainClass(scope.row)" class="remain-text">{{ remainText(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="160">
        <template slot-scope="scope">
          <span class="col-time">{{ scope.row.createTime }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center">
        <template slot-scope="scope">
          <div class="op-cell">
            <el-button
              v-if="scope.row.status === 0"
              type="text"
              class="op-btn"
              @click="handleAccept(scope.row)">接诊</el-button>
            <el-button
              v-else-if="scope.row.status === 1"
              type="text"
              class="op-btn"
              @click="handleDetail(scope.row)">回复</el-button>
            <el-button
              v-else
              type="text"
              class="op-btn"
              @click="handleDetail(scope.row, true)">详情</el-button>
            <el-button
              v-if="scope.row.status === 0"
              type="text"
              class="op-btn op-plain"
              @click="handleCancel(scope.row)">取消</el-button>
            <el-button
              v-if="scope.row.status <= 1"
              type="text"
              class="op-btn"
              @click="handleDetail(scope.row, scope.row.status === 1)">详情</el-button>
            <el-button
              v-else
              type="text"
              class="op-btn op-danger"
              @click="handleRemove(scope.row)">删除</el-button>
          </div>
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

    <el-dialog :visible.sync="dialogVisible" title="问诊单详情" width="780px" top="6vh">
      <el-alert
        v-if="current.status === 0"
        :closable="false"
        title="患者已提交问诊请求，正在等待接诊。接诊后即可回复患者。"
        type="warning"
        show-icon
        class="detail-alert"/>
      <el-alert
        v-else-if="current.status === 1"
        :title="'问诊进行中，医生需在接诊后 48 小时内回复患者，回话有效期至 ' + expireText(current) + '，到期系统自动完成订单。'"
        :closable="false"
        type="info"
        show-icon
        class="detail-alert"/>
      <el-alert
        v-else-if="current.status === 2"
        :closable="false"
        title="该问诊已完成，会话记录仅可查看。"
        type="success"
        show-icon
        class="detail-alert"/>
      <el-alert
        v-else
        :closable="false"
        title="该问诊已取消，会话记录仅可查看。"
        type="error"
        show-icon
        class="detail-alert"/>

      <div class="detail-row"><span class="detail-label">问诊单号：</span>{{ current.consultNo }}</div>
      <div class="detail-row"><span class="detail-label">医院科室：</span>{{ current.hosname }} / {{ current.depname }}</div>
      <div class="detail-row"><span class="detail-label">接诊医生：</span>{{ current.docname }} {{ current.title }}</div>
      <div class="detail-row">
        <span class="detail-label">就诊人：</span>{{ current.patientName }}
        （{{ patientInfo(current) }}）
        <el-button
          v-if="current.patientPhone"
          type="text"
          size="mini"
          class="phone-toggle"
          @click="togglePhone(current)">{{ phoneVisible ? '隐藏号码' : '显示完整号码' }}</el-button>
      </div>
      <div class="detail-row"><span class="detail-label">问诊费用：</span>{{ current.amount ? '￥' + current.amount : '-' }}</div>
      <div v-if="current.refundStatus === 1" class="detail-row">
        <span class="detail-label">退费状态：</span>
        <el-tag type="warning" size="mini">已退费</el-tag>
        <span class="refund-time">{{ current.refundTime || '' }}</span>
      </div>
      <div class="detail-row"><span class="detail-label">当前状态：</span>
        <el-tag :type="statusTag(current.status)">{{ statusName(current.status) }}</el-tag>
      </div>
      <div class="detail-row"><span class="detail-label">提交时间：</span>{{ current.createTime }}</div>
      <div class="detail-row"><span class="detail-label">有效期至：</span>{{ expireText(current) }}</div>
      <div v-if="current.acceptTime" class="detail-row"><span class="detail-label">接诊时间：</span>{{ current.acceptTime }}</div>

      <div class="detail-section">
        <div class="section-title">病情描述</div>
        <div class="detail-text">{{ current.symptom || '无' }}</div>
        <div v-if="current.imageList && current.imageList.length" class="detail-imgs">
          <el-image
            v-for="(img, index) in current.imageList"
            :key="index"
            :src="img"
            :preview-src-list="current.imageList"
            fit="cover"
            class="detail-img"/>
        </div>
      </div>

      <div class="detail-section">
        <div class="section-title">会话记录</div>
        <div v-if="messages.length" ref="messageList" class="message-list">
          <div
            v-for="(msg, index) in messages"
            :key="index"
            :class="['message-item', msg.sender === 'doc' ? 'from-doc' : 'from-patient']">
            <div class="message-meta">{{ msg.sender === 'doc' ? '医生' : '患者' }}<span v-if="msg.time"> · {{ msg.time }}</span></div>
            <div v-if="isImageMessage(msg)" class="message-img-wrap">
              <el-image
                :src="messageSrc(msg)"
                :preview-src-list="[messageSrc(msg)]"
                fit="cover"
                class="message-img"/>
            </div>
            <div v-else class="message-text">{{ msg.text }}</div>
          </div>
        </div>
        <div v-else class="detail-empty">暂无会话记录</div>
      </div>

      <div v-if="current.status === 1 && !readonly" class="detail-section">
        <div class="section-title">回复患者</div>
        <el-input
          v-model="replyText"
          :rows="4"
          type="textarea"
          placeholder="请输入回复内容，发送后患者可在小程序端看到"/>
      </div>
      <div v-else-if="current.status === 0 && !readonly" class="detail-tip">请先接诊，接诊后即可回复患者。</div>
      <div v-else-if="current.status === 3" class="detail-section">
        <div class="section-title">取消原因</div>
        <div class="detail-text">{{ current.cancelReason || '未填写' }}</div>
      </div>

      <span slot="footer">
        <el-button
          v-if="!readonly && current.status === 0"
          type="primary"
          @click="handleAccept(current)">接诊</el-button>
        <el-button
          v-if="!readonly && current.status === 1"
          :loading="sending"
          type="primary"
          @click="sendReply">发送</el-button>
        <el-button @click="dialogVisible = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import consultationApi from '@/api/consultation'
import hospApi from '@/api/hosp'
import { maskPhone } from '@/utils'

const DAY = 24 * 60 * 60 * 1000

function pad(value) {
  return value < 10 ? '0' + value : String(value)
}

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
      pendingCount: 0,
      statusList: [
        { value: 0, label: '待接诊' },
        { value: 1, label: '问诊中' },
        { value: 2, label: '已完成' },
        { value: 3, label: '已取消' }
      ],
      dialogVisible: false,
      readonly: false,
      sending: false,
      replyText: '',
      current: {},
      phoneVisible: false // 是否显示完整手机号
    }
  },

  computed: {
    messages() {
      const list = (this.current.messages || []).slice()
      if (list.length === 0 && this.current.reply) {
        list.push({ sender: 'doc', text: this.current.reply, time: '' })
      }
      return list
    }
  },

  created() {
    this.fetchHospitalList()
    this.fetchPendingCount()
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

    fetchPendingCount() {
      consultationApi.pendingCount().then(response => {
        this.pendingCount = Number(response.data) || 0
      }).catch(() => {})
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

    formatDateTime(value) {
      if (!value) return '-'
      const date = new Date(value)
      if (isNaN(date.getTime())) return value
      return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
        `${pad(date.getHours())}:${pad(date.getMinutes())}`
    },

    isImageMessage(msg) {
      if (!msg || typeof msg.text !== 'string') return false
      const text = msg.text.trim()
      if (text.indexOf('data:image') === 0) return true
      if (text.indexOf('http://') === 0 || text.indexOf('https://') === 0) return false
      if (text.length < 200) return false
      return text.indexOf('/9j/') === 0 || text.indexOf('iVBORw0KGgo') === 0
    },

    messageSrc(msg) {
      const text = msg && typeof msg.text === 'string' ? msg.text.trim() : ''
      if (text.indexOf('data:image') === 0) return text
      if (text.indexOf('/9j/') === 0) return 'data:image/jpeg;base64,' + text
      if (text.indexOf('iVBORw0KGgo') === 0) return 'data:image/png;base64,' + text
      return text
    },

    genderText(gender) {
      if (gender === 1) return '男'
      if (gender === 2) return '女'
      return '性别未知'
    },

    patientInfo(row) {
      if (!row) return ''
      const parts = [this.genderText(row.gender)]
      parts.push(row.age ? row.age + ' 岁' : '年龄未知')
      if (row.patientPhone) parts.push(this.phoneVisible ? row.patientPhone : maskPhone(row.patientPhone))
      return parts.join('，')
    },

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
        consultNo: row.consultNo,
        time: new Date().toISOString()
      })
    },

    expireDate(row) {
      if (!row) return null
      if (row.expireTime) {
        const date = new Date(row.expireTime)
        if (!isNaN(date.getTime())) return date
      }
      if (row.status === 1 && row.acceptTime) {
        const accepted = new Date(row.acceptTime)
        if (!isNaN(accepted.getTime())) {
          return new Date(accepted.getTime() + 48 * 60 * 60 * 1000)
        }
      }
      if (row.createTime) {
        const date = new Date(row.createTime)
        if (!isNaN(date.getTime())) {
          return new Date(date.getTime() + 3 * DAY)
        }
      }
      return null
    },

    expireText(row) {
      const date = this.expireDate(row)
      return date ? this.formatDateTime(date) : '-'
    },

    remainText(row) {
      if (row.status >= 2) return '—'
      const date = this.expireDate(row)
      if (!date) return '—'
      const diff = date.getTime() - Date.now()
      if (diff <= 0) return '已过期'
      const days = Math.floor(diff / DAY)
      const hours = Math.floor(diff % DAY / (60 * 60 * 1000))
      return days > 0 ? `${days} 天 ${hours} 时` : `${Math.max(hours, 1)} 小时`
    },

    remainClass(row) {
      if (row.status >= 2) return 'remain-expired'
      const date = this.expireDate(row)
      if (!date) return 'remain-expired'
      const diff = date.getTime() - Date.now()
      if (diff <= 0) return 'remain-expired'
      return diff < DAY ? 'remain-urgent' : ''
    },

    notifyError(error, fallback) {
      if (error === 'error' || (error && error.message === 'error')) {
        return
      }
      this.$message.error((error && error.message) || fallback)
    },

    scrollMessagesToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.messageList
        if (el) {
          el.scrollTop = el.scrollHeight
        }
      })
    },

    loadDetail(id, readonly) {
      return consultationApi.getById(id).then(response => {
        if (!response.data) {
          this.$message.error('问诊单不存在')
          return false
        }
        this.readonly = readonly
        this.current = response.data
        this.scrollMessagesToBottom()
        return true
      })
    },

    handleDetail(row, readonly = false) {
      this.replyText = ''
      this.phoneVisible = false
      this.loadDetail(row.id, readonly).then(ok => {
        if (ok) {
          this.dialogVisible = true
        }
      })
    },

    handleAccept(row) {
      this.$confirm(
        '确认接诊该问诊单吗？接诊后需在 3 天有效期内回复并完成问诊，中途不能自行取消。',
        '接诊确认',
        { confirmButtonText: '确认接诊', cancelButtonText: '取消', type: 'warning' }
      ).then(() => {
        consultationApi.accept(row.id).then(() => {
          this.$message.success('接诊成功，请及时回复患者')
          this.fetchPendingCount()
          if (this.dialogVisible) {
            this.replyText = ''
            this.loadDetail(row.id, false)
          } else {
            this.fetchData(this.page)
          }
        }).catch(error => {
          this.notifyError(error, '接诊失败')
        })
      }).catch(() => {})
    },

    sendReply() {
      const text = (this.replyText || '').trim()
      if (!text) {
        this.$message.error('请输入回复内容')
        return
      }
      this.sending = true
      consultationApi.reply(this.current.id, text).then(() => {
        this.$message.success('发送成功')
        this.replyText = ''
        return this.loadDetail(this.current.id, false)
      }).then(() => {
        this.sending = false
        this.fetchData(this.page)
      }).catch(error => {
        this.sending = false
        this.notifyError(error, '发送失败')
      })
    },

    handleCancel(row) {
      this.$prompt(
        '仅待接诊的问诊单可以取消，取消后患者需重新发起问诊。请输入取消原因：',
        '取消问诊',
        {
          confirmButtonText: '确认取消',
          cancelButtonText: '返回',
          inputPlaceholder: '例如：患者主动撤回、重复提交',
          inputValidator: value => (value ? true : '请填写取消原因')
        }
      ).then(({ value }) => {
        consultationApi.cancel(row.id, value).then(() => {
          this.$message.success('已取消该问诊单')
          this.dialogVisible = false
          this.fetchData(this.page)
          this.fetchPendingCount()
        }).catch(error => {
          this.notifyError(error, '取消失败')
        })
      }).catch(() => {})
    },

    handleRemove(row) {
      this.$confirm(
        '确认删除该问诊记录吗？删除后不可恢复，建议仅用于清理已完成或已取消的历史记录。',
        '删除确认',
        { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
      ).then(() => {
        consultationApi.remove(row.id).then(() => {
          this.$message.success('删除成功')
          this.fetchData(this.page)
        }).catch(error => {
          this.notifyError(error, '删除失败')
        })
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.pending-alert {
  margin-bottom: 14px;
}
.filter-select {
  width: 190px;
}
.filter-input {
  width: 150px;
}
.detail-alert {
  margin-bottom: 14px;
}
.detail-row {
  line-height: 30px;
  font-size: 14px;
}
.detail-label {
  display: inline-block;
  width: 90px;
  color: #909399;
}
.detail-section {
  margin-top: 16px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}
.detail-text {
  white-space: pre-wrap;
  line-height: 22px;
  font-size: 14px;
  color: #606266;
}
.detail-imgs {
  display: flex;
  flex-wrap: wrap;
  margin-top: 10px;
}
.detail-img {
  width: 90px;
  height: 90px;
  object-fit: cover;
  margin-right: 8px;
  margin-bottom: 8px;
  border-radius: 4px;
  cursor: pointer;
}
.detail-empty {
  font-size: 13px;
  color: #c0c4cc;
}
.detail-tip {
  margin-top: 16px;
  padding: 8px 12px;
  font-size: 13px;
  color: #e6a23c;
  background: #fdf6ec;
  border-radius: 4px;
}
.message-list {
  max-height: 260px;
  overflow-y: auto;
  padding: 10px;
  background: #fafafa;
  border: 1px solid #ebeef5;
  border-radius: 6px;
}
.message-item {
  margin-bottom: 10px;
}
.message-meta {
  font-size: 12px;
  color: #909399;
  margin-bottom: 2px;
}
.message-text {
  display: inline-block;
  max-width: 80%;
  padding: 8px 12px;
  border-radius: 6px;
  font-size: 13px;
  line-height: 20px;
  white-space: pre-wrap;
}
.from-patient .message-text {
  background: #f4f4f5;
  color: #303133;
}
.from-doc .message-text {
  background: #ecf5ff;
  color: #409eff;
}
.message-img-wrap {
  display: inline-block;
  max-width: 80%;
}
.message-img {
  width: 160px;
  height: 160px;
  border-radius: 6px;
  cursor: pointer;
}
.remain-expired {
  color: #909399;
}
.remain-urgent {
  color: #f56c6c;
}
.remain-text {
  font-size: 12px;
  white-space: nowrap;
}
.col-no {
  font-size: 13px;
  white-space: nowrap;
}
.col-time {
  font-size: 13px;
  white-space: nowrap;
}
.op-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 190px;
  margin: 0 auto;
}
.op-btn {
  flex: 0 0 auto;
  margin: 0 !important;
}
.op-danger {
  color: #f56c6c;
}
.op-plain {
  color: #e6a23c;
}
.op-success {
  color: #67c23a;
}
.phone-toggle {
  margin-left: 8px;
  padding: 0;
  font-size: 12px;
}
.refund-time {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}
</style>
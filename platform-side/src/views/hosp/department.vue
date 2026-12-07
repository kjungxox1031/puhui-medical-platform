<template>
  <div class="app-container">
    <!--查询表单-->
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item label="医院">
        <el-select v-model="searchObj.hoscode" placeholder="请选择医院" filterable @change="handleHosChange">
          <el-option
            v-for="item in hospitalList"
            :key="item.hoscode"
            :label="item.hosname"
            :value="item.hoscode"/>
        </el-select>
      </el-form-item>

      <el-form-item>
        <el-input v-model="searchObj.depname" placeholder="科室名称" clearable/>
      </el-form-item>

      <el-form-item label="大科室">
        <el-select v-model="searchObj.bigname" placeholder="请选择" clearable>
          <el-option
            v-for="item in bigDeptList"
            :key="item"
            :label="item"
            :value="item"/>
        </el-select>
      </el-form-item>

      <el-form-item label="状态">
        <el-select v-model="searchObj.status" placeholder="请选择" clearable>
          <el-option :value="1" label="启用"/>
          <el-option :value="0" label="停用"/>
        </el-select>
      </el-form-item>

      <el-button type="primary" icon="el-icon-search" @click="fetchData()">查询</el-button>
      <el-button type="default" @click="resetData()">清空</el-button>
    </el-form>

    <!-- 列表 -->
    <el-table
      v-loading="listLoading"
      :data="list"
      stripe
      style="width: 100%">

      <el-table-column
        label="序号"
        width="70"
        align="center">
        <template slot-scope="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>

      <el-table-column prop="depname" label="科室名称" show-overflow-tooltip/>
      <el-table-column prop="bigname" label="大科室" width="120" align="center"/>
      <el-table-column prop="address" label="科室位置" width="140" show-overflow-tooltip/>
      <el-table-column prop="phone" label="联系电话" width="170"/>
      <el-table-column prop="sort" label="排序" width="80" align="center"/>
      <el-table-column label="状态" width="90" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 0 ? 'info' : 'success'">
            {{ scope.row.status === 0 ? '停用' : '启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="动态" width="80" align="center">
        <template slot-scope="scope">
          {{ scope.row.noticeList ? scope.row.noticeList.length : 0 }}
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="170"/>

      <el-table-column label="操作" width="200" align="center">
        <template slot-scope="scope">
          <el-button type="primary" size="mini" @click="handleEdit(scope.row)">编辑信息</el-button>
          <el-button type="success" size="mini" @click="handleDoctors(scope.row)">科室医生</el-button>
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

    <!-- 编辑科室信息弹窗 -->
    <el-dialog :visible.sync="dialogVisible" title="编辑科室信息" width="820px">
      <el-form ref="deptForm" :model="department" label-width="110px">
        <el-form-item label="科室名称">
          <el-input v-model="department.depname" disabled/>
        </el-form-item>
        <el-form-item label="大科室">
          <el-input v-model="department.bigname" disabled/>
        </el-form-item>
        <el-form-item label="科室简介">
          <el-input v-model="department.intro" :rows="5" type="textarea" placeholder="请输入科室简介"/>
        </el-form-item>
        <el-form-item label="特色诊疗">
          <el-input v-model="department.feature" :rows="3" type="textarea" placeholder="请输入科室特色诊疗范围"/>
        </el-form-item>
        <el-form-item label="科室图片">
          <el-input v-model="department.depLogo" placeholder="请输入科室图片地址，留空则展示默认图片"/>
        </el-form-item>
        <el-form-item label="科室位置">
          <el-input v-model="department.address" placeholder="例如：门诊楼5层A区"/>
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="department.phone" placeholder="例如：010-69156114-203"/>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="department.sort" :min="0" :max="9999"/>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="department.status" :active-value="1" :inactive-value="0"/>
        </el-form-item>
        <el-form-item label="科室动态">
          <div v-for="(item, index) in department.noticeList" :key="index" class="notice-item">
            <el-input v-model="item.title" placeholder="动态标题" class="notice-title"/>
            <el-input v-model="item.content" :rows="2" type="textarea" placeholder="动态内容"/>
            <div class="notice-footer">
              <span class="notice-time">{{ item.createTime }}</span>
              <el-button type="danger" size="mini" icon="el-icon-delete" @click="removeNotice(index)">删除</el-button>
            </div>
          </div>
          <el-button type="primary" size="mini" icon="el-icon-plus" @click="addNotice()">添加动态</el-button>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save()">保存</el-button>
      </span>
    </el-dialog>

    <!-- 科室医生弹窗 -->
    <el-dialog :title="doctorTitle" :visible.sync="doctorVisible" width="820px">
      <el-table v-loading="doctorLoading" :data="doctorList" stripe style="width: 100%">
        <el-table-column prop="docname" label="医生姓名" width="120"/>
        <el-table-column prop="title" label="职称" width="130"/>
        <el-table-column prop="skill" label="擅长" show-overflow-tooltip/>
        <el-table-column prop="totalNumber" label="放号总数" width="100" align="center"/>
        <el-table-column prop="availableNumber" label="剩余号源" width="100" align="center"/>
        <el-table-column label="最近出诊" width="130" align="center">
          <template slot-scope="scope">{{ formatDay(scope.row.workDate) }}</template>
        </el-table-column>
      </el-table>
      <span slot="footer">
        <el-button @click="doctorVisible = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import departmentApi from '@/api/department'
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
      bigDeptList: [],

      dialogVisible: false,
      department: { noticeList: [] },

      doctorVisible: false,
      doctorLoading: false,
      doctorTitle: '',
      doctorList: []
    }
  },

  created() {
    this.fetchHospitalList()
  },

  methods: {
    // 获取医院列表，用于切换医院
    fetchHospitalList() {
      hospApi.getPageList(1, 100, {}).then(response => {
        this.hospitalList = response.data.content || []
        if (this.hospitalList.length > 0) {
          this.searchObj.hoscode = this.hospitalList[0].hoscode
          this.fetchBigDeptList()
        }
        this.fetchData()
      })
    },

    // 获取大科室列表
    fetchBigDeptList() {
      if (!this.searchObj.hoscode) {
        this.bigDeptList = []
        return
      }
      departmentApi.getDeptTree(this.searchObj.hoscode).then(response => {
        this.bigDeptList = (response.data || []).map(item => item.depname)
      })
    },

    handleHosChange() {
      this.searchObj.bigname = ''
      this.fetchBigDeptList()
      this.fetchData(1)
    },

    // 获取科室列表
    fetchData(page = 1) {
      this.page = page
      this.listLoading = true
      departmentApi.getPageList(this.page, this.limit, this.searchObj).then(response => {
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
      const hoscode = this.searchObj.hoscode
      this.searchObj = { hoscode: hoscode }
      this.fetchData()
    },

    // 编辑科室信息
    handleEdit(row) {
      departmentApi.get(row.hoscode, row.depcode).then(response => {
        const department = response.data
        if (!department) {
          this.$message.error('科室信息不存在')
          return
        }
        department.noticeList = department.noticeList || []
        this.department = department
        this.dialogVisible = true
      })
    },

    // 新增一条科室动态
    addNotice() {
      this.department.noticeList.push({
        title: '',
        content: '',
        createTime: this.formatDate(new Date())
      })
    },

    removeNotice(index) {
      this.department.noticeList.splice(index, 1)
    },

    formatDate(date) {
      const pad = value => (value < 10 ? '0' + value : value)
      return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) + ' ' +
        pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds())
    },

    // 只保留日期部分
    formatDay(value) {
      if (!value) {
        return ''
      }
      return String(value).substring(0, 10)
    },

    save() {
      const noticeList = this.department.noticeList || []
      for (let i = 0; i < noticeList.length; i++) {
        if (!noticeList[i].title) {
          this.$message.error('科室动态标题不能为空')
          return
        }
        if (!noticeList[i].createTime) {
          noticeList[i].createTime = this.formatDate(new Date())
        }
      }
      departmentApi.update(this.department).then(() => {
        this.$message.success('保存成功')
        this.dialogVisible = false
        this.fetchData(this.page)
      })
    },

    // 科室医生
    handleDoctors(row) {
      this.doctorTitle = row.depname + ' - 医生列表'
      this.doctorVisible = true
      this.doctorLoading = true
      this.doctorList = []
      departmentApi.getDoctors(row.hoscode, row.depcode).then(response => {
        this.doctorList = response.data || []
        this.doctorLoading = false
      }).catch(() => {
        this.doctorLoading = false
      })
    }
  }
}
</script>

<style scoped>
.notice-item {
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  padding: 10px;
  margin-bottom: 10px;
}

.notice-title {
  margin-bottom: 8px;
}

.notice-footer {
  margin-top: 8px;
  text-align: right;
}

.notice-time {
  color: #909399;
  font-size: 12px;
  margin-right: 10px;
}
</style>

<template>
  <div class="app-container">
    <!--查询表单-->
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item label="医院">
        <el-select v-model="searchObj.hoscode" placeholder="请选择医院" filterable clearable @change="handleSearchHosChange">
          <el-option
            v-for="item in hospitalList"
            :key="item.hoscode"
            :label="item.hosname"
            :value="item.hoscode"/>
        </el-select>
      </el-form-item>

      <el-form-item label="科室">
        <el-select v-model="searchObj.depcode" placeholder="请选择科室" filterable clearable>
          <el-option
            v-for="item in searchDeptList"
            :key="item.depcode"
            :label="item.depname"
            :value="item.depcode"/>
        </el-select>
      </el-form-item>

      <el-form-item>
        <el-input v-model="searchObj.docname" placeholder="医生姓名" clearable/>
      </el-form-item>

      <el-form-item label="状态">
        <el-select v-model="searchObj.status" placeholder="请选择" clearable>
          <el-option :value="1" label="启用"/>
          <el-option :value="0" label="停用"/>
        </el-select>
      </el-form-item>

      <el-button type="primary" icon="el-icon-search" @click="fetchData(1)">查询</el-button>
      <el-button type="default" @click="resetData()">清空</el-button>
      <el-button type="success" icon="el-icon-plus" @click="handleAdd()">新增医生</el-button>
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

      <el-table-column prop="docname" label="医生姓名" width="120"/>
      <el-table-column prop="hosname" label="医院" width="180" show-overflow-tooltip/>
      <el-table-column prop="depname" label="科室" width="130"/>
      <el-table-column prop="title" label="职称" width="120"/>
      <el-table-column prop="skill" label="擅长" show-overflow-tooltip/>
      <el-table-column label="挂号费" width="100" align="center">
        <template slot-scope="scope">
          {{ scope.row.amount ? '￥' + scope.row.amount : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="center"/>
      <el-table-column label="状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="mini">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="170"/>

      <el-table-column label="操作" width="230" align="center">
        <template slot-scope="scope">
          <el-button type="primary" size="mini" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button
            v-if="canEditStatus"
            :type="scope.row.status === 1 ? 'warning' : 'success'"
            size="mini"
            @click="changeStatus(scope.row)">
            {{ scope.row.status === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button type="danger" size="mini" @click="handleRemove(scope.row)">删除</el-button>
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

    <!-- 新增/编辑医生弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="720px">
      <el-form ref="doctorForm" :model="doctor" label-width="100px">
        <el-form-item label="医院" required>
          <el-select v-model="doctor.hoscode" placeholder="请选择医院" filterable @change="handleFormHosChange">
            <el-option
              v-for="item in hospitalList"
              :key="item.hoscode"
              :label="item.hosname"
              :value="item.hoscode"/>
          </el-select>
        </el-form-item>
        <el-form-item label="科室" required>
          <el-select v-model="doctor.depcode" placeholder="请选择科室" filterable @change="handleFormDeptChange">
            <el-option
              v-for="item in formDeptList"
              :key="item.depcode"
              :label="item.depname"
              :value="item.depcode"/>
          </el-select>
        </el-form-item>
        <el-form-item label="医生姓名" required>
          <el-input v-model="doctor.docname" placeholder="请输入医生姓名"/>
        </el-form-item>
        <el-form-item label="职称">
          <el-select v-model="doctor.title" placeholder="请选择职称" filterable allow-create>
            <el-option
              v-for="item in titleList"
              :key="item"
              :label="item"
              :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="擅长">
          <el-input v-model="doctor.skill" :rows="3" type="textarea" placeholder="请输入医生擅长领域"/>
        </el-form-item>
        <el-form-item label="医生简介">
          <el-input v-model="doctor.intro" :rows="4" type="textarea" placeholder="请输入医生简介"/>
        </el-form-item>
        <el-form-item label="医生头像">
          <el-input v-model="doctor.avatar" placeholder="请输入头像地址，留空则展示默认头像"/>
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="doctor.phone" placeholder="请输入联系电话"/>
        </el-form-item>
        <el-form-item label="挂号费">
          <el-input-number v-model="doctor.amount" :min="0" :precision="2" :step="1"/>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="doctor.sort" :min="0" :max="9999"/>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
            v-model="doctor.status"
            :active-value="1"
            :inactive-value="0"
            active-text="启用（患者可挂号）"
            inactive-text="停用（不出诊、不可挂号）"
            active-color="#13ce66"
            inactive-color="#ff4949"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save()">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import doctorApi from '@/api/doctor'
import departmentApi from '@/api/department'
import hospApi from '@/api/hosp'
import { hasStatusPermission } from '@/utils/permission'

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
      searchDeptList: [],

      dialogVisible: false,
      dialogTitle: '新增医生',
      doctor: { status: 1, sort: 0, amount: 0 },
      formDeptList: [],
      titleList: ['主任医师', '副主任医师', '主治医师', '住院医师', '主任药师', '主任技师']
    }
  },

  computed: {
    canEditStatus() {
      return hasStatusPermission()
    }
  },

  created() {
    this.fetchHospitalList()
  },

  methods: {
    // 获取医院列表
    fetchHospitalList() {
      hospApi.getPageList(1, 100, {}).then(response => {
        this.hospitalList = response.data.content || []
        this.fetchData(1)
      }).catch(() => {
        this.fetchData(1)
      })
    },

    // 获取指定医院的科室列表
    fetchDeptList(hoscode) {
      if (!hoscode) {
        return []
      }
      const deptList = []
      return departmentApi.getDeptTree(hoscode).then(response => {
        (response.data || []).forEach(bigDept => {
          (bigDept.children || []).forEach(dept => {
            deptList.push({ depcode: dept.depcode, depname: dept.depname })
          })
        })
        return deptList
      })
    },

    handleSearchHosChange() {
      this.searchObj.depcode = ''
      this.searchDeptList = []
      this.fetchDeptList(this.searchObj.hoscode).then(list => {
        this.searchDeptList = list
      })
      this.fetchData(1)
    },

    handleFormHosChange() {
      this.doctor.depcode = ''
      this.doctor.depname = ''
      this.formDeptList = []
      this.fetchDeptList(this.doctor.hoscode).then(list => {
        this.formDeptList = list
      })
      const hospital = this.hospitalList.find(item => item.hoscode === this.doctor.hoscode)
      this.doctor.hosname = hospital ? hospital.hosname : ''
    },

    handleFormDeptChange(depcode) {
      const dept = this.formDeptList.find(item => item.depcode === depcode)
      this.doctor.depname = dept ? dept.depname : ''
    },

    // 获取医生列表
    fetchData(page = 1) {
      this.page = page
      this.listLoading = true
      doctorApi.getPageList(this.page, this.limit, this.searchObj).then(response => {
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
      this.searchDeptList = []
      this.fetchData(1)
    },

    // 新增医生
    handleAdd() {
      this.dialogTitle = '新增医生'
      this.doctor = { status: 1, sort: 0, amount: 0 }
      this.formDeptList = []
      this.dialogVisible = true
    },

    // 编辑医生
    handleEdit(row) {
      this.dialogTitle = '编辑医生信息'
      doctorApi.getById(row.id).then(response => {
        const doctor = response.data
        if (!doctor) {
          this.$message.error('医生信息不存在')
          return
        }
        this.doctor = doctor
        this.formDeptList = []
        this.fetchDeptList(doctor.hoscode).then(list => {
          this.formDeptList = list
        })
        this.dialogVisible = true
      })
    },

    // 修改医生状态（二次确认）
    changeStatus(row) {
      const targetStatus = row.status === 1 ? 0 : 1
      const actionText = targetStatus === 1 ? '启用' : '停用'
      const tip = targetStatus === 1
        ? '启用后该医生将恢复出诊，可正常挂号。'
        : '停用后该医生将不再出诊，且不可被挂号。'
      this.$confirm(`确认${actionText}医生【${row.docname}】吗？${tip}`, '操作确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return doctorApi.updateStatus(row.id, targetStatus).then(() => {
          this.$message.success('医生【' + row.docname + '】已' + actionText)
          this.fetchData(this.page)
        }).catch(() => {
          this.$message.error('状态修改失败，请稍后重试')
        })
      }).catch(() => {})
    },

    // 删除医生
    handleRemove(row) {
      this.$confirm('确认删除医生【' + row.docname + '】吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        doctorApi.remove(row.id).then(() => {
          this.$message.success('删除成功')
          this.fetchData(this.page)
        })
      }).catch(() => {})
    },

    save() {
      if (!this.doctor.hoscode) {
        this.$message.error('请选择医院')
        return
      }
      if (!this.doctor.depcode) {
        this.$message.error('请选择科室')
        return
      }
      if (!this.doctor.docname) {
        this.$message.error('请输入医生姓名')
        return
      }
      const request = this.doctor.id ? doctorApi.update(this.doctor) : doctorApi.save(this.doctor)
      request.then(() => {
        this.$message.success('保存成功')
        this.dialogVisible = false
        this.fetchData(this.page)
      })
    }
  }
}
</script>

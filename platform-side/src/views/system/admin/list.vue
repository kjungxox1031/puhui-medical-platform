<template>
  <div class="app-container">
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item>
        <el-input v-model="searchObj.keyword" placeholder="用户名/姓名/手机号" clearable style="width: 220px"/>
      </el-form-item>
      <el-form-item>
        <el-select v-model="searchObj.roleCode" placeholder="全部角色" clearable style="width: 160px">
          <el-option v-for="item in roleOptions" :key="item.roleCode" :label="item.roleName" :value="item.roleCode"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-select v-model="searchObj.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option label="启用" :value="1"/>
          <el-option label="停用" :value="0"/>
        </el-select>
      </el-form-item>
      <el-button type="primary" icon="el-icon-search" @click="fetchData(1)">查询</el-button>
      <el-button icon="el-icon-refresh" @click="resetData()">重置</el-button>
      <el-button type="success" icon="el-icon-plus" @click="openAdd()">新增账号</el-button>
    </el-form>

    <el-table
      v-loading="listLoading"
      :data="list"
      stripe
      style="width: 100%">

      <el-table-column label="序号" width="60" align="center">
        <template slot-scope="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>

      <el-table-column prop="username" label="登录账号" width="130"/>
      <el-table-column prop="realName" label="姓名" width="100"/>
      <el-table-column prop="roleName" label="角色" width="110"/>
      <el-table-column prop="hospital" label="所属医院" min-width="180" show-overflow-tooltip/>
      <el-table-column prop="phone" label="手机号" width="130"/>
      <el-table-column label="状态" width="80" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="mini">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginTime" label="最后登录" width="160"/>
      <el-table-column prop="createTime" label="创建时间" width="160"/>

      <el-table-column label="操作" width="230" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="openEdit(scope.row)">编辑</el-button>
          <el-button type="text" size="mini" @click="resetPassword(scope.row)">重置密码</el-button>
          <el-button
            v-if="canEditStatus && scope.row.status === 1"
            type="text"
            size="mini"
            class="text-warning"
            @click="lock(scope.row.id, 0)">停用
          </el-button>
          <el-button
            v-if="canEditStatus && scope.row.status === 0"
            type="text"
            size="mini"
            class="text-success"
            @click="lock(scope.row.id, 1)">启用
          </el-button>
          <el-button type="text" size="mini" class="text-danger" @click="removeDataById(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      :current-page="page"
      :page-size="limit"
      :page-sizes="[5, 10, 20, 30, 50]"
      :total="total"
      style="padding: 30px 0; text-align: center;"
      layout="sizes, prev, pager, next, jumper, ->, total"
      @current-change="fetchData"
      @size-change="changeSize"
    />

    <el-dialog :title="form.id ? '编辑管理员账号' : '新增管理员账号'" :visible.sync="dialogVisible" width="560px">
      <el-form ref="dataForm" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="字母、数字或下划线"/>
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入真实姓名"/>
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" prop="password">
          <el-input v-model="form.password" placeholder="默认 123456"/>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入 11 位手机号"/>
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="form.roleCode" placeholder="请选择角色" style="width: 100%">
            <el-option
              v-for="item in roleOptions"
              :key="item.roleCode"
              :label="item.roleName"
              :value="item.roleCode"
              :disabled="item.status === 0"/>
          </el-select>
        </el-form-item>
        <el-form-item label="所属医院">
          <el-select v-model="form.hospital" placeholder="请选择所属医院" style="width: 100%">
            <el-option v-for="item in hospitalOptions" :key="item" :label="item" :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用"/>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="岗位职责、所属窗口等说明"/>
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
  import systemAdminApi from '@/api/systemAdmin'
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
        roleOptions: [],
        hospitalOptions: [],
        dialogVisible: false,
        form: {},
        rules: {
          username: [
            { required: true, message: '请输入登录账号', trigger: 'blur' },
            { pattern: /^[A-Za-z0-9_]{3,20}$/, message: '3-20 位字母、数字或下划线', trigger: 'blur' }
          ],
          realName: [
            { required: true, message: '请输入姓名', trigger: 'blur' }
          ],
          password: [
            { required: true, message: '请输入初始密码', trigger: 'blur' },
            { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }
          ],
          phone: [
            { required: true, message: '请输入手机号', trigger: 'blur' },
            { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
          ],
          roleCode: [
            { required: true, message: '请选择角色', trigger: 'change' }
          ]
        }
      }
    },

    computed: {
      canEditStatus() {
        return hasStatusPermission()
      }
    },

    created() {
      this.fetchData(1)
      this.loadOptions()
    },

    methods: {
      fetchData(page = 1) {
        this.page = page
        this.listLoading = true
        systemAdminApi.getPageList(this.page, this.limit, this.searchObj).then(response => {
          this.list = response.data.records
          this.total = response.data.total
          this.listLoading = false
        }).catch(error => {
          this.listLoading = false
          this.$message.error(error.message || '查询失败')
        })
      },

      loadOptions() {
        systemAdminApi.getRoleOptions().then(response => {
          this.roleOptions = response.data
        })
        systemAdminApi.getHospitalOptions().then(response => {
          this.hospitalOptions = response.data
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

      openAdd() {
        this.form = { status: 1, password: '123456', hospital: '全部医院' }
        this.dialogVisible = true
        this.$nextTick(() => {
          this.$refs.dataForm.clearValidate()
        })
      },

      openEdit(row) {
        this.form = Object.assign({}, row)
        this.dialogVisible = true
        this.$nextTick(() => {
          this.$refs.dataForm.clearValidate()
        })
      },

      save() {
        this.$refs.dataForm.validate(valid => {
          if (!valid) {
            return
          }
          const request = this.form.id ? systemAdminApi.updateAdmin(this.form) : systemAdminApi.saveAdmin(this.form)
          request.then(() => {
            this.$message.success('保存成功')
            this.dialogVisible = false
            this.fetchData(this.page)
          }).catch(error => {
            this.$message.error(error.message || '保存失败')
          })
        })
      },

      resetPassword(row) {
        this.$confirm('确定将账号「' + row.username + '」的密码重置为 123456 吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return systemAdminApi.resetPassword(row.id)
        }).then(() => {
          this.$message.success('密码已重置为 123456')
        }).catch(error => {
          if (error && error.message) {
            this.$message.error(error.message)
          }
        })
      },

      lock(id, status) {
        this.$confirm(status === 0 ? '确定停用该账号吗?' : '确定启用该账号吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return systemAdminApi.lock(id, status)
        }).then(() => {
          this.$message.success('操作成功')
          this.fetchData(this.page)
        }).catch(error => {
          if (error && error.message) {
            this.$message.error(error.message)
          }
        })
      },

      removeDataById(row) {
        this.$confirm('确定删除账号「' + row.username + '」吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return systemAdminApi.deleteAdmin(row.id)
        }).then(() => {
          this.$message.success('删除成功')
          this.fetchData(1)
        }).catch(error => {
          if (error && error.message) {
            this.$message.error(error.message)
          }
        })
      }
    }
  }
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.app-container {
  .el-table {
    .el-button--text {
      padding: 2px 0;
      margin-left: 10px;
      white-space: nowrap;
    }
    .text-warning {
      color: #e6a23c;
    }
    .text-success {
      color: #67c23a;
    }
    .text-danger {
      color: #f56c6c;
    }
  }
}
</style>
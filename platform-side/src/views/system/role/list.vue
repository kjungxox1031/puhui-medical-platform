<template>
  <div class="app-container">
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item>
        <el-input v-model="searchObj.keyword" placeholder="角色名称/角色标识" clearable style="width: 220px"/>
      </el-form-item>
      <el-button type="primary" icon="el-icon-search" @click="fetchData(1)">查询</el-button>
      <el-button icon="el-icon-refresh" @click="resetData()">重置</el-button>
      <el-button type="success" icon="el-icon-plus" @click="openAdd()">新增角色</el-button>
    </el-form>

    <el-table
      v-loading="listLoading"
      :data="list"
      stripe
      style="width: 100%">

      <el-table-column label="序号" width="70" align="center">
        <template slot-scope="scope">
          {{ (page - 1) * limit + scope.$index + 1 }}
        </template>
      </el-table-column>

      <el-table-column prop="roleName" label="角色名称" width="140"/>
      <el-table-column prop="roleCode" label="角色标识" width="160"/>
      <el-table-column prop="dataScope" label="数据范围" width="130"/>
      <el-table-column label="菜单权限" min-width="260">
        <template slot-scope="scope">
          <el-tag
            v-for="item in scope.row.permissions"
            :key="item"
            size="mini"
            style="margin: 2px 4px 2px 0;">
            {{ menuName(item) }}
          </el-tag>
          <span v-if="!scope.row.permissions || scope.row.permissions.length === 0">未分配</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="mini">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170"/>

      <el-table-column label="操作" width="260" align="center">
        <template slot-scope="scope">
          <el-button type="primary" size="mini" icon="el-icon-edit" @click="openEdit(scope.row)">编辑</el-button>
          <el-button
            v-if="canEditStatus && scope.row.status === 1"
            type="warning"
            size="mini"
            icon="el-icon-lock"
            @click="lock(scope.row.id, 0)">停用
          </el-button>
          <el-button
            v-if="canEditStatus && scope.row.status === 0"
            type="success"
            size="mini"
            icon="el-icon-unlock"
            @click="lock(scope.row.id, 1)">启用
          </el-button>
          <el-button type="danger" size="mini" icon="el-icon-delete" @click="removeDataById(scope.row)"/>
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

    <el-dialog :title="form.id ? '编辑角色' : '新增角色'" :visible.sync="dialogVisible" width="600px">
      <el-form ref="dataForm" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="如：挂号员、医生"/>
        </el-form-item>
        <el-form-item label="角色标识" prop="roleCode">
          <el-input v-model="form.roleCode" :disabled="!!form.id" placeholder="如：REGISTRAR"/>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-select v-model="form.dataScope" style="width: 100%">
            <el-option label="全部数据" value="全部数据"/>
            <el-option label="本医院数据" value="本医院数据"/>
            <el-option label="本人数据" value="本人数据"/>
          </el-select>
        </el-form-item>
        <el-form-item label="菜单权限">
          <el-tree
            ref="menuTree"
            :data="menuTree"
            :props="{ label: 'label', children: 'children' }"
            node-key="id"
            show-checkbox
            default-expand-all
            style="border: 1px solid #dcdfe6; border-radius: 4px; padding: 8px; max-height: 300px; overflow: auto; width: 100%;"/>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用"/>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="角色职责说明"/>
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
        menuTree: [],
        dialogVisible: false,
        form: {},
        rules: {
          roleName: [
            { required: true, message: '请输入角色名称', trigger: 'blur' }
          ],
          roleCode: [
            { required: true, message: '请输入角色标识', trigger: 'blur' },
            { pattern: /^[A-Z][A-Z0-9_]{2,20}$/, message: '大写字母开头的字母、数字或下划线', trigger: 'blur' }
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
      this.loadMenuTree()
    },

    methods: {
      fetchData(page = 1) {
        this.page = page
        this.listLoading = true
        systemAdminApi.getRolePageList(this.page, this.limit, this.searchObj).then(response => {
          this.list = response.data.records
          this.total = response.data.total
          this.listLoading = false
        }).catch(error => {
          this.listLoading = false
          this.$message.error(error.message || '查询失败')
        })
      },

      loadMenuTree() {
        systemAdminApi.getMenuTree().then(response => {
          this.menuTree = response.data
        })
      },

      menuName(code) {
        const top = this.menuTree.find(item => item.id === code)
        return top ? top.label : code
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
        this.form = { status: 1, dataScope: '本医院数据', permissions: [] }
        this.dialogVisible = true
        this.$nextTick(() => {
          this.$refs.dataForm.clearValidate()
          this.$refs.menuTree.setCheckedKeys([])
        })
      },

      openEdit(row) {
        this.form = Object.assign({}, row, { permissions: (row.permissions || []).slice() })
        this.dialogVisible = true
        this.$nextTick(() => {
          this.$refs.dataForm.clearValidate()
          this.$refs.menuTree.setCheckedKeys(this.form.permissions)
        })
      },

      save() {
        this.$refs.dataForm.validate(valid => {
          if (!valid) {
            return
          }
          const checked = this.$refs.menuTree.getCheckedKeys()
          const halfChecked = this.$refs.menuTree.getHalfCheckedKeys()
          this.form.permissions = checked.filter(item => halfChecked.indexOf(item) === -1)
          const request = this.form.id ? systemAdminApi.updateRole(this.form) : systemAdminApi.saveRole(this.form)
          request.then(() => {
            this.$message.success('保存成功')
            this.dialogVisible = false
            this.fetchData(this.page)
          }).catch(error => {
            this.$message.error(error.message || '保存失败')
          })
        })
      },

      lock(id, status) {
        this.$confirm(status === 0 ? '确定停用该角色吗?' : '确定启用该角色吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return systemAdminApi.lockRole(id, status)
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
        this.$confirm('确定删除角色「' + row.roleName + '」吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          return systemAdminApi.deleteRole(row.id)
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

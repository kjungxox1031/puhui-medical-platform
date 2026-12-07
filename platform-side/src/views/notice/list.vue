<template>
  <div class="app-container">
    <!--查询表单-->
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item>
        <el-input v-model="searchObj.title" placeholder="公告标题"/>
      </el-form-item>

      <el-form-item label="公告类型">
        <el-select v-model="searchObj.type" placeholder="请选择" clearable>
          <el-option :value="1" label="平台公告"/>
          <el-option :value="2" label="停诊公告"/>
        </el-select>
      </el-form-item>

      <el-form-item label="状态">
        <el-select v-model="searchObj.status" placeholder="请选择" clearable>
          <el-option :value="0" label="未发布"/>
          <el-option :value="1" label="已发布"/>
        </el-select>
      </el-form-item>

      <el-button type="primary" icon="el-icon-search" @click="fetchData()">查询</el-button>
      <el-button type="default" @click="resetData()">清空</el-button>
      <el-button type="success" icon="el-icon-plus" @click="handleAdd()">新增公告</el-button>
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

      <el-table-column prop="title" label="公告标题" show-overflow-tooltip/>
      <el-table-column label="公告类型" width="120" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.type == 1 ? 'primary' : 'warning'">
            {{ scope.row.type == 1 ? '平台公告' : '停诊公告' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="置顶" width="80" align="center">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.isTop == 1" type="danger" size="mini">置顶</el-tag>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status == 1 ? 'success' : 'info'">
            {{ scope.row.status == 1 ? '已发布' : '未发布' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170"/>

      <el-table-column label="操作" width="300" align="center">
        <template slot-scope="scope">
          <el-button type="primary" size="mini" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button
            v-if="scope.row.status != 1"
            type="success"
            size="mini"
            @click="publish(scope.row.id, 1)">发布
          </el-button>
          <el-button
            v-if="scope.row.status == 1"
            type="warning"
            size="mini"
            @click="publish(scope.row.id, 0)">下线
          </el-button>
          <el-button type="danger" size="mini" @click="remove(scope.row.id)">删除</el-button>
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="700px">
      <el-form ref="noticeForm" :model="notice" :rules="rules" label-width="100px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="notice.title" placeholder="请输入公告标题" maxlength="100" show-word-limit/>
        </el-form-item>
        <el-form-item label="公告类型" prop="type">
          <el-radio-group v-model="notice.type">
            <el-radio :label="1">平台公告</el-radio>
            <el-radio :label="2">停诊公告</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input v-model="notice.content" :rows="8" type="textarea" placeholder="请输入公告内容"/>
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-switch v-model="notice.isTop" :active-value="1" :inactive-value="0"/>
        </el-form-item>
        <el-form-item label="是否发布">
          <el-switch v-model="notice.status" :active-value="1" :inactive-value="0"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveOrUpdate()">确定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import noticeApi from '@/api/notice'

export default {
  data() {
    return {
      listLoading: true, // 数据是否正在加载
      list: [], // 公告列表
      total: 0, // 总记录数
      page: 1, // 默认页码
      limit: 10, // 每页记录数
      searchObj: {}, // 查询表单对象

      dialogVisible: false, // 新增/编辑弹窗
      dialogTitle: '新增公告',
      notice: {}, // 表单对象
      rules: {
        title: [
          { required: true, message: '请输入公告标题', trigger: 'blur' }
        ],
        type: [
          { required: true, message: '请选择公告类型', trigger: 'change' }
        ],
        content: [
          { required: true, message: '请输入公告内容', trigger: 'blur' }
        ]
      }
    }
  },

  created() {
    this.fetchData()
  },

  methods: {
    // 获取公告列表
    fetchData(page = 1) {
      this.page = page
      this.listLoading = true
      noticeApi.getPageList(this.page, this.limit, this.searchObj).then(response => {
        this.list = response.data.records
        this.total = response.data.total
        this.listLoading = false
      })
    },

    // 当页码发生改变的时候
    changeSize(size) {
      this.limit = size
      this.fetchData(1)
    },

    // 重置查询表单
    resetData() {
      this.searchObj = {}
      this.fetchData()
    },

    // 新增
    handleAdd() {
      this.dialogTitle = '新增公告'
      this.notice = { type: 1, status: 0, isTop: 0 }
      this.dialogVisible = true
      this.$nextTick(() => {
        this.$refs.noticeForm && this.$refs.noticeForm.clearValidate()
      })
    },

    // 编辑
    handleEdit(row) {
      this.dialogTitle = '编辑公告'
      noticeApi.get(row.id).then(response => {
        this.notice = response.data
        this.dialogVisible = true
        this.$nextTick(() => {
          this.$refs.noticeForm && this.$refs.noticeForm.clearValidate()
        })
      })
    },

    // 保存或更新
    saveOrUpdate() {
      this.$refs.noticeForm.validate(valid => {
        if (!valid) return
        if (this.notice.id) {
          noticeApi.update(this.notice).then(() => {
            this.$message.success('修改成功')
            this.dialogVisible = false
            this.fetchData(this.page)
          })
        } else {
          noticeApi.save(this.notice).then(() => {
            this.$message.success('新增成功')
            this.dialogVisible = false
            this.fetchData(1)
          })
        }
      })
    },

    // 发布/下线
    publish(id, status) {
      const tip = status === 1 ? '确定发布该公告吗?' : '确定下线该公告吗?'
      this.$confirm(tip, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return noticeApi.publish(id, status)
      }).then(() => {
        this.$message.success('操作成功')
        this.fetchData(this.page)
      })
    },

    // 删除
    remove(id) {
      this.$confirm('此操作将永久删除该公告, 是否继续?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        return noticeApi.remove(id)
      }).then(() => {
        this.$message.success('删除成功')
        this.fetchData(this.page)
      })
    }
  }
}
</script>

<style scoped>

</style>

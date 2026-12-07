<template>
  <div class="app-container">
    <!--查询表单-->
    <el-form :inline="true" class="demo-form-inline">
      <el-form-item>
        <el-input v-model="searchObj.keyword" placeholder="姓名/手机"/>
      </el-form-item>

      <el-form-item label="认证状态">
        <el-select v-model="searchObj.authStatusList" placeholder="请选择">
          <el-option label="全部审批记录" value="1,2,-1"/>
          <el-option label="待审批" value="1"/>
          <el-option label="已通过" value="2"/>
          <el-option label="未通过" value="-1"/>
        </el-select>
      </el-form-item>

      <el-form-item label="创建时间">
        <el-date-picker
          v-model="searchObj.createTimeBegin"
          type="datetime"
          placeholder="选择开始时间"
          value-format="yyyy-MM-dd HH:mm:ss"
          default-time="00:00:00"
        />
      </el-form-item>
      至
      <el-form-item>
        <el-date-picker
          v-model="searchObj.createTimeEnd"
          type="datetime"
          placeholder="选择截止时间"
          value-format="yyyy-MM-dd HH:mm:ss"
          default-time="00:00:00"
        />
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

      <el-table-column prop="name" label="姓名"/>
      <el-table-column prop="certificatesType" label="证件类型"/>
      <el-table-column prop="certificatesNo" label="证件号"/>
      <el-table-column label="认证状态" width="120" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.authStatus == 1 ? 'warning' : (scope.row.authStatus == 2 ? 'success' : 'danger')">
            {{ scope.row.param.authStatusString }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间"/>
      <el-table-column prop="updateTime" label="审批时间"/>

      <el-table-column label="操作" width="250" align="center">
        <template slot-scope="scope">
          <router-link :to="'/user/userInfo/show/'+scope.row.id">
            <el-button type="primary" size="mini">查看</el-button>
          </router-link>
          <el-button type="info" size="mini" @click="showAuthLog(scope.row.id)">审批记录</el-button>
          <el-button v-if="scope.row.authStatus == 1" type="primary" size="mini" @click="approval(scope.row.id, 2)">通过</el-button>
          <el-button v-if="scope.row.authStatus == 1" type="danger" size="mini" @click="approval(scope.row.id, -1)">不通过</el-button>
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

    <!-- 认证审批流水 -->
    <el-dialog title="认证审批记录" :visible.sync="authLogVisible" width="620px">
      <el-timeline v-if="authLogList.length > 0">
        <el-timeline-item
          v-for="(item, index) in authLogList"
          :key="index"
          :timestamp="item.createTime"
          placement="top"
          :color="item.authStatus == 2 ? '#67C23A' : (item.authStatus == -1 ? '#F56C6C' : '#E6A23C')">
          <p>{{ item.param.authStatusString }} —— {{ item.remark }}</p>
          <p>认证人：{{ item.name }}，证件号：{{ item.certificatesNo }}</p>
        </el-timeline-item>
      </el-timeline>
      <p v-else>暂无审批记录</p>
    </el-dialog>
  </div>
</template>
<script>
  import userInfoApi from '@/api/userInfo'

  export default {

// 定义数据
    data() {
      return {
        listLoading: true, // 数据是否正在加载
        list: null, // banner列表
        total: 0, // 数据库中的总记录数
        page: 1, // 默认页码
        limit: 10, // 每页记录数
        searchObj: {
          authStatusList: '1,2,-1'
        }, // 查询表单对象
        authLogVisible: false, // 审批流水弹窗
        authLogList: [] // 审批流水数据
      }
    },

// 当页面加载时获取数据
    created() {
      this.fetchData()
    },

    methods: {
      // 调用api层获取数据库中的数据
      fetchData(page = 1) {
        console.log('翻页。。。' + page)
        // 异步获取远程数据（ajax）
        this.page = page
        userInfoApi.getPageList(this.page, this.limit, this.searchObj).then(
          response => {
            this.list = response.data.records
            this.total = response.data.total
            // 数据加载并绑定成功
            this.listLoading = false
          }
        )
      },

      // 当页码发生改变的时候
      changeSize(size) {
        console.log(size)
        this.limit = size
        this.fetchData(1)
      },

      // 重置查询表单
      resetData() {
        console.log('重置查询表单')
        this.searchObj = {
          authStatusList: '1,2,-1'
        }
        this.fetchData()
      },
      // 查看认证审批流水
      showAuthLog(id) {
        userInfoApi.authLogList(id).then(response => {
          this.authLogList = response.data || []
          this.authLogVisible = true
        })
      },
      // 审批
      approval(id, authStatus) {
        // debugger
        this.$confirm('确定该操作吗?', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => { // promise
          // 点击确定，远程调用ajax
          return userInfoApi.approval(id, authStatus)
        }).then((response) => {
          this.fetchData(this.page)
          if (response.code) {
            this.$message({
              type: 'success',
              message: '操作成功!'
            })
          }
        })
      }
    }
  }
</script>

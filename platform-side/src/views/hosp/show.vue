<template>
  <div class="app-container">
    <h4>基本信息</h4>
    <table class="table  table-striped  table-condenseda  table-bordered" width="100%">
      <tbody>
        <tr>
          <th width="15%">医院名称</th>
          <td width="35%"><b style="font-size:  14px">{{ hospital.hosname }}</b> | {{ hospital.param && hospital.param.hostypeString }}</td>
          <th width="15%">医院logo</th>
          <td width="35%">
            <img :src="'data:image/jpeg;base64,'+hospital.logoData" width="80">
          </td>
        </tr>
        <tr>
          <th>医院编码</th>
          <td>{{ hospital.hoscode }}</td>
          <th>医院地址</th>
          <td>{{ hospital.address || (hospital.param && hospital.param.fullAddress) }}</td>
        </tr>
        <tr>
          <th>医院总机</th>
          <td>{{ hospital.phone }}</td>
          <th>邮政编码</th>
          <td>{{ hospital.postcode }}</td>
        </tr>
        <tr>
          <th>急救中心电话</th>
          <td colspan="3">{{ hospital.emergencyPhone }}</td>
        </tr>
        <tr>
          <th>坐车路线</th>
          <td colspan="3" style="white-space: pre-wrap">{{ hospital.route }}</td>
        </tr>
        <tr>
          <th>医院简介</th>
          <td colspan="3">{{ hospital.intro }}</td>
        </tr>
      </tbody>
    </table>

    <h4>预约规则信息</h4>
    <table class="table  table-striped  table-condenseda  table-bordered" width="100%">
      <tbody>
        <tr>
          <th width="15%">预约周期</th>
          <td width="35%">{{ bookingRule.cycle }}天</td>
          <th width="15%">放号时间</th>
          <td width="35%">{{ bookingRule.releaseTime }}</td>
        </tr>
        <tr>
          <th>停挂时间</th>
          <td>{{ bookingRule.stopTime }}</td>
          <th>退号时间</th>
          <td>{{ bookingRule.quitDay === -1 ? '就诊前一工作日' : '就诊当日' }}{{ bookingRule.quitTime }} 前取消</td>
        </tr>
        <tr>
          <th>预约规则</th>
          <td colspan="3">
            <ol>
              <li v-for="item in bookingRule.rule" :key="item">{{ item }}</li>
            </ol>
          </td>
        </tr>
      </tbody>
    </table>

    <el-row>
      <el-button type="primary" @click="handleEdit">编辑基本信息</el-button>
      <el-button @click="back">返回</el-button>
    </el-row>

    <el-dialog :visible.sync="dialogVisible" title="编辑医院基本信息" width="700px">
      <el-form ref="hospitalForm" :model="editForm" label-width="110px">
        <el-form-item label="医院名称">
          <el-input v-model="editForm.hosname" disabled/>
        </el-form-item>
        <el-form-item label="医院地址">
          <el-input v-model="editForm.address" placeholder="请输入医院详细地址"/>
        </el-form-item>
        <el-form-item label="医院总机">
          <el-input v-model="editForm.phone" placeholder="请输入医院总机电话"/>
        </el-form-item>
        <el-form-item label="邮政编码">
          <el-input v-model="editForm.postcode" placeholder="请输入邮政编码"/>
        </el-form-item>
        <el-form-item label="急救中心电话">
          <el-input v-model="editForm.emergencyPhone" placeholder="请输入急救中心电话"/>
        </el-form-item>
        <el-form-item label="坐车路线">
          <el-input v-model="editForm.route" :rows="4" type="textarea" placeholder="请输入交通路线，多行文本将逐条展示"/>
        </el-form-item>
        <el-form-item label="医院简介">
          <el-input v-model="editForm.intro" :rows="6" type="textarea" placeholder="请输入医院简介"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :loading="saving" type="primary" @click="save">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import hospApi from '@/api/hosp'

export default {
  data() {
    return {
      hospital: {}, // 医院信息
      bookingRule: {}, // 预约信息
      dialogVisible: false,
      saving: false,
      editForm: {}
    }
  },
  created() {
    // 获取路由id
    const id = this.$route.params.id
    // 调用方法，根据id查询医院详情
    this.fetchHospDetail(id)
  },
  methods: {
    // 根据id查询医院详情
    fetchHospDetail(id) {
      hospApi.getHospById(id)
        .then(response => {
          this.hospital = response.data.hospital
          this.bookingRule = response.data.bookingRule || {}
        })
    },
    // 编辑医院基本信息
    handleEdit() {
      this.editForm = {
        id: this.hospital.id,
        hosname: this.hospital.hosname,
        address: this.hospital.address,
        phone: this.hospital.phone,
        postcode: this.hospital.postcode,
        emergencyPhone: this.hospital.emergencyPhone,
        route: this.hospital.route,
        intro: this.hospital.intro
      }
      this.dialogVisible = true
    },
    // 保存医院基本信息
    save() {
      this.saving = true
      hospApi.updateHospital(this.editForm)
        .then(() => {
          this.$message.success('修改成功')
          this.dialogVisible = false
          this.saving = false
          this.fetchHospDetail(this.editForm.id)
        })
        .catch(() => {
          this.saving = false
        })
    },
    // 返回医院列表
    back() {
      this.$router.push({ path: '/hospSet/hosp/list' })
    }
  }
}
</script>

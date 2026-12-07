<template>
  <div class="dept-page">
    <HospitalNav :hospital="hospital" :hoscode="hoscode" active="department"/>

    <div class="dept-tabs">
      <div class="dept-tabs-inner">
        <span
          v-for="item in tabs"
          :key="item.key"
          :class="['dept-tab', activeTab === item.key ? 'active' : '']"
          @click="switchTab(item.key)">{{ item.name }}</span>
      </div>
    </div>

    <div class="dept-banner">
      <div class="dept-banner-inner">{{ department.depname || '科室详情' }}</div>
    </div>

    <div class="dept-body">
      <div class="dept-breadcrumb">
        您的位置：<span class="link" @click="goNav">{{ hospital.hosname }} 科室导航</span>
        <span class="sep">&gt;</span>{{ department.depname }}
      </div>

      <!-- 科室介绍 -->
      <div class="intro-card section-intro">
        <div class="intro-image">
          <img :src="deptImage" :alt="department.depname">
          <div class="intro-image-mask">{{ department.depname }}</div>
        </div>
        <div class="intro-content">
          <div class="intro-title">科室介绍</div>
          <div class="intro-tags">
            <span v-if="department.bigname" class="intro-tag">{{ department.bigname }}</span>
            <span v-if="department.address" class="intro-tag">{{ department.address }}</span>
            <span v-if="department.phone" class="intro-tag">{{ department.phone }}</span>
          </div>
          <div class="intro-text">{{ department.intro || '科室简介待完善' }}</div>
          <div v-if="department.feature" class="intro-feature">
            <span class="label">特色诊疗：</span>{{ department.feature }}
          </div>
          <div class="intro-actions">
            <el-button type="primary" size="small" @click="goSchedule()">预约挂号</el-button>
            <el-button size="small" @click="goNavigation">查看科室位置</el-button>
          </div>
        </div>
      </div>

      <!-- 科室动态 -->
      <div class="section section-news">
        <div class="section-head">
          <div class="section-title">科室动态</div>
          <div class="section-more" v-if="noticeList.length > 3">查看更多 &gt;</div>
        </div>
        <div v-if="noticeList.length > 0" class="news-grid">
          <div v-for="(item, index) in noticeList" :key="index" class="news-item">
            <div class="news-cover">{{ department.depname }}</div>
            <div class="news-body">
              <div class="news-title">{{ item.title }}</div>
              <div class="news-content">{{ item.content }}</div>
              <div class="news-date">{{ formatDate(item.createTime) }}</div>
            </div>
          </div>
        </div>
        <div v-else class="empty">暂无科室动态</div>
      </div>

      <!-- 医生介绍 -->
      <div class="section section-doctors">
        <div class="section-head">
          <div class="section-title">医生介绍</div>
          <div class="section-more">共 {{ doctorList.length }} 位出诊医生</div>
        </div>
        <div v-if="doctorList.length > 0" class="doctor-grid">
          <div v-for="doctor in doctorList" :key="doctor.docname" class="doctor-item">
            <div class="doctor-avatar">{{ doctor.docname.substring(0, 1) }}</div>
            <div class="doctor-name">{{ doctor.docname }}</div>
            <div class="doctor-title">{{ doctor.title || '医师' }}</div>
            <div class="doctor-skill">{{ doctor.skill || '擅长：详见出诊信息' }}</div>
            <div class="doctor-meta">
              <span>剩余号源 {{ doctor.availableNumber }}</span>
              <span v-if="doctor.workDate">{{ formatDate(doctor.workDate) }}</span>
            </div>
            <el-button type="primary" size="mini" plain @click="goSchedule()">查看排班</el-button>
          </div>
        </div>
        <div v-else class="empty">暂无出诊医生</div>
      </div>
    </div>

    <HospitalQuickNav :hoscode="hoscode" active="department"/>
  </div>
</template>

<script>
  import hospitalApi from '@/api/hosp'
  import departmentApi from '@/api/department'
  import defaultDeptImage from '~/assets/images/web-banner1.png'

  export default {
    asyncData({ params }) {
      const hoscode = params.hoscode
      const depcode = params.depcode
      return Promise.all([
        departmentApi.getDetail(hoscode, depcode).catch(() => ({ data: {} })),
        departmentApi.getDoctors(hoscode, depcode).catch(() => ({ data: [] })),
        hospitalApi.show(hoscode).catch(() => ({ data: {} }))
      ]).then(([detailResponse, doctorResponse, hospitalResponse]) => {
        return {
          hoscode: hoscode,
          depcode: depcode,
          department: detailResponse.data || {},
          doctorList: doctorResponse.data || [],
          hospital: (hospitalResponse.data && hospitalResponse.data.hospital) || {}
        }
      })
    },

    data() {
      return {
        hoscode: null,
        depcode: null,
        department: {},
        doctorList: [],
        hospital: {},
        activeTab: 'intro',
        tabs: [
          {key: 'intro', name: '科室介绍'},
          {key: 'news', name: '科室动态'},
          {key: 'doctors', name: '医生介绍'}
        ]
      }
    },

    computed: {
      noticeList() {
        const list = this.department.noticeList || []
        return list.slice().sort((a, b) => {
          if (!a.createTime) {
            return 1
          }
          if (!b.createTime) {
            return -1
          }
          return String(b.createTime).localeCompare(String(a.createTime))
        })
      },

      deptImage() {
        return this.department.depLogo ? this.department.depLogo : defaultDeptImage
      }
    },

    methods: {
      switchTab(key) {
        this.activeTab = key
        const el = document.querySelector('.section-' + key)
        if (el) {
          el.scrollIntoView({behavior: 'smooth', block: 'start'})
        }
      },

      goNav() {
        window.location.href = '/department/' + this.hoscode
      },

      goNavigation() {
        window.location.href = '/hospital/navigation/' + this.hoscode + '?tab=layout'
      },

      goSchedule() {
        window.location.href = '/hospital/schedule?hoscode=' + this.hoscode + '&depcode=' + this.depcode
      },

      formatDate(value) {
        if (!value) {
          return ''
        }
        return String(value).substring(0, 10)
      }
    }
  }
</script>

<style scoped>
  .dept-page {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .dept-tabs {
    background: #fff;
    border-bottom: 1px solid #e6eeed;
  }

  .dept-tabs-inner {
    width: 1200px;
    margin: 0 auto;
    display: flex;
  }

  .dept-tab {
    padding: 16px 30px;
    font-size: 16px;
    color: #4c5f5d;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all .2s;
  }

  .dept-tab:hover {
    color: #0f8b7f;
  }

  .dept-tab.active {
    color: #0f8b7f;
    font-weight: bold;
    border-bottom-color: #0f8b7f;
  }

  .dept-banner {
    height: 150px;
    background: linear-gradient(120deg, #0a6f66 0%, #12988a 60%, #0d7f74 100%);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .dept-banner-inner {
    color: #fff;
    font-size: 30px;
    font-weight: bold;
    letter-spacing: 8px;
  }

  .dept-body {
    width: 1200px;
    margin: 0 auto;
  }

  .dept-breadcrumb {
    padding: 16px 0;
    font-size: 14px;
    color: #7f918f;
  }

  .dept-breadcrumb .link {
    color: #0f8b7f;
    cursor: pointer;
  }

  .dept-breadcrumb .sep {
    margin: 0 8px;
  }

  .intro-card {
    display: flex;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 26px;
  }

  .intro-image {
    position: relative;
    width: 400px;
    height: 250px;
    flex-shrink: 0;
    overflow: hidden;
    background: #0f8b7f;
  }

  .intro-image img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .intro-image-mask {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    padding: 8px 14px;
    font-size: 13px;
    color: #fff;
    background: linear-gradient(transparent, rgba(0, 0, 0, .55));
  }

  .intro-content {
    flex: 1;
    padding-left: 28px;
  }

  .intro-title {
    font-size: 22px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 2px;
  }

  .intro-tags {
    margin-top: 12px;
  }

  .intro-tag {
    display: inline-block;
    padding: 2px 10px;
    margin: 0 8px 6px 0;
    font-size: 12px;
    color: #0f8b7f;
    background: #eef8f6;
    border: 1px solid #cfe6e1;
    border-radius: 2px;
  }

  .intro-text {
    margin-top: 14px;
    font-size: 14px;
    line-height: 26px;
    color: #4c5f5d;
    max-height: 120px;
    overflow-y: auto;
  }

  .intro-feature {
    margin-top: 10px;
    font-size: 14px;
    line-height: 24px;
    color: #4c5f5d;
  }

  .intro-feature .label {
    color: #0f8b7f;
  }

  .intro-actions {
    margin-top: 18px;
  }

  .section {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 26px;
    margin-top: 20px;
  }

  .section-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;
  }

  .section-title {
    position: relative;
    font-size: 22px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 3px;
    padding-left: 14px;
  }

  .section-title::before {
    content: '';
    position: absolute;
    left: 0;
    top: 6px;
    width: 4px;
    height: 18px;
    background: #0f8b7f;
    border-radius: 2px;
  }

  .section-more {
    font-size: 13px;
    color: #8a9b99;
  }

  .news-grid {
    display: flex;
    flex-wrap: wrap;
  }

  .news-item {
    width: 218px;
    margin: 0 20px 20px 0;
    border: 1px solid #eef3f1;
    transition: all .2s;
  }

  .news-item:hover {
    border-color: #bfe3de;
    box-shadow: 0 6px 18px rgba(15, 139, 127, .1);
  }

  .news-cover {
    height: 120px;
    background: linear-gradient(120deg, #12988a, #0a6f66);
    color: rgba(255, 255, 255, .85);
    font-size: 15px;
    letter-spacing: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    text-align: center;
    padding: 0 16px;
  }

  .news-body {
    padding: 14px 16px 16px;
  }

  .news-title {
    font-size: 14px;
    line-height: 20px;
    color: #1c2b2a;
    height: 40px;
    overflow: hidden;
  }

  .news-content {
    margin-top: 8px;
    font-size: 12px;
    line-height: 20px;
    color: #8a9b99;
    height: 40px;
    overflow: hidden;
  }

  .news-date {
    margin-top: 12px;
    font-size: 12px;
    color: #0f8b7f;
  }

  .doctor-grid {
    display: flex;
    flex-wrap: wrap;
  }

  .doctor-item {
    width: 178px;
    margin: 0 20px 20px 0;
    padding: 20px 16px;
    text-align: center;
    border: 1px solid #eef3f1;
    transition: all .2s;
  }

  .doctor-item:hover {
    border-color: #bfe3de;
    box-shadow: 0 6px 18px rgba(15, 139, 127, .1);
    transform: translateY(-2px);
  }

  .doctor-avatar {
    width: 74px;
    height: 74px;
    line-height: 74px;
    margin: 0 auto;
    border-radius: 50%;
    background: linear-gradient(135deg, #12988a, #0a6f66);
    color: #fff;
    font-size: 26px;
  }

  .doctor-name {
    margin-top: 12px;
    font-size: 16px;
    font-weight: bold;
    color: #1c2b2a;
  }

  .doctor-title {
    margin-top: 4px;
    font-size: 12px;
    color: #0f8b7f;
  }

  .doctor-skill {
    margin-top: 10px;
    font-size: 12px;
    line-height: 20px;
    color: #8a9b99;
    height: 40px;
    overflow: hidden;
  }

  .doctor-meta {
    margin-top: 8px;
    font-size: 12px;
    color: #9aaba8;
  }

  .doctor-meta span + span {
    margin-left: 6px;
  }

  .doctor-item .el-button {
    margin-top: 12px;
  }

  .empty {
    text-align: center;
    color: #9aaba8;
    padding: 50px 0;
    font-size: 14px;
  }
</style>
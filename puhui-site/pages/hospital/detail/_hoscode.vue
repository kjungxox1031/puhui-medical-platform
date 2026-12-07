<template>
  <div class="detail-page">
    <HospitalNav :hospital="hospital" :hoscode="hoscode" active="detail"/>

    <div class="detail-banner">
      <div class="detail-banner-inner">
        <div class="detail-banner-title">医院详情</div>
        <div class="detail-banner-sub">{{ hospital.hosname }}</div>
      </div>
    </div>

    <div class="detail-body">
      <div class="detail-breadcrumb">
        您的位置：<span class="link" @click="goHospital">{{ hospital.hosname }}</span>
        <span class="sep">&gt;</span>医院详情
      </div>

      <div class="detail-card">
        <div class="detail-head">
          <img v-if="hospital.logoData" class="detail-logo"
               :src="'data:image/jpeg;base64,'+hospital.logoData" :alt="hospital.hosname">
          <div class="detail-head-text">
            <div class="detail-name">{{ hospital.hosname }}</div>
            <div class="detail-sub">
              <span v-if="hospital.param && hospital.param.hostypeString">{{ hospital.param.hostypeString }}</span>
              <span class="dot">|</span>
              <span>医院详情</span>
            </div>
          </div>
          <div class="detail-actions">
            <el-button type="primary" size="small" @click="goBooking">预约挂号</el-button>
            <el-button size="small" @click="goNavigation">医院导航</el-button>
          </div>
        </div>

        <div class="detail-info">
          <div class="info-row" v-if="hospital.address">
            <div class="info-label">医院地址</div>
            <div class="info-value">{{ hospital.address }}</div>
          </div>
          <div class="info-row" v-if="hospital.phone">
            <div class="info-label">医院总机</div>
            <div class="info-value">{{ hospital.phone }}</div>
          </div>
          <div class="info-row" v-if="hospital.postcode">
            <div class="info-label">邮政编码</div>
            <div class="info-value">{{ hospital.postcode }}</div>
          </div>
          <div class="info-row" v-if="hospital.emergencyPhone">
            <div class="info-label">急救中心</div>
            <div class="info-value">{{ hospital.emergencyPhone }}</div>
          </div>
        </div>
      </div>

      <div class="detail-section">
        <div class="section-title"><span class="bar"/>医院介绍</div>
        <div class="section-text">{{ hospital.intro || '医院介绍待完善' }}</div>
      </div>

      <div class="detail-section">
        <div class="section-title"><span class="bar"/>交通路线</div>
        <div v-if="routeList.length > 0" class="route-list">
          <div class="route-item" v-for="(item, index) in routeList" :key="index">
            <div class="route-icon">{{ item.type }}</div>
            <div class="route-text">{{ item.text }}</div>
          </div>
        </div>
        <div v-else class="empty">暂无交通路线信息</div>
        <div class="route-more">
          <span class="link" @click="goNavigation">查看院区位置与楼栋布局 &gt;</span>
        </div>
      </div>
    </div>

    <HospitalQuickNav :hoscode="hoscode" active="detail"/>
  </div>
</template>

<script>
  import hospitalApi from '@/api/hosp'

  export default {
    data() {
      return {
        hoscode: null,
        hospital: {
          param: {}
        }
      }
    },

    computed: {
      routeList() {
        const route = this.hospital.route || ''
        if (!route) {
          return []
        }
        return route.split('\n')
          .map(item => item.trim())
          .filter(item => item.length > 0)
          .map(item => {
            let type = '公交'
            if (item.indexOf('地铁') !== -1) {
              type = '地铁'
            } else if (item.indexOf('自驾') !== -1) {
              type = '自驾'
            }
            return {type: type, text: item}
          })
      }
    },

    created() {
      this.hoscode = this.$route.params.hoscode
      hospitalApi.show(this.hoscode).then(response => {
        this.hospital = response.data.hospital || {}
      })
    },

    methods: {
      goHospital() {
        window.location.href = '/hospital/' + this.hoscode
      },

      goBooking() {
        window.location.href = '/hospital/' + this.hoscode
      },

      goNavigation() {
        window.location.href = '/hospital/navigation/' + this.hoscode
      }
    }
  }
</script>

<style scoped>
  .detail-page {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .detail-banner {
    background: linear-gradient(120deg, #0a6f66 0%, #12988a 60%, #0d7f74 100%);
  }

  .detail-banner-inner {
    width: 1200px;
    margin: 0 auto;
    padding: 40px 0;
    text-align: center;
    color: #fff;
  }

  .detail-banner-title {
    font-size: 32px;
    font-weight: bold;
    letter-spacing: 8px;
  }

  .detail-banner-sub {
    margin-top: 12px;
    font-size: 14px;
    opacity: .85;
  }

  .detail-body {
    width: 1200px;
    margin: 0 auto;
  }

  .detail-breadcrumb {
    padding: 16px 0;
    font-size: 14px;
    color: #7f918f;
  }

  .detail-breadcrumb .link {
    color: #0f8b7f;
    cursor: pointer;
  }

  .detail-breadcrumb .sep {
    margin: 0 8px;
  }

  .detail-card {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 24px 28px;
  }

  .detail-head {
    display: flex;
    align-items: center;
    padding-bottom: 20px;
    border-bottom: 1px solid #eef3f1;
  }

  .detail-logo {
    width: 80px;
    height: 80px;
    border-radius: 50%;
    object-fit: cover;
    border: 1px solid #e6eeed;
  }

  .detail-head-text {
    flex: 1;
    padding-left: 18px;
  }

  .detail-name {
    font-size: 26px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 1px;
  }

  .detail-sub {
    margin-top: 8px;
    font-size: 13px;
    color: #8a9b99;
  }

  .detail-sub .dot {
    margin: 0 8px;
    opacity: .5;
  }

  .detail-info {
    padding-top: 8px;
  }

  .info-row {
    display: flex;
    padding: 10px 0;
    border-bottom: 1px dashed #eef3f1;
    font-size: 14px;
  }

  .info-label {
    width: 90px;
    color: #7f918f;
    flex-shrink: 0;
  }

  .info-value {
    flex: 1;
    color: #33413f;
    line-height: 22px;
  }

  .detail-section {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 24px 28px;
    margin-top: 18px;
  }

  .section-title {
    display: flex;
    align-items: center;
    font-size: 20px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 2px;
    margin-bottom: 16px;
  }

  .section-title .bar {
    width: 4px;
    height: 18px;
    background: #0f8b7f;
    border-radius: 2px;
    margin-right: 10px;
  }

  .section-text {
    font-size: 14px;
    line-height: 28px;
    color: #4c5f5d;
    text-indent: 2em;
  }

  .route-item {
    display: flex;
    padding: 10px 0;
    border-bottom: 1px dashed #eef3f1;
  }

  .route-icon {
    width: 46px;
    height: 24px;
    line-height: 22px;
    text-align: center;
    font-size: 12px;
    color: #0f8b7f;
    border: 1px solid #bfe3de;
    border-radius: 3px;
    background: #eef8f6;
    margin-right: 14px;
    flex-shrink: 0;
  }

  .route-text {
    font-size: 14px;
    line-height: 24px;
    color: #4c5f5d;
  }

  .route-more {
    margin-top: 16px;
    text-align: right;
    font-size: 13px;
  }

  .route-more .link {
    color: #0f8b7f;
    cursor: pointer;
  }

  .empty {
    text-align: center;
    color: #9aaba8;
    padding: 30px 0;
    font-size: 14px;
  }
</style>
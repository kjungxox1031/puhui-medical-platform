<template>
  <div class="notice-page">
    <HospitalNav :hospital="hospital" :hoscode="hoscode" active="notice"/>

    <div class="notice-banner">
      <div class="notice-banner-inner">
        <div class="notice-banner-title">预约须知</div>
        <div class="notice-banner-sub">{{ hospital.hosname }} · 预约挂号须知</div>
      </div>
    </div>

    <div class="notice-body">
      <div class="notice-breadcrumb">
        您的位置：<span class="link" @click="goHospital">{{ hospital.hosname }}</span>
        <span class="sep">&gt;</span>预约须知
      </div>

      <div class="notice-card">
        <div class="notice-title">{{ hospital.hosname }}预约挂号须知</div>
        <p class="notice-lead">为方便您早日就医康复，请您认真阅读预约挂号须知：</p>

        <h4>一、预约实名制</h4>
        <p>统一平台电话预约和网上预约挂号均采取实名制注册预约，请您如实提供就诊人员的真实姓名、有效证件号（身份证、护照）、性别、手机号码、社保卡号等基本信息。</p>

        <h4>二、预约挂号</h4>
        <p>按照统一平台要求，预约挂号规则如下：</p>
        <ul>
          <li>在同一自然日，同一医院，同一科室，同一就诊单元，同一就诊人，可以预约最多 1 个号源；</li>
          <li>在同一自然周，同一就诊人，可以预约最多 8 个号源；</li>
          <li>在同一自然月，同一就诊人，可以预约最多 12 个号源；</li>
          <li>在同一自然季度，同一就诊人，可以预约最多 24 个号源。</li>
        </ul>

        <h4>三、取消预约</h4>
        <p>已完成预约的号源，如需办理退号，请至少在就诊前一工作日 {{ quitTime }} 前通过网站、微信公众号等预约渠道进行取消预约。</p>

        <h4>四、爽约处理</h4>
        <p>如预约成功后患者未能按时就诊且不办理取消预约号视为爽约，同一患者在自然年内爽约规则如下：</p>
        <ul>
          <li>累计爽约 3 次，自 3 次爽约日起，90 天内不允许通过平台进行预约挂号；</li>
          <li>累计爽约 6 次，自 6 次爽约日起，180 天内不允许通过平台进行预约挂号。</li>
        </ul>

        <div class="notice-actions">
          <el-button type="primary" size="small" @click="goBooking">前往预约挂号</el-button>
          <el-button size="small" @click="goNavigation">查看医院导航</el-button>
        </div>
      </div>
    </div>

    <HospitalQuickNav :hoscode="hoscode" active="notice"/>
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
        },
        bookingRule: {}
      }
    },

    computed: {
      quitTime() {
        return this.bookingRule.quitTime || '14:00'
      }
    },

    created() {
      this.hoscode = this.$route.params.hoscode
      hospitalApi.show(this.hoscode).then(response => {
        this.hospital = response.data.hospital || {}
        this.bookingRule = response.data.bookingRule || {}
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
  .notice-page {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .notice-banner {
    background: linear-gradient(120deg, #0a6f66 0%, #12988a 60%, #0d7f74 100%);
  }

  .notice-banner-inner {
    width: 1200px;
    margin: 0 auto;
    padding: 40px 0;
    text-align: center;
    color: #fff;
  }

  .notice-banner-title {
    font-size: 32px;
    font-weight: bold;
    letter-spacing: 8px;
  }

  .notice-banner-sub {
    margin-top: 12px;
    font-size: 14px;
    opacity: .85;
  }

  .notice-body {
    width: 1200px;
    margin: 0 auto;
  }

  .notice-breadcrumb {
    padding: 16px 0;
    font-size: 14px;
    color: #7f918f;
  }

  .notice-breadcrumb .link {
    color: #0f8b7f;
    cursor: pointer;
  }

  .notice-breadcrumb .sep {
    margin: 0 8px;
  }

  .notice-card {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 36px 48px;
  }

  .notice-title {
    text-align: center;
    font-size: 24px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 2px;
    padding-bottom: 22px;
    border-bottom: 1px solid #eef3f1;
    margin-bottom: 22px;
  }

  .notice-lead {
    font-size: 15px;
    line-height: 28px;
    color: #33413f;
  }

  .notice-card h4 {
    margin: 22px 0 10px;
    font-size: 16px;
    color: #0f8b7f;
    padding-left: 12px;
    border-left: 3px solid #0f8b7f;
  }

  .notice-card p {
    font-size: 14px;
    line-height: 28px;
    color: #4c5f5d;
  }

  .notice-card ul {
    margin: 8px 0 0;
    padding-left: 22px;
    font-size: 14px;
    line-height: 28px;
    color: #4c5f5d;
  }

  .notice-actions {
    margin-top: 28px;
    padding-top: 22px;
    border-top: 1px solid #eef3f1;
  }
</style>
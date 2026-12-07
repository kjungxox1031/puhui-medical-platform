<template>
  <div class="hosp-nav">
    <div class="hosp-nav-top">
      <div class="hosp-nav-brand" @click="go('booking')">
        <img class="hosp-nav-logo" v-if="hospital.logoData" :src="'data:image/jpeg;base64,'+hospital.logoData" :alt="hospital.hosname">
        <div class="hosp-nav-name-wrapper">
          <div class="hosp-nav-name">{{ hospital.hosname || '医院预约挂号平台' }}</div>
          <div class="hosp-nav-desc">
            <span>三级甲等综合医院</span>
            <span class="dot">|</span>
            <span>在线预约挂号</span>
            <span class="dot">|</span>
            <span>科室导航</span>
          </div>
        </div>
      </div>
      <div class="hosp-nav-actions">
        <div class="hosp-nav-btn primary" @click="goSite">返回主站</div>
        <div class="hosp-nav-btn" @click="go('department')">科室导航</div>
        <div class="hosp-nav-btn" @click="go('booking')">返回主页</div>
      </div>
    </div>
  </div>
</template>

<script>
  export default {
    props: {
      hospital: {
        type: Object,
        default() {
          return {}
        }
      },
      hoscode: {
        type: String,
        default: ''
      },
      active: {
        type: String,
        default: 'booking'
      }
    },
    data() {
      return {}
    },
    methods: {
      goSite() {
        window.location.href = '/'
      },
      go(key) {
        if (!this.hoscode) {
          return
        }
        let url = '/hospital/' + this.hoscode
        if (key === 'department') {
          url = '/department/' + this.hoscode
        } else if (key === 'navigation') {
          url = '/hospital/navigation/' + this.hoscode
        } else if (key === 'detail') {
          url = '/hospital/detail/' + this.hoscode
        } else if (key === 'notice') {
          url = '/hospital/notice/' + this.hoscode
        }
        window.location.href = url
      }
    }
  }
</script>

<style scoped>
  .hosp-nav {
    background: #fff;
    border-bottom: 1px solid #e6eeed;
  }

  .hosp-nav-top {
    width: 1200px;
    margin: 0 auto;
    padding: 16px 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .hosp-nav-brand {
    display: flex;
    align-items: center;
    cursor: pointer;
  }

  .hosp-nav-logo {
    width: 54px;
    height: 54px;
    border-radius: 50%;
    object-fit: cover;
    border: 1px solid #e6eeed;
  }

  .hosp-nav-name-wrapper {
    padding-left: 14px;
  }

  .hosp-nav-name {
    font-size: 24px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 1px;
  }

  .hosp-nav-desc {
    margin-top: 6px;
    font-size: 12px;
    color: #7f918f;
  }

  .hosp-nav-desc .dot {
    margin: 0 8px;
    color: #d3dedc;
  }

  .hosp-nav-actions {
    display: flex;
    align-items: center;
  }

  .hosp-nav-btn {
    min-width: 92px;
    height: 36px;
    line-height: 34px;
    text-align: center;
    font-size: 14px;
    border: 1px solid #0f8b7f;
    color: #0f8b7f;
    border-radius: 3px;
    margin-left: 12px;
    cursor: pointer;
    transition: all .2s;
  }

  .hosp-nav-btn.primary {
    background: #0f8b7f;
    color: #fff;
  }

  .hosp-nav-btn:hover {
    opacity: .85;
  }
</style>
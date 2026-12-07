<template>
  <div class="quick-nav" v-if="hoscode">
    <div class="quick-nav-item" v-for="item in items" :key="item.key" @click="go(item)">
      <i :class="item.icon"/>
      <span class="quick-nav-label">{{ item.name }}</span>
    </div>
    <div class="quick-nav-item back-top" @click="backTop">
      <i class="el-icon-caret-top"/>
      <span class="quick-nav-label">顶部</span>
    </div>
  </div>
</template>

<script>
  export default {
    props: {
      hoscode: {
        type: String,
        default: ''
      },
      active: {
        type: String,
        default: ''
      }
    },

    data() {
      return {
        items: [
          {key: 'booking', name: '预约挂号', icon: 'el-icon-date', url: '/hospital/'},
          {key: 'department', name: '科室导航', icon: 'el-icon-menu', url: '/department/'},
          {key: 'navigation', name: '医院导航', icon: 'el-icon-location-outline', url: '/hospital/navigation/'},
          {key: 'detail', name: '医院详情', icon: 'el-icon-office-building', url: '/hospital/detail/'},
          {key: 'notice', name: '预约须知', icon: 'el-icon-document', url: '/hospital/notice/'}
        ]
      }
    },

    methods: {
      go(item) {
        if (!this.hoscode) {
          return
        }
        window.location.href = item.url + this.hoscode
      },

      backTop() {
        const wrap = document.querySelector('.el-scrollbar__wrap')
        if (wrap) {
          wrap.scrollTop = 0
        }
        window.scrollTo(0, 0)
      }
    }
  }
</script>

<style scoped>
  .quick-nav {
    position: fixed;
    right: 18px;
    top: 50%;
    transform: translateY(-50%);
    z-index: 1200;
    background: #fff;
    border: 1px solid #e6eeed;
    box-shadow: 0 6px 20px rgba(15, 139, 127, .12);
    width: 66px;
  }

  .quick-nav-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 62px;
    cursor: pointer;
    border-bottom: 1px solid #f0f5f3;
    color: #6d8580;
    transition: all .2s;
  }

  .quick-nav-item i {
    font-size: 19px;
  }

  .quick-nav-label {
    margin-top: 4px;
    font-size: 11px;
    transform: scale(.92);
  }

  .quick-nav-item:hover {
    background: #0f8b7f;
    color: #fff;
  }

  .quick-nav-item.back-top {
    border-bottom: none;
  }
</style>
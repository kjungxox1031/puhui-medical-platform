<template>
  <div class="page-component">
    <div class="hospital-notice">
      <div class="content">
        <h2>{{ typeName }}</h2>
        <ul class="notice-list">
          <li v-for="item in list" :key="item.id">
            <span class="v-link clickable dark" @click="goDetail(item.id)">{{ item.title }}</span>
            <span v-if="item.createTime" class="time">{{ item.createTime }}</span>
          </li>
          <li v-if="list.length == 0" class="empty">暂无公告</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script>
  import '~/assets/css/hospital.css'
  import noticeApi from '@/api/notice'

  export default {
    asyncData({route}) {
      let type = route.query.type ? Number(route.query.type) : 1
      return noticeApi.findByType(type)
        .then(response => {
          return {
            type: type,
            list: response.data || []
          }
        })
        .catch(() => {
          return {
            type: type,
            list: []
          }
        })
    },

    data() {
      return {
        type: 1,
        list: []
      }
    },

    computed: {
      typeName() {
        return this.type == 2 ? '停诊公告' : '平台公告'
      }
    },

    methods: {
      goDetail(id) {
        window.location.href = '/notice/' + id
      }
    }
  }
</script>

<style scoped>
  .hospital-notice {
    padding: 44px 0 60px;
  }

  .hospital-notice .content {
    background: #fff;
    padding: 34px 44px 20px;
    box-shadow: 0 6px 24px rgba(11, 74, 68, .08);
  }

  .notice-list {
    padding: 0;
    margin: 0;
    list-style: none;
  }

  .notice-list li {
    display: flex;
    justify-content: space-between;
    align-items: center;
    line-height: 46px;
    border-bottom: 1px dashed #eee;
    font-size: 16px;
  }

  .notice-list li .time {
    color: #999;
    font-size: 14px;
  }

  .notice-list li.empty {
    display: block;
    color: #999;
    text-align: center;
  }
</style>
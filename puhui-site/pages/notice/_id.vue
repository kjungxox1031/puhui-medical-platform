<template>
  <div class="page-component">
    <div class="hospital-notice">
      <div class="content">
        <h2>{{ notice.title || '公告不存在' }}</h2>
        <p class="notice-meta">
          <span v-if="notice.title">{{ typeName }}</span>
          <span v-if="notice.createTime">发布时间：{{ notice.createTime }}</span>
        </p>
        <div class="notice-content">
          <p v-for="(line, index) in contentLines" :key="index">{{ line }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import '~/assets/css/hospital.css'
  import noticeApi from '@/api/notice'

  export default {
    asyncData({params}) {
      return noticeApi.get(params.id)
        .then(response => {
          return {
            notice: response.data || {}
          }
        })
        .catch(() => {
          return { notice: {} }
        })
    },

    data() {
      return {
        notice: {}
      }
    },

    computed: {
      typeName() {
        return this.notice.type == 2 ? '停诊公告' : '平台公告'
      },

      contentLines() {
        if (!this.notice.content) {
          return []
        }
        return this.notice.content.split('\n')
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
    padding: 34px 44px 40px;
    box-shadow: 0 6px 24px rgba(11, 74, 68, .08);
  }

  .notice-meta {
    text-align: center;
    color: #999;
    font-size: 14px;
    margin-bottom: 30px;
  }

  .notice-meta span {
    margin: 0 10px;
  }

  .notice-content {
    line-height: 32px;
    font-size: 16px;
    color: #333;
  }

  .notice-content p {
    text-indent: 0;
    margin: 0 0 8px;
  }
</style>
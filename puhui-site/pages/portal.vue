<template>
  <div class="home-page">
    <!-- 顶部轮播 banner -->
    <div class="banner-wrap">
      <el-carousel height="420px" indicator-position="none" :interval="5000" :autoplay="true" :loop="true" :pause-on-hover="false">
        <el-carousel-item v-for="item in bannerList" :key="item.key">
          <div :class="['banner-item', 'theme-' + item.theme]">
            <img class="banner-img" v-if="item.img" :src="item.img" alt="医院环境">
            <div class="banner-deco deco-1"></div>
            <div class="banner-deco deco-2"></div>
            <div class="banner-mask"></div>
            <div class="banner-slogan">
              <div class="slogan-tag">{{ item.tag }}</div>
              <div class="slogan-main">{{ item.title1 }}</div>
              <div class="slogan-main">{{ item.title2 }}</div>
              <div class="slogan-sub">{{ item.desc }}</div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <div class="home-body">
      <!-- 快捷入口 -->
      <div class="service-card">
        <div class="quick-entry">
          <div class="quick-entry-item" v-for="item in entries" :key="item.name" @click="goEntry(item)">
            <div class="quick-entry-icon"><i :class="item.icon"/></div>
            <div class="quick-entry-name">{{ item.name }}</div>
          </div>
        </div>
      </div>

      <!-- 医院 -->
      <div class="section">
        <div class="section-head">
          <div class="section-title">医院</div>
          <div class="section-tip">共 {{ list.length }} 家医院</div>
        </div>
        <div class="hos-panel">
          <div class="hos-side">
            <div class="hos-side-title">医院等级</div>
            <div
              v-for="(item, index) in hostypeList"
              :key="item.id || index"
              :class="['hos-side-item', hostypeActiveIndex === index ? 'active' : '']"
              @click="hostypeSelect(item.value, index)">
              <span class="hos-side-name">{{ item.name }}</span>
              <span class="hos-side-arrow">&gt;</span>
            </div>
          </div>
          <div class="hos-main">
            <div class="filter-row">
              <span class="filter-label">省份：</span>
              <div class="filter-items">
                <span
                  class="filter-item"
                  :class="provinceActiveIndex === index ? 'selected' : ''"
                  v-for="(item, index) in provinceList"
                  :key="item.id || index"
                  @click="provinceSelect(item.value, index)">{{ item.name }}</span>
              </div>
            </div>
            <div class="filter-row">
              <span class="filter-label">地区：</span>
              <div class="filter-items">
                <span
                  class="filter-item"
                  :class="cityActiveIndex === index ? 'selected' : ''"
                  v-for="(item, index) in districtList"
                  :key="item.id || index"
                  @click="districtSelect(item.value, index)">{{ item.name }}</span>
              </div>
            </div>
            <div class="hos-grid">
              <div class="hos-card" v-for="item in list" :key="item.id" @click="show(item.hoscode)">
                <div class="hos-card-main">
                  <div class="hos-name">{{ item.hosname }}</div>
                  <div class="hos-meta">
                    <span class="meta-item">
                      <i class="el-icon-office-building"/>{{ item.param ? item.param.hostypeString : '' }}
                    </span>
                    <span class="meta-item">
                      <i class="el-icon-time"/>{{ item.bookingRule && item.bookingRule.releaseTime === '00:00' ? '24小时可挂号' : '每天 ' + (item.bookingRule ? item.bookingRule.releaseTime : '--') + ' 放号' }}
                    </span>
                  </div>
                  <div class="hos-go">预约挂号 &gt;</div>
                </div>
                <img class="hos-logo" :src="'data:image/jpeg;base64,'+item.logoData" :alt="item.hosname">
              </div>
            </div>
            <div class="empty" v-if="list.length === 0">暂无匹配的医院</div>
          </div>
        </div>
      </div>

      <!-- 常见科室 -->
      <div class="section">
        <div class="section-head">
          <div class="section-title">常见科室</div>
          <div class="section-more" @click="goDeptNav()">全部 &gt;</div>
        </div>
        <div class="dept-panel">
          <div class="dept-side">
            <div
              v-for="(tab, index) in commonTabs"
              :key="tab"
              :class="['dept-side-item', commonActiveIndex === index ? 'active' : '']"
              @click="commonActiveIndex = index">
              <span class="dept-side-name">{{ tab }}</span>
              <span class="dept-side-arrow">&gt;</span>
            </div>
          </div>
          <div class="dept-main">
            <div class="dept-grid">
              <div class="dept-item" v-for="dep in visibleCommonDepts" :key="dep.name" @click="goDeptDetail(dep)">
                <span class="dept-name">{{ dep.name }}</span>
              </div>
            </div>
            <div class="empty" v-if="visibleCommonDepts.length === 0">暂无相关科室</div>
          </div>
        </div>
      </div>

      <!-- 公示公告 -->
      <div class="section notice-section">
        <div class="section-head">
          <div class="section-title">公示公告</div>
          <div class="section-more" @click="goNoticeList(1)">全部 &gt;</div>
        </div>
        <div class="notice-row">
          <div class="notice-card notice-blue">
            <div class="notice-card-head">
              <div class="notice-card-title">平台公告</div>
              <div class="notice-card-more" @click="goNoticeList(1)">查看更多 &gt;</div>
            </div>
            <div class="notice-card-body">
              <div class="notice-line" v-for="(item, index) in platformNoticeList.slice(0, 4)" :key="index" @click="goNoticeDetail(item.id)">
                <span class="notice-dot"/>
                <span class="notice-text">{{ item.title }}</span>
              </div>
              <div class="notice-line" v-if="platformNoticeList.length === 0">
                <span class="notice-dot"/>
                <span class="notice-text">暂无平台公告</span>
              </div>
            </div>
          </div>
          <div class="notice-card notice-orange">
            <div class="notice-card-head">
              <div class="notice-card-title">停诊公告</div>
              <div class="notice-card-more" @click="goNoticeList(2)">查看更多 &gt;</div>
            </div>
            <div class="notice-card-body">
              <div class="notice-line" v-for="(item, index) in suspendNoticeList.slice(0, 4)" :key="index" @click="goNoticeDetail(item.id)">
                <span class="notice-dot"/>
                <span class="notice-text">{{ item.title }}</span>
              </div>
              <div class="notice-line" v-if="suspendNoticeList.length === 0">
                <span class="notice-dot"/>
                <span class="notice-text">暂无停诊公告</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <HospitalQuickNav :hoscode="currentHoscode"/>
  </div>
</template>

<script>
  import hospApi from '@/api/hosp'
  import dictApi from '@/api/dict'
  import noticeApi from '@/api/notice'
  import departmentApi from '@/api/department'

  export default {
    asyncData({route}) {
      let hosname = (route.query && route.query.hosname) || ''
      let searchObj = hosname ? {hosname: hosname} : null
      return Promise.all([
        hospApi.getPageList(1, 10, searchObj).catch(() => ({data: {content: [], totalPages: 0}})),
        noticeApi.findByType(1).catch(() => ({data: []})),
        noticeApi.findByType(2).catch(() => ({data: []}))
      ]).then(([hospResp, platformResp, suspendResp]) => {
        return {
          searchObj: searchObj || {},
          list: (hospResp.data && hospResp.data.content) || [],
          pages: (hospResp.data && hospResp.data.totalPages) || 0,
          platformNoticeList: platformResp.data || [],
          suspendNoticeList: suspendResp.data || []
        }
      })
    },

    data() {
      return {
        searchObj: {},
        page: 1,
        limit: 10,

        list: [],
        pages: 0,

        hostypeList: [],
        provinceList: [],
        districtList: [],

        platformNoticeList: [],
        suspendNoticeList: [],

        hostypeActiveIndex: 0,
        provinceActiveIndex: 0,
        cityActiveIndex: 0,

        commonActiveIndex: 0,
        commonTabs: ['全部', '内科', '外科', '妇产科', '儿科'],
        navGroupsCache: [],
        commonDeptList: [
          {name: '神经内科', group: '内科'},
          {name: '消化内科', group: '内科'},
          {name: '呼吸内科', group: '内科'},
          {name: '内科', group: '内科'},
          {name: '神经外科', group: '外科'},
          {name: '妇科', group: '妇产科'},
          {name: '产科', group: '妇产科'},
          {name: '儿科', group: '儿科'}
        ],

        bannerList: [
          {
            key: 1,
            theme: 'blue',
            tag: '大专科 · 强综合',
            title1: '骨科 · 疼痛 · 康复一体化',
            title2: '多学科联合会诊（MDT）',
            desc: '以患者为中心，多学科协作，制定一体化诊疗方案'
          },
          {
            key: 2,
            theme: 'orange',
            tag: '医院荣誉',
            title1: '仁心仁术　铸就口碑',
            title2: '荣誉承载责任　品质守护健康',
            desc: '以精湛医术与优质服务，赢得患者信赖'
          },
          {
            key: 3,
            theme: 'red',
            tag: '百年国药',
            title1: '百年国药传万古',
            title2: '民康国泰护万家',
            desc: '有健康需求的地方，就有我们的守护'
          },
          {
            key: 4,
            theme: 'green',
            tag: '便捷就医',
            title1: '在线预约　省时省心',
            title2: '智能导诊　一站服务',
            desc: '预约挂号 · 报告查询 · 就诊提醒，全程在线'
          }
        ],

        entries: [
          {name: '预约挂号', icon: 'el-icon-date', action: 'booking'},
          {name: '门诊时间', icon: 'el-icon-time', action: 'booking'},
          {name: '就诊指南', icon: 'el-icon-document', action: 'notice'},
          {name: '公示公告', icon: 'el-icon-bell', action: 'publicNotice'},
          {name: '院区导航', icon: 'el-icon-location-outline', action: 'navigation'},
          {name: '交通路线', icon: 'el-icon-truck', action: 'route'}
        ]
      }
    },

    computed: {
      currentHoscode() {
        return this.list && this.list.length > 0 ? this.list[0].hoscode : ''
      },

      visibleCommonDepts() {
        const tab = this.commonTabs[this.commonActiveIndex]
        if (tab === '全部') {
          return this.commonDeptList
        }
        return this.commonDeptList.filter(dep => dep.group === tab)
      }
    },

    created() {
      this.init()
      this.loadNavGroups()
    },

    methods: {
      // 预加载科室导航数据，供常见科室点击时匹配科室详情
      loadNavGroups() {
        const hoscode = this.currentHoscode
        if (!hoscode) {
          return
        }
        departmentApi.getNav(hoscode).then(response => {
          this.navGroupsCache = response.data || []
        }).catch(() => {
          this.navGroupsCache = []
        })
      },

      init() {
        dictApi.findByDictCode('Hostype').then(response => {
          this.hostypeList = [{'name': '全部', 'value': ''}]
          for (let i = 0; i < response.data.length; i++) {
            this.hostypeList.push(response.data[i])
          }
        }).catch(() => {})

        dictApi.findByDictCode('Province').then(response => {
          this.provinceList = [{'name': '全部', 'value': ''}]
          for (let i = 0; i < response.data.length; i++) {
            this.provinceList.push(response.data[i])
          }
        }).catch(() => {})

        dictApi.findByDictCode('Beijing').then(response => {
          this.districtList = [{'name': '全部', 'value': ''}]
          for (let i in response.data) {
            this.districtList.push(response.data[i])
          }
        }).catch(() => {})
      },

      getList() {
        hospApi.getPageList(this.page, this.limit, this.searchObj)
          .then(response => {
            for (let i in response.data.content) {
              this.list.push(response.data.content[i])
            }
            this.pages = response.data.totalPages
          })
          .catch(() => {})
      },

      hostypeSelect(hostype, index) {
        this.list = []
        this.page = 1
        this.hostypeActiveIndex = index
        this.searchObj.hostype = hostype
        this.getList()
      },

      provinceSelect(districtCode, index) {
        this.list = []
        this.page = 1
        this.provinceActiveIndex = index
        this.searchObj.provinceCode = districtCode
        this.getList()
      },

      districtSelect(districtCode, index) {
        this.list = []
        this.page = 1
        this.cityActiveIndex = index
        this.searchObj.districtCode = districtCode
        this.getList()
      },

      show(hoscode) {
        window.location.href = '/hospital/' + hoscode
      },

      goEntry(item) {
        if (!this.currentHoscode) {
          this.$message && this.$message.info('暂无可预约医院')
          return
        }
        const hoscode = this.currentHoscode
        if (item.action === 'booking') {
          window.location.href = '/hospital/' + hoscode
        } else if (item.action === 'notice') {
          window.location.href = '/hospital/' + hoscode + '?tab=notice'
        } else if (item.action === 'department') {
          window.location.href = '/department/' + hoscode
        } else if (item.action === 'publicNotice') {
          window.location.href = '/notice'
        } else if (item.action === 'navigation') {
          window.location.href = '/hospital/navigation/' + hoscode + '?tab=layout'
        } else if (item.action === 'route') {
          window.location.href = '/hospital/navigation/' + hoscode
        }
      },

      goNoticeList(type) {
        window.location.href = '/notice?type=' + type
      },

      goDeptNav() {
        if (this.currentHoscode) {
          window.location.href = '/department/' + this.currentHoscode
        } else {
          this.$message && this.$message.info('暂无可预约医院')
        }
      },

      goDeptDetail(dep) {
        const hoscode = this.currentHoscode
        if (!hoscode) {
          this.$message && this.$message.info('暂无可预约医院')
          return
        }
        if (this.navGroupsCache.length > 0) {
          this.jumpDeptDetail(hoscode, dep.name, this.navGroupsCache)
          return
        }
        departmentApi.getNav(hoscode).then(response => {
          this.navGroupsCache = response.data || []
          this.jumpDeptDetail(hoscode, dep.name, this.navGroupsCache)
        }).catch(() => {
          window.location.href = '/department/' + hoscode
        })
      },

      // 在科室导航数据中为常见科室匹配真实科室，优先普通门诊
      jumpDeptDetail(hoscode, name, groups) {
        const all = []
        groups.forEach(group => {
          (group.depList || []).forEach(item => {
            all.push(item)
          })
        })
        const byLength = (a, b) => a.depname.length - b.depname.length
        let matched = all.find(item => item.depname === name)
        if (!matched) {
          matched = all.find(item => item.depname === name + '门诊')
        }
        if (!matched) {
          matched = all.filter(item =>
            item.depname.indexOf(name) === 0 &&
            item.depname.indexOf('特需') === -1 &&
            item.depname.indexOf('国际医疗') === -1 &&
            item.depname.indexOf('西院') === -1
          ).sort(byLength)[0]
        }
        if (!matched) {
          matched = all.filter(item => item.depname.indexOf(name) !== -1).sort(byLength)[0]
        }
        if (matched) {
          window.location.href = '/department/' + hoscode + '/' + matched.depcode
        } else {
          this.$message && this.$message.info('该科室暂无详情，已为您打开科室导航')
          window.location.href = '/department/' + hoscode
        }
      },

      goNoticeDetail(id) {
        window.location.href = '/notice/' + id
      }
    }
  }
</script>

<style scoped>
  .home-page {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .banner-wrap {
    position: relative;
  }

  .banner-item {
    position: relative;
    width: 100%;
    height: 420px;
    overflow: hidden;
    background: #0a6f66;
  }

  .theme-blue {
    background: linear-gradient(115deg, #0b5e8a 0%, #1786b8 48%, #0a4b6e 100%);
  }

  .theme-orange {
    background: linear-gradient(115deg, #b45309 0%, #e08a2c 48%, #8a3d0c 100%);
  }

  .theme-red {
    background: linear-gradient(115deg, #8c1b1b 0%, #c9302c 48%, #6d1414 100%);
  }

  .theme-green {
    background: linear-gradient(115deg, #0a6f66 0%, #12a396 48%, #07564f 100%);
  }

  .banner-deco {
    position: absolute;
    border-radius: 50%;
    background: rgba(255, 255, 255, .09);
    pointer-events: none;
  }

  .deco-1 {
    width: 420px;
    height: 420px;
    right: -80px;
    top: -120px;
  }

  .deco-2 {
    width: 260px;
    height: 260px;
    right: 300px;
    bottom: -140px;
    background: rgba(255, 255, 255, .06);
  }

  .banner-img {
    position: absolute;
    left: 0;
    top: 0;
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .banner-mask {
    position: absolute;
    left: 0;
    top: 0;
    right: 0;
    bottom: 0;
    background: linear-gradient(90deg, rgba(0, 0, 0, .35) 0%, rgba(0, 0, 0, .05) 55%, rgba(0, 0, 0, .25) 100%);
  }

  .banner-slogan {
    position: absolute;
    left: 120px;
    top: 50%;
    transform: translateY(-50%);
    text-align: left;
    color: #fff;
    max-width: 720px;
  }

  .slogan-tag {
    display: inline-block;
    padding: 8px 28px;
    margin-bottom: 22px;
    background: #f39c12;
    border-radius: 30px;
    font-size: 26px;
    font-weight: bold;
    letter-spacing: 3px;
    box-shadow: 0 6px 18px rgba(0, 0, 0, .18);
  }

  .slogan-main {
    font-size: 40px;
    font-weight: bold;
    letter-spacing: 6px;
    line-height: 1.45;
    text-shadow: 0 4px 18px rgba(0, 0, 0, .35);
  }

  .slogan-sub {
    margin-top: 16px;
    font-size: 16px;
    letter-spacing: 2px;
    opacity: .92;
  }

  .home-body {
    width: 1200px;
    margin: 0 auto;
    position: relative;
    z-index: 10;
  }

  .service-card {
    background: #fff;
    margin-top: -70px;
    box-shadow: 0 10px 30px rgba(11, 74, 68, .14);
  }

  .quick-entry {
    display: flex;
    padding: 22px 0;
  }

  .quick-entry-item {
    flex: 1;
    text-align: center;
    cursor: pointer;
    border-right: 1px solid #f0f5f3;
  }

  .quick-entry-item:last-child {
    border-right: none;
  }

  .quick-entry-icon {
    width: 50px;
    height: 50px;
    line-height: 50px;
    margin: 0 auto;
    border-radius: 50%;
    background: #eef8f6;
    color: #0f8b7f;
    font-size: 22px;
    transition: all .2s;
  }

  .quick-entry-item:hover .quick-entry-icon {
    background: #0f8b7f;
    color: #fff;
  }

  .quick-entry-name {
    margin-top: 10px;
    font-size: 15px;
    color: #33413f;
  }

  .quick-entry-item:hover .quick-entry-name {
    color: #0f8b7f;
  }

  .section {
    margin-top: 30px;
    background: #fff;
    padding: 28px 30px 30px;
  }

  .section-head {
    display: flex;
    align-items: flex-end;
    justify-content: center;
    position: relative;
    padding-bottom: 18px;
  }

  .section-title {
    position: relative;
    font-size: 24px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 4px;
    padding-bottom: 12px;
  }

  .section-title::after {
    content: '';
    position: absolute;
    left: 50%;
    bottom: 0;
    width: 46px;
    height: 3px;
    background: #0f8b7f;
    transform: translateX(-50%);
  }

  .section-tip {
    position: absolute;
    right: 0;
    bottom: 22px;
    font-size: 13px;
    color: #9aaba8;
  }

  .section-more {
    position: absolute;
    right: 0;
    bottom: 22px;
    font-size: 13px;
    color: #0f8b7f;
    cursor: pointer;
  }

  .hos-panel,
  .dept-panel {
    display: flex;
    align-items: stretch;
    border: 1px solid #e6eeed;
  }

  .hos-side,
  .dept-side {
    width: 210px;
    flex-shrink: 0;
    background: #0f8b7f;
  }

  .hos-side-title {
    padding: 18px 20px 10px;
    color: #cbe6e2;
    font-size: 13px;
    letter-spacing: 2px;
  }

  .hos-side-item,
  .dept-side-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 15px 20px;
    color: #d7efeb;
    font-size: 15px;
    cursor: pointer;
    transition: all .2s;
  }

  .hos-side-item:hover,
  .dept-side-item:hover {
    background: rgba(255, 255, 255, .1);
    color: #fff;
  }

  .hos-side-item.active,
  .dept-side-item.active {
    background: #0a6f66;
    color: #fff;
    font-weight: bold;
  }

  .hos-side-name,
  .dept-side-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .hos-side-arrow,
  .dept-side-arrow {
    font-size: 12px;
    opacity: .7;
  }

  .hos-main,
  .dept-main {
    flex: 1;
    padding: 20px 26px;
  }

  .filter-row {
    display: flex;
    align-items: flex-start;
    padding: 6px 0 12px;
    border-bottom: 1px dashed #eef3f1;
  }

  .filter-label {
    flex-shrink: 0;
    width: 60px;
    font-size: 14px;
    color: #8a9b99;
    line-height: 26px;
  }

  .filter-items {
    flex: 1;
    display: flex;
    flex-wrap: wrap;
  }

  .filter-item {
    padding: 0 12px;
    line-height: 26px;
    font-size: 14px;
    color: #33413f;
    cursor: pointer;
    transition: all .2s;
  }

  .filter-item:hover {
    color: #0f8b7f;
  }

  .filter-item.selected {
    color: #0f8b7f;
    font-weight: bold;
  }

  .hos-grid {
    display: flex;
    flex-wrap: wrap;
    padding-top: 18px;
  }

  .hos-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: calc(50% - 12px);
    padding: 16px 18px;
    margin: 0 12px 12px 0;
    border: 1px solid #eef3f1;
    border-left: 3px solid #d6e7e3;
    cursor: pointer;
    transition: all .2s;
  }

  .hos-card:nth-child(2n) {
    margin-right: 0;
  }

  .hos-card:hover {
    border-color: #bfe3de;
    border-left-color: #0f8b7f;
    background: #f6fbfa;
  }

  .hos-card-main {
    flex: 1;
    overflow: hidden;
  }

  .hos-name {
    font-size: 16px;
    font-weight: bold;
    color: #1c2b2a;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .hos-card:hover .hos-name {
    color: #0f8b7f;
  }

  .hos-meta {
    margin-top: 10px;
    display: flex;
    flex-wrap: wrap;
    font-size: 12px;
    color: #8a9b99;
  }

  .meta-item {
    margin-right: 16px;
  }

  .meta-item i {
    margin-right: 4px;
    color: #0f8b7f;
  }

  .hos-go {
    margin-top: 10px;
    font-size: 12px;
    color: #0f8b7f;
    opacity: 0;
    transition: all .2s;
  }

  .hos-card:hover .hos-go {
    opacity: 1;
  }

  .hos-logo {
    width: 62px;
    height: 62px;
    margin-left: 14px;
    object-fit: cover;
    border-radius: 4px;
    flex-shrink: 0;
  }

  .dept-grid {
    display: flex;
    flex-wrap: wrap;
    padding: 4px 0;
  }

  .dept-item {
    display: flex;
    align-items: center;
    width: 25%;
    height: 46px;
    cursor: pointer;
  }

  .dept-name {
    position: relative;
    padding-left: 12px;
    font-size: 14px;
    color: #33413f;
    transition: all .2s;
  }

  .dept-name::before {
    content: '';
    position: absolute;
    left: 0;
    top: 50%;
    transform: translateY(-50%);
    width: 2px;
    height: 14px;
    background: #cfe2de;
  }

  .dept-item:hover .dept-name {
    color: #0f8b7f;
  }

  .dept-item:hover .dept-name::before {
    background: #0f8b7f;
  }

  .notice-section .notice-row {
    margin-top: 4px;
  }

  .notice-row {
    display: flex;
    margin-top: 30px;
  }

  .notice-card {
    flex: 1;
    color: #fff;
    padding: 26px 30px;
    position: relative;
    overflow: hidden;
  }

  .notice-card + .notice-card {
    margin-left: 20px;
  }

  .notice-blue {
    background: linear-gradient(120deg, #2f86c9, #6cb0dd);
  }

  .notice-orange {
    background: linear-gradient(120deg, #e79a3c, #f2c06a);
  }

  .notice-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .notice-card-title {
    font-size: 22px;
    font-weight: bold;
    letter-spacing: 3px;
  }

  .notice-card-more {
    font-size: 13px;
    opacity: .9;
    cursor: pointer;
  }

  .notice-card-body {
    margin-top: 16px;
  }

  .notice-line {
    display: flex;
    align-items: center;
    line-height: 30px;
    cursor: pointer;
  }

  .notice-dot {
    width: 4px;
    height: 4px;
    border-radius: 50%;
    background: rgba(255, 255, 255, .8);
    margin-right: 8px;
    flex-shrink: 0;
  }

  .notice-text {
    font-size: 14px;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    opacity: .95;
  }

  .notice-line:hover .notice-text {
    opacity: 1;
    text-decoration: underline;
  }

  .empty {
    padding: 30px 0;
    text-align: center;
    font-size: 14px;
    color: #9aaba8;
  }
</style>
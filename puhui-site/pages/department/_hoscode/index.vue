<template>
  <div class="nav-page">
    <HospitalNav :hospital="hospital" :hoscode="hoscode" active="department"/>

    <div class="nav-banner">
      <div class="nav-banner-inner">
        <div class="nav-banner-title">科室导航</div>
        <div class="nav-banner-sub">{{ hospital.hosname }} · 共 {{ totalCount }} 个科室 · 点击科室查看科室简介、科室动态与出诊医生</div>
      </div>
    </div>

    <div class="nav-body">
      <div class="nav-breadcrumb">
        您的位置：<span class="link" @click="goHospital">{{ hospital.hosname }}</span>
        <span class="sep">&gt;</span>科室导航
      </div>

      <div class="nav-toolbar">
        <div class="nav-toolbar-title">科室设置</div>
        <div class="nav-toolbar-search">
          <el-input
            v-model="keyword"
            placeholder="输入科室名称快速定位"
            prefix-icon="el-icon-search"
            size="small"
            clearable/>
        </div>
      </div>

      <div class="dept-panel">
        <div class="dept-side">
          <div
            v-for="category in categories"
            :key="category"
            :class="['dept-side-item', activeCategory === category ? 'active' : '']"
            @click="selectCategory(category)">
            <span class="dept-side-name">{{ category }}</span>
            <span class="dept-side-count">{{ countOf(category) }}</span>
          </div>
        </div>

        <div class="dept-content">
          <div v-for="group in visibleGroups" :key="group.bigname" class="dept-group">
            <div class="dept-group-title">
              <span class="bar"/>
              <span class="name">{{ group.bigname }}</span>
              <span class="count">{{ group.depList.length }}</span>
            </div>
            <div class="dept-grid">
              <div
                v-for="dep in group.depList"
                :key="dep.depcode"
                class="dept-item"
                @click="goDetail(dep.depcode)">
                <span class="dept-name">{{ dep.depname }}</span>
                <span class="dept-address" v-if="dep.address">{{ dep.address }}</span>
              </div>
            </div>
          </div>

          <div v-if="visibleGroups.length == 0" class="empty">暂无匹配的科室</div>
        </div>
      </div>

      <div class="nav-tips">
        <div class="tip-item" @click="goNavigation">
          <div class="tip-title">医院导航</div>
          <div class="tip-desc">查看院区位置、楼栋布局与交通路线</div>
        </div>
        <div class="tip-item" @click="goHospital">
          <div class="tip-title">预约挂号</div>
          <div class="tip-desc">选择科室后查看医生排班并预约</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
  import hospitalApi from '@/api/hosp'
  import departmentApi from '@/api/department'

  export default {
    asyncData({ params }) {
      const hoscode = params.hoscode
      return Promise.all([
        departmentApi.getNav(hoscode).catch(() => ({ data: [] })),
        hospitalApi.show(hoscode).catch(() => ({ data: {} }))
      ]).then(([navResponse, hospitalResponse]) => {
        return {
          hoscode: hoscode,
          groups: navResponse.data || [],
          hospital: (hospitalResponse.data && hospitalResponse.data.hospital) || {}
        }
      })
    },

    data() {
      return {
        hoscode: null,
        groups: [],
        hospital: {},
        keyword: '',
        activeCategory: '全部科室'
      }
    },

    computed: {
      totalCount() {
        let total = 0
        this.groups.forEach(group => {
          total += group.depList ? group.depList.length : 0
        })
        return total
      },

      categories() {
        const result = ['全部科室']
        this.groups.forEach(group => {
          if (result.indexOf(group.bigname) === -1) {
            result.push(group.bigname)
          }
        })
        return result
      },

      visibleGroups() {
        const keyword = (this.keyword || '').trim()
        let groups = this.groups
        if (this.activeCategory !== '全部科室') {
          groups = groups.filter(group => group.bigname === this.activeCategory)
        }
        if (!keyword) {
          return groups
        }
        return groups
          .map(group => {
            const depList = (group.depList || []).filter(dep => dep.depname.indexOf(keyword) !== -1)
            return {bigname: group.bigname, depList: depList}
          })
          .filter(group => group.depList.length > 0)
      }
    },

    methods: {
      countOf(category) {
        if (category === '全部科室') {
          return this.totalCount
        }
        const group = this.groups.find(item => item.bigname === category)
        return group && group.depList ? group.depList.length : 0
      },

      selectCategory(category) {
        this.activeCategory = category
        this.keyword = ''
      },

      goDetail(depcode) {
        window.location.href = '/department/' + this.hoscode + '/' + depcode
      },

      goHospital() {
        window.location.href = '/hospital/' + this.hoscode
      },

      goNavigation() {
        window.location.href = '/hospital/navigation/' + this.hoscode
      }
    }
  }
</script>

<style scoped>
  .nav-page {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .nav-banner {
    background: linear-gradient(90deg, #0a6f66 0%, #12988a 55%, #0a6f66 100%);
    color: #fff;
  }

  .nav-banner-inner {
    width: 1200px;
    margin: 0 auto;
    padding: 46px 0;
    text-align: center;
  }

  .nav-banner-title {
    font-size: 34px;
    font-weight: bold;
    letter-spacing: 8px;
  }

  .nav-banner-sub {
    margin-top: 12px;
    font-size: 14px;
    opacity: .82;
    letter-spacing: 1px;
  }

  .nav-body {
    width: 1200px;
    margin: 0 auto;
  }

  .nav-breadcrumb {
    padding: 18px 0 6px;
    font-size: 14px;
    color: #7f918f;
  }

  .nav-breadcrumb .link {
    color: #0f8b7f;
    cursor: pointer;
  }

  .nav-breadcrumb .sep {
    margin: 0 8px;
  }

  .nav-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    background: #fff;
    border: 1px solid #e6eeed;
    border-bottom: none;
    padding: 14px 20px;
  }

  .nav-toolbar-title {
    font-size: 18px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 2px;
  }

  .nav-toolbar-search {
    width: 260px;
  }

  .dept-panel {
    display: flex;
    background: #fff;
    border: 1px solid #e6eeed;
  }

  .dept-side {
    width: 220px;
    flex-shrink: 0;
    background: #0f8b7f;
    align-self: flex-start;
  }

  .dept-side-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 60px;
    padding: 0 20px;
    color: #eaf7f5;
    font-size: 16px;
    cursor: pointer;
    border-bottom: 1px solid rgba(255, 255, 255, .12);
    transition: background .2s;
  }

  .dept-side-item:hover {
    background: rgba(255, 255, 255, .1);
  }

  .dept-side-item.active {
    background: #fff;
    color: #0f8b7f;
    font-weight: bold;
  }

  .dept-side-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .dept-side-count {
    font-size: 12px;
    opacity: .75;
    margin-left: 8px;
  }

  .dept-content {
    flex: 1;
    padding: 20px 26px 26px;
  }

  .dept-group {
    margin-bottom: 18px;
  }

  .dept-group-title {
    display: flex;
    align-items: center;
    font-size: 17px;
    font-weight: bold;
    color: #1c2b2a;
    padding-bottom: 10px;
    border-bottom: 1px solid #eef3f1;
    margin-bottom: 14px;
  }

  .dept-group-title .bar {
    width: 4px;
    height: 17px;
    background: #0f8b7f;
    border-radius: 2px;
    margin-right: 10px;
  }

  .dept-group-title .count {
    margin-left: 10px;
    font-size: 12px;
    font-weight: normal;
    color: #9aaba8;
  }

  .dept-grid {
    display: flex;
    flex-wrap: wrap;
  }

  .dept-item {
    width: 210px;
    padding: 10px 14px;
    margin: 0 12px 12px 0;
    border-left: 2px solid #d8e8e5;
    cursor: pointer;
    transition: all .2s;
  }

  .dept-item:hover {
    border-left-color: #0f8b7f;
    background: #f3faf9;
  }

  .dept-name {
    display: block;
    font-size: 15px;
    color: #33413f;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .dept-item:hover .dept-name {
    color: #0f8b7f;
  }

  .dept-address {
    display: block;
    margin-top: 6px;
    font-size: 12px;
    color: #9aaba8;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .nav-tips {
    display: flex;
    margin-top: 18px;
  }

  .tip-item {
    flex: 1;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 18px 22px;
    cursor: pointer;
    transition: all .2s;
  }

  .tip-item:first-child {
    margin-right: 18px;
  }

  .tip-item:hover {
    border-color: #0f8b7f;
    box-shadow: 0 6px 16px rgba(15, 139, 127, .12);
  }

  .tip-title {
    font-size: 16px;
    font-weight: bold;
    color: #0f8b7f;
  }

  .tip-desc {
    margin-top: 8px;
    font-size: 13px;
    color: #8a9b99;
  }

  .empty {
    text-align: center;
    color: #9aaba8;
    padding: 50px 0;
  }
</style>

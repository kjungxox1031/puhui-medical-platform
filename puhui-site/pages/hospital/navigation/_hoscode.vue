<template>
  <div class="nav-page">
    <HospitalNav :hospital="hospital" :hoscode="hoscode" active="navigation"/>

    <div class="nav-banner">
      <div class="nav-banner-inner">
        <div class="nav-banner-title">医院导航</div>
        <div class="nav-banner-sub">{{ hospital.hosname }} · 院区位置 · 楼栋布局 · 科室指引 · 交通路线</div>
      </div>
    </div>

    <div class="nav-body">
      <div class="nav-breadcrumb">
        您的位置：<span class="link" @click="goHospital">{{ hospital.hosname }}</span>
        <span class="sep">&gt;</span>医院导航
      </div>

      <div class="nav-tabs">
        <div :class="['nav-tab', tab === 'location' ? 'active' : '']" @click="tab = 'location'">医院位置</div>
        <div :class="['nav-tab', tab === 'layout' ? 'active' : '']" @click="tab = 'layout'">医院布局</div>
      </div>

      <!-- 医院位置 -->
      <div v-show="tab === 'location'" class="location-panel">
        <div class="map-card">
          <div class="map-canvas">
            <div class="map-road road-horizontal"/>
            <div class="map-road road-vertical"/>
            <div class="map-block block-a"/>
            <div class="map-block block-b"/>
            <div class="map-block block-c"/>
            <div class="map-block block-d"/>
            <div class="map-block block-e"/>
            <div class="map-marker">
              <div class="map-label">
                <div class="map-label-name">{{ hospital.hosname }}</div>
                <div class="map-label-address">地址：{{ hospital.address || '暂未维护' }}</div>
              </div>
              <div class="map-pin"/>
            </div>
            <div class="map-tip">院区示意图，点击下方按钮可打开地图进行路线规划</div>
          </div>
          <div class="map-actions">
            <el-button type="primary" size="small" icon="el-icon-location-outline" @click="openMap">打开地图导航</el-button>
            <span class="map-hint">支持搜索“{{ hospital.hosname }}”进行导航</span>
          </div>
        </div>

        <div class="location-bottom">
          <div class="info-card">
            <div class="card-title"><span class="bar"/>联系方式</div>
            <div class="info-row">
              <div class="info-label">医院地址</div>
              <div class="info-value">{{ hospital.address || '暂未维护' }}</div>
            </div>
            <div class="info-row" v-if="hospital.postcode">
              <div class="info-label">邮政编码</div>
              <div class="info-value">{{ hospital.postcode }}</div>
            </div>
            <div class="info-row" v-if="hospital.phone">
              <div class="info-label">医院总机</div>
              <div class="info-value">{{ hospital.phone }}</div>
            </div>
            <div class="info-row" v-if="hospital.emergencyPhone">
              <div class="info-label">急救中心</div>
              <div class="info-value">{{ hospital.emergencyPhone }}（24 小时）</div>
            </div>
            <div class="info-row">
              <div class="info-label">院内分布</div>
              <div class="info-value">
                共 {{ deptCount }} 个科室分布在 {{ buildingList.length }} 个楼栋，
                <span class="link" @click="tab = 'layout'">查看医院布局</span>
              </div>
            </div>
          </div>

          <div class="route-card">
            <div class="card-title"><span class="bar"/>交通路线</div>
            <div v-if="routeList.length > 0" class="route-list">
              <div class="route-item" v-for="(item, index) in routeList" :key="index">
                <div class="route-icon">{{ item.type }}</div>
                <div class="route-text">{{ item.text }}</div>
              </div>
            </div>
            <div v-else class="empty">暂无交通路线信息</div>
          </div>
        </div>
      </div>

      <!-- 医院布局 -->
      <div v-show="tab === 'layout'" class="layout-panel">
        <div class="layout-toolbar">
          <div class="layout-toolbar-title">院区楼栋布局</div>
          <div class="layout-toolbar-search">
            <el-select
              v-model="routeDept"
              filterable
              clearable
              size="small"
              placeholder="搜索科室，定位所在楼栋"
              @change="handleRouteDeptChange">
              <el-option
                v-for="dep in departments"
                :key="dep.depcode"
                :label="dep.depname"
                :value="dep.depcode"/>
            </el-select>
          </div>
        </div>

        <div class="layout-main">
          <div class="layout-map">
            <CampusMap :buildings="buildingList" :selected="activeBuilding" @select="selectBuilding"/>
          </div>
          <div class="layout-side">
            <div class="layout-side-title">楼栋列表</div>
            <div class="layout-building-list">
              <div
                v-for="building in buildingList"
                :key="building.name"
                :class="['layout-building-item', activeBuilding === building.name ? 'active' : '']"
                @click="selectBuilding(building.name)">
                <span class="layout-building-name">{{ building.name }}</span>
                <span class="layout-building-count">{{ building.deptCount }}</span>
              </div>
              <div v-if="buildingList.length === 0" class="empty">暂无楼栋分布信息</div>
            </div>
          </div>
        </div>

        <div class="layout-detail">
          <div class="layout-floor">
            <div class="card-title">
              <span class="bar"/>
              {{ activeBuilding || '楼栋' }} · 楼层科室分布
            </div>
            <div class="floor-scroll">
              <div v-if="currentFloors.length > 0">
                <div class="floor-block" v-for="floor in currentFloors" :key="floor.name">
                  <div class="floor-name">{{ floor.name }}</div>
                  <div class="floor-dept-list">
                    <div
                      v-for="dep in floor.depList"
                      :key="dep.depcode"
                      :class="['floor-dept', routeDept === dep.depcode ? 'active' : '']"
                      @click="selectDept(dep)">
                      <span class="dep-name">{{ dep.depname }}</span>
                      <span class="dep-address">{{ dep.address }}</span>
                    </div>
                  </div>
                </div>
              </div>
              <div v-else class="empty">该楼栋暂无科室分布信息</div>
            </div>
          </div>

          <div class="layout-route">
            <div class="card-title"><span class="bar"/>院内路线指引</div>
            <div class="route-form">
              <div class="route-field">
                <span class="route-field-label">起点</span>
                <el-select v-model="routeFrom" size="small">
                  <el-option v-for="item in startPoints" :key="item" :label="item" :value="item"/>
                </el-select>
              </div>
              <div class="route-field">
                <span class="route-field-label">终点</span>
                <el-select
                  v-model="routeDept"
                  filterable
                  size="small"
                  placeholder="请选择目的科室"
                  @change="handleRouteDeptChange">
                  <el-option
                    v-for="dep in departments"
                    :key="dep.depcode"
                    :label="dep.depname"
                    :value="dep.depcode"/>
                </el-select>
              </div>
            </div>

            <div v-if="routeSteps.length > 0" class="route-steps">
              <div class="route-step" v-for="(step, index) in routeSteps" :key="index">
                <div class="route-step-index">{{ index + 1 }}</div>
                <div class="route-step-text">{{ step }}</div>
              </div>
            </div>
            <div v-else class="route-empty">
              请选择目的科室，系统将给出从入口到科室所在楼栋、楼层的院内路线指引。
            </div>

            <div class="route-actions" v-if="routeDeptInfo">
              <el-button type="primary" size="small" @click="goSchedule">前往预约挂号</el-button>
              <el-button size="small" @click="goDept">查看科室详情</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <HospitalQuickNav :hoscode="hoscode" active="navigation"/>
  </div>
</template>

<script>
  import hospitalApi from '@/api/hosp'
  import departmentApi from '@/api/department'

  export default {
    asyncData({ params, query }) {
      const hoscode = params.hoscode
      return Promise.all([
        hospitalApi.show(hoscode).catch(() => ({ data: {} })),
        departmentApi.getNav(hoscode).catch(() => ({ data: [] }))
      ]).then(([hospitalResponse, navResponse]) => {
        return {
          hoscode: hoscode,
          hospital: (hospitalResponse.data && hospitalResponse.data.hospital) || {},
          groups: navResponse.data || [],
          tab: (query && query.tab === 'layout') ? 'layout' : 'location'
        }
      })
    },

    data() {
      return {
        hoscode: null,
        hospital: {},
        groups: [],
        tab: 'location',
        activeBuilding: '',
        routeFrom: '医院正门',
        routeDept: '',
        startPoints: ['医院正门', '门诊入口', '急诊入口', '停车场入口']
      }
    },

    computed: {
      departments() {
        const list = []
        this.groups.forEach(group => {
          (group.depList || []).forEach(dep => {
            list.push(dep)
          })
        })
        return list
      },

      deptCount() {
        return this.departments.length
      },

      buildingList() {
        const buildingMap = {}
        this.departments.forEach(dep => {
          const building = this.parseBuilding(dep.address)
          if (!buildingMap[building]) {
            buildingMap[building] = []
          }
          buildingMap[building].push(dep)
        })
        const result = []
        Object.keys(buildingMap).forEach(name => {
          result.push({name: name, deptCount: buildingMap[name].length})
        })
        result.sort((a, b) => b.deptCount - a.deptCount)
        return result
      },

      currentFloors() {
        const floorMap = {}
        this.departments.forEach(dep => {
          if (this.parseBuilding(dep.address) !== this.activeBuilding) {
            return
          }
          const floor = this.parseFloor(dep.address)
          if (!floorMap[floor]) {
            floorMap[floor] = []
          }
          floorMap[floor].push(dep)
        })
        const result = []
        Object.keys(floorMap).forEach(name => {
          result.push({name: name, depList: floorMap[name]})
        })
        result.sort((a, b) => {
          const floorA = parseInt(a.name)
          const floorB = parseInt(b.name)
          if (isNaN(floorA) && isNaN(floorB)) {
            return a.name.localeCompare(b.name)
          }
          if (isNaN(floorA)) {
            return 1
          }
          if (isNaN(floorB)) {
            return -1
          }
          return floorA - floorB
        })
        return result
      },

      routeDeptInfo() {
        return this.departments.find(dep => dep.depcode === this.routeDept) || null
      },

      routeSteps() {
        const dep = this.routeDeptInfo
        if (!dep) {
          return []
        }
        const building = this.parseBuilding(dep.address)
        const floor = this.parseFloor(dep.address)
        const steps = []
        steps.push('从「' + this.routeFrom + '」进入院区，沿院内指示牌前往「' + building + '」')
        if (floor && floor !== '楼层待维护') {
          steps.push('进入「' + building + '」一层大厅后，乘坐电梯或楼梯前往「' + floor + '」')
        }
        steps.push('到达「' + dep.depname + '」，科室位置：' + (dep.address || building))
        return steps
      },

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
            } else if (item.indexOf('公交') !== -1) {
              type = '公交'
            }
            return {type: type, text: item}
          })
      }
    },

    watch: {
      buildingList: {
        immediate: true,
        handler(list) {
          if (list.length > 0 && !this.activeBuilding) {
            this.activeBuilding = list[0].name
          }
        }
      }
    },

    methods: {
      parseBuilding(address) {
        if (!address) {
          return '院内其他区域'
        }
        const floorMatch = address.match(/^(.*?)\d+层/)
        if (floorMatch && floorMatch[1]) {
          return floorMatch[1]
        }
        const buildingMatch = address.match(/^(\d+号楼)/)
        if (buildingMatch) {
          return buildingMatch[1]
        }
        return '院内其他区域'
      },

      parseFloor(address) {
        if (!address) {
          return '楼层待维护'
        }
        const floorMatch = address.match(/\d+层/)
        return floorMatch ? floorMatch[0] : '楼层待维护'
      },

      selectBuilding(name) {
        this.activeBuilding = name
        const dep = this.routeDeptInfo
        if (dep && this.parseBuilding(dep.address) !== name) {
          this.routeDept = ''
        }
      },

      selectDept(dep) {
        this.routeDept = dep.depcode
        this.activeBuilding = this.parseBuilding(dep.address)
      },

      handleRouteDeptChange(depcode) {
        const dep = this.departments.find(item => item.depcode === depcode)
        if (dep) {
          this.activeBuilding = this.parseBuilding(dep.address)
        }
      },

      openMap() {
        const hosname = this.hospital.hosname || ''
        const address = this.hospital.address || ''
        const lng = this.hospital.longitude
        const lat = this.hospital.latitude
        let url
        if (lng && lat) {
          url = 'https://map.baidu.com/search/' + encodeURIComponent(hosname || address) +
            '/@' + lng + ',' + lat + ',17z'
        } else {
          url = 'https://map.baidu.com/search/' + encodeURIComponent((hosname + ' ' + address).trim())
        }
        window.open(url, '_blank')
      },

      goHospital() {
        window.location.href = '/hospital/' + this.hoscode
      },

      goDept() {
        if (!this.routeDept) {
          return
        }
        window.location.href = '/department/' + this.hoscode + '/' + this.routeDept
      },

      goSchedule() {
        if (!this.routeDept) {
          return
        }
        window.location.href = '/hospital/schedule?hoscode=' + this.hoscode + '&depcode=' + this.routeDept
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

  .nav-tabs {
    display: flex;
    background: #fff;
    border-bottom: 1px solid #e6eeed;
    margin-top: 10px;
  }

  .nav-tab {
    width: 200px;
    height: 48px;
    line-height: 48px;
    text-align: center;
    font-size: 16px;
    color: #4c5f5d;
    cursor: pointer;
    border-bottom: 3px solid transparent;
    transition: all .2s;
  }

  .nav-tab:hover {
    color: #0f8b7f;
  }

  .nav-tab.active {
    color: #0f8b7f;
    font-weight: bold;
    border-bottom-color: #0f8b7f;
  }

  .location-panel {
    padding-top: 20px;
  }

  .map-card {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 16px;
  }

  .map-canvas {
    position: relative;
    height: 400px;
    background: #f1f4f2;
    overflow: hidden;
  }

  .map-road {
    position: absolute;
    background: #fff;
  }

  .map-road.road-horizontal {
    left: 0;
    right: 0;
    top: 46%;
    height: 34px;
    border-top: 1px solid #e3e8e4;
    border-bottom: 1px solid #e3e8e4;
  }

  .map-road.road-vertical {
    top: 0;
    bottom: 0;
    left: 58%;
    width: 30px;
    border-left: 1px solid #e3e8e4;
    border-right: 1px solid #e3e8e4;
  }

  .map-block {
    position: absolute;
    background: #e4ebe7;
  }

  .map-block.block-a {
    left: 8%;
    top: 12%;
    width: 30%;
    height: 26%;
  }

  .map-block.block-b {
    right: 12%;
    top: 8%;
    width: 24%;
    height: 30%;
  }

  .map-block.block-c {
    left: 14%;
    bottom: 10%;
    width: 28%;
    height: 26%;
  }

  .map-block.block-d {
    right: 10%;
    bottom: 12%;
    width: 26%;
    height: 28%;
  }

  .map-block.block-e {
    left: 46%;
    bottom: 8%;
    width: 12%;
    height: 22%;
    background: #e8f2e3;
  }

  .map-marker {
    position: absolute;
    left: 50%;
    top: 44%;
    transform: translate(-50%, -100%);
    text-align: center;
  }

  .map-label {
    background: #fff;
    border: 1px solid #dbe6e3;
    box-shadow: 0 4px 14px rgba(0, 0, 0, .08);
    padding: 10px 16px;
    min-width: 280px;
    margin-bottom: 8px;
  }

  .map-label-name {
    font-size: 15px;
    font-weight: bold;
    color: #1c2b2a;
  }

  .map-label-address {
    margin-top: 6px;
    font-size: 13px;
    color: #7f918f;
  }

  .map-pin {
    width: 16px;
    height: 16px;
    border-radius: 50%;
    background: #0f8b7f;
    border: 3px solid #fff;
    box-shadow: 0 0 0 4px rgba(15, 139, 127, .25);
    margin: 0 auto;
  }

  .map-tip {
    position: absolute;
    left: 14px;
    bottom: 12px;
    font-size: 12px;
    color: #9aaba8;
  }

  .map-actions {
    display: flex;
    align-items: center;
    padding-top: 14px;
  }

  .map-hint {
    margin-left: 14px;
    font-size: 13px;
    color: #8a9b99;
  }

  .location-bottom {
    display: flex;
    margin-top: 18px;
  }

  .info-card {
    flex: 1;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 20px 24px;
  }

  .route-card {
    flex: 1;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 20px 24px;
    margin-left: 18px;
  }

  .card-title {
    display: flex;
    align-items: center;
    font-size: 18px;
    font-weight: bold;
    color: #1c2b2a;
    margin-bottom: 16px;
  }

  .card-title .bar {
    width: 4px;
    height: 18px;
    background: #0f8b7f;
    border-radius: 2px;
    margin-right: 10px;
  }

  .info-row {
    display: flex;
    padding: 9px 0;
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

  .info-value .link {
    color: #0f8b7f;
    cursor: pointer;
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

  .layout-panel {
    padding-top: 20px;
  }

  .layout-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    background: #fff;
    border: 1px solid #e6eeed;
    border-bottom: none;
    padding: 14px 20px;
  }

  .layout-toolbar-title {
    font-size: 18px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 2px;
  }

  .layout-toolbar-search {
    width: 300px;
  }

  .layout-main {
    display: flex;
    align-items: flex-start;
  }

  .layout-map {
    flex: 1;
  }

  .layout-side {
    width: 250px;
    margin-left: 18px;
    background: #fff;
    border: 1px solid #e6eeed;
    align-self: stretch;
  }

  .layout-side-title {
    height: 46px;
    line-height: 46px;
    padding: 0 18px;
    font-size: 15px;
    font-weight: bold;
    color: #1c2b2a;
    border-bottom: 1px solid #eef3f1;
  }

  .layout-building-list {
    max-height: 430px;
    overflow-y: auto;
  }

  .layout-building-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 52px;
    padding: 0 18px;
    font-size: 14px;
    color: #4c5f5d;
    cursor: pointer;
    border-left: 3px solid transparent;
    border-bottom: 1px solid #f3f8f6;
    transition: all .2s;
  }

  .layout-building-item:hover {
    background: #f3faf9;
    color: #0f8b7f;
  }

  .layout-building-item.active {
    background: #eef8f6;
    border-left-color: #0f8b7f;
    color: #0f8b7f;
    font-weight: bold;
  }

  .layout-building-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .layout-building-count {
    font-size: 12px;
    color: #9aaba8;
  }

  .layout-detail {
    display: flex;
    margin-top: 18px;
  }

  .layout-floor {
    flex: 1.2;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 20px 24px;
  }

  .floor-scroll {
    max-height: 320px;
    overflow-y: auto;
    padding-right: 6px;
  }

  .floor-block {
    margin-bottom: 20px;
  }

  .floor-name {
    font-size: 15px;
    font-weight: bold;
    color: #0f8b7f;
    padding-bottom: 8px;
    border-bottom: 1px dashed #eef3f1;
    margin-bottom: 12px;
  }

  .floor-dept-list {
    display: flex;
    flex-wrap: wrap;
  }

  .floor-dept {
    width: 210px;
    margin: 0 12px 12px 0;
    padding: 10px 14px;
    border: 1px solid #e6eeed;
    border-radius: 3px;
    cursor: pointer;
    transition: all .2s;
  }

  .floor-dept:hover {
    border-color: #0f8b7f;
    box-shadow: 0 4px 12px rgba(15, 139, 127, .12);
  }

  .floor-dept.active {
    border-color: #0f8b7f;
    background: #f3faf9;
  }

  .dep-name {
    display: block;
    font-size: 14px;
    color: #1c2b2a;
  }

  .dep-address {
    display: block;
    margin-top: 6px;
    font-size: 12px;
    color: #8a9b99;
  }

  .layout-route {
    flex: 1;
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 20px 24px;
    margin-left: 18px;
  }

  .route-form {
    display: flex;
  }

  .route-field {
    flex: 1;
    display: flex;
    align-items: center;
  }

  .route-field + .route-field {
    margin-left: 14px;
  }

  .route-field-label {
    width: 34px;
    font-size: 14px;
    color: #7f918f;
    flex-shrink: 0;
  }

  .route-steps {
    margin-top: 18px;
  }

  .route-step {
    display: flex;
    padding: 10px 0;
    border-bottom: 1px dashed #eef3f1;
  }

  .route-step-index {
    width: 22px;
    height: 22px;
    line-height: 22px;
    text-align: center;
    font-size: 12px;
    color: #fff;
    background: #0f8b7f;
    border-radius: 50%;
    margin-right: 12px;
    flex-shrink: 0;
  }

  .route-step-text {
    flex: 1;
    font-size: 14px;
    line-height: 22px;
    color: #33413f;
  }

  .route-empty {
    margin-top: 18px;
    padding: 18px;
    background: #f6fbfa;
    border: 1px dashed #cfe6e1;
    font-size: 13px;
    line-height: 22px;
    color: #7f918f;
  }

  .route-actions {
    margin-top: 16px;
  }

  .empty {
    text-align: center;
    color: #9aaba8;
    padding: 40px 0;
    font-size: 14px;
  }
</style>
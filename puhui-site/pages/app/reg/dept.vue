<template>
  <div class="mp-root">
<div class="page">
<div class="search-bar">
<span class="search-icon">⌕</span>
<input class="search-input" :value="keyword" @input="mpEvent('onKeyword', $event)" placeholder="请输入医生,科室或者常见问题" />
<span class="search-clear" v-if="keyword" @click="clearKeyword">✕</span>
</div>
<div class="filter-bar">
<div :class="`filter-item ${panel === 'dept' ? 'filter-active' : ''}`" data-panel="dept" @click="togglePanel">
<span class="filter-text">{{deptLabel}}</span>
<span :class="`filter-arrow ${panel === 'dept' ? 'arrow-up' : ''}`">▾</span>
</div>
<div :class="`filter-item ${panel === 'type' ? 'filter-active' : ''}`" data-panel="type" @click="togglePanel">
<span class="filter-text">{{activeType}}</span>
<span :class="`filter-arrow ${panel === 'type' ? 'arrow-up' : ''}`">▾</span>
</div>
<div :class="`filter-item ${panel === 'title' ? 'filter-active' : ''}`" data-panel="title" @click="togglePanel">
<span class="filter-text">{{activeTitle}}</span>
<span :class="`filter-arrow ${panel === 'title' ? 'arrow-up' : ''}`">▾</span>
</div>
<div :class="`filter-item ${panel === 'sort' ? 'filter-active' : ''}`" data-panel="sort" @click="togglePanel">
<span class="filter-text">{{activeSort}}</span>
<span :class="`filter-arrow ${panel === 'sort' ? 'arrow-up' : ''}`">▾</span>
</div>
</div>
<div class="panel-mask" v-if="panel" @click="closePanel"></div>
<div class="dept-panel" v-if="panel === 'dept'">
<div class="big-list">
<div :class="`big-item ${!activeBig && !selectedDept ? 'big-active' : ''}`" data-big="" @click="selectBig">全部科室</div>
<div :class="`big-item ${activeBig === item.bigname ? 'big-active' : ''}`" v-for="item in groups" :key="item.bigname" :data-big="item.bigname" @click="selectBig">{{item.bigname}}</div>
</div>
<div class="sub-list">
<div :class="`sub-item ${!selectedDept ? 'sub-active' : ''}`" data-dept="" data-code="" @click="selectDept">
<span>全部</span>
<span class="sub-check" v-if="!selectedDept">✓</span>
</div>
<div :class="`sub-item ${selectedDept === item.depname ? 'sub-active' : ''}`" v-for="item in subDepts" :key="item.depcode" :data-dept="item.depname" :data-code="item.depcode" @click="selectDept">
<span>{{item.depname}}</span>
<span class="sub-check" v-if="selectedDept === item.depname">✓</span>
</div>
</div>
</div>
<div class="option-panel" v-if="panel === 'type'">
<div :class="`option-item ${activeType === item ? 'option-active' : ''}`" v-for="item in typeOptions" :key="item" :data-type="item" @click="selectType">
<span>{{item}}</span>
<span class="sub-check" v-if="activeType === item">✓</span>
</div>
</div>
<div class="option-panel" v-if="panel === 'title'">
<div :class="`option-item ${activeTitle === item ? 'option-active' : ''}`" v-for="item in titleOptions" :key="item" :data-title="item" @click="selectTitle">
<span>{{item}}</span>
<span class="sub-check" v-if="activeTitle === item">✓</span>
</div>
</div>
<div class="option-panel" v-if="panel === 'sort'">
<div :class="`option-item ${activeSort === item ? 'option-active' : ''}`" v-for="item in sortOptions" :key="item" :data-sort="item" @click="selectSort">
<span>{{item}}</span>
<span class="sub-check" v-if="activeSort === item">✓</span>
</div>
</div>
<div class="doctor-list">
<div class="doctor-card" v-for="item in visibleDoctors" :key="item.docname" :data-doctor="item.docname" :data-depcode="item.depcode" :data-depname="item.depname" @click="goDoctor">
<div class="doc-avatar-wrap">
<img v-if="item.avatar" class="doc-avatar" :src="item.avatar" />
<div v-else class="doc-avatar doc-avatar-text">{{item.initial}}</div>
</div>
<div class="doc-main">
<div class="doc-name-row">
<span class="doc-name">{{item.docname}}</span>
<span class="doc-title">{{item.title}}</span>
</div>
<div class="doc-dept">{{item.depname}}</div>
<div class="doc-skill">擅长：{{item.skill}}</div>
<div class="doc-stats">
<span class="stat">服务量：{{item.serviceCount}}</span>
<span class="stat">评分：<span class="stat-rating">{{item.rating}}</span></span>
<span class="stat stat-wait">平均等待：{{item.waitMinutes}}分钟</span>
</div>
</div>
<div class="doc-action">{{mode === 'online' ? '问诊' : '挂号'}}</div>
</div>
<div class="empty-tip" v-if="loading">医生加载中...</div>
<div class="empty-tip" v-if="!loading && !visibleDoctors.length">暂无符合条件的医生</div>
<div class="no-more" v-if="!loading && visibleDoctors.length">没有更多了</div>
</div>
</div>
<div class="notice-mask" v-if="showNotice">
<div class="notice-box">
<div class="notice-title">患者须知</div>
<div class="notice-scroll">
<div :class="`notice-item ${item.indent ? 'notice-indent' : ''}`" v-for="item in notices" :key="item.id">
<span v-for="seg in item.segments" :key="seg.text" :class="seg.em ? 'notice-em' : ''">{{seg.text}}</span>
</div>
</div>
<div class="notice-confirm" @click="confirmNotice">确认</div>
</div>
</div>
  </div>
</template>

<script>
const HOSCODE = "1000_0";

//筛选栏文案上限 6 个字，超出部分以省略号代替，避免撑破一行
const LABEL_MAX_CHARS = 6;

const shortLabel = (text) => {
  const value = String(text || "").trim();
  if (value.length <= LABEL_MAX_CHARS) return value;
  return `${value.slice(0, LABEL_MAX_CHARS)}…`;
};

const FALLBACK_GROUPS = [
  {
    bigname: "内科",
    depList: [
      { depcode: "fb-xnk", depname: "心血管内科" },
      { depcode: "fb-xhnk", depname: "消化内科" }
    ]
  },
  {
    bigname: "外科",
    depList: [{ depcode: "fb-gk", depname: "骨科" }]
  },
  {
    bigname: "专科",
    depList: [{ depcode: "fb-pfk", depname: "皮肤专科" }]
  }
];

const FALLBACK_DOCTORS = [
  {
    docname: "张明远",
    title: "主任医师",
    depcode: "fb-xnk",
    depname: "心血管内科",
    skill: "冠心病、高血压、心律失常的诊治",
    serviceCount: 1243,
    rating: "5.0",
    waitMinutes: 13,
    amount: 30
  },
  {
    docname: "李静怡",
    title: "副主任医师",
    depcode: "fb-xnk",
    depname: "心血管内科",
    skill: "心力衰竭、心肌病、心脏康复",
    serviceCount: 986,
    rating: "4.9",
    waitMinutes: 11,
    amount: 20
  },
  {
    docname: "王建国",
    title: "主治医师",
    depcode: "fb-gk",
    depname: "骨科",
    skill: "颈椎病、腰椎间盘突出、关节损伤",
    serviceCount: 721,
    rating: "4.9",
    waitMinutes: 9,
    amount: 15
  },
  {
    docname: "赵晓彤",
    title: "主任医师",
    depcode: "fb-pfk",
    depname: "皮肤专科",
    skill: "湿疹、银屑病、痤疮的规范治疗",
    serviceCount: 1532,
    rating: "5.0",
    waitMinutes: 15,
    amount: 30
  }
];

const TYPE_OPTIONS = ["全部", "专科", "特需"];
const TITLE_OPTIONS = ["全部", "主任医师", "副主任医师", "主治医师"];
const SORT_OPTIONS = ["综合", "服务量", "等待时间", "好评"];

const isVipDept = (depname) => String(depname || "").indexOf("特需") >= 0;
const isSpecialDept = (depname) => {
  const name = String(depname || "");
  return name.indexOf("专科") >= 0 || name.indexOf("专病") >= 0;
};

const matchType = (depname, type) => {
  if (type === "特需") return isVipDept(depname);
  if (type === "专科") return isSpecialDept(depname) && !isVipDept(depname);
  return true;
};

const buildNotices = () => [
  {
    id: "n1",
    indent: false,
    segments: [
      { text: "1.患者下单后30分钟内医生未回复，本次问诊将取消", em: true },
      { text: "，问诊费将在2个工作日内按原支付路径返回。", em: false }
    ]
  },
  {
    id: "n2",
    indent: false,
    segments: [
      { text: "2.问诊效期48小时", em: true },
      { text: "，问诊条数20条，请尽量集中提出您的问题，以便于医生集中回复，节省您的时间。", em: false }
    ]
  },
  {
    id: "n3",
    indent: false,
    segments: [
      { text: "3.此服务效期较短，如服务到期问题仍未回答完毕请通过以下方式联系客服处理。", em: false }
    ]
  },
  {
    id: "n4",
    indent: true,
    segments: [
      { text: "①服务电话：028-87394676（工作日上午9:00-12:00，下午14:00-17:30）。", em: false }
    ]
  },
  {
    id: "n5",
    indent: true,
    segments: [
      { text: "②在线反馈渠道：页面右侧【在线支持】-在线反馈。在此留下您的问题，工作人员将为您处理。", em: false }
    ]
  }
];

import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    mode: "booking",
    patient: "",
    user: null,
    keyword: "",
    loading: true,
    usingDemo: false,
    groups: [],
    activeBig: "",
    selectedDept: "",
    selectedCode: "",
    subDepts: [],
    typeOptions: TYPE_OPTIONS,
    titleOptions: TITLE_OPTIONS,
    sortOptions: SORT_OPTIONS,
    activeType: "全部",
    activeTitle: "全部",
    activeSort: "综合",
    panel: "",
    deptLabel: "全部科室",
    doctors: [],
    visibleDoctors: [],
    notices: buildNotices(),
    showNotice: false
  
    }
  },

  methods: {
onLoad(options) {
    const mode = options && options.mode === "online" ? "online" : "booking";
    const patient = decodeURIComponent((options && options.patient) || "") || wx.getStorageSync("med_patient") || "";
    const user = wx.getStorageSync("med_user") || null;
    this.setData({ mode, patient, user, showNotice: mode === "online" });
    wx.setNavigationBarTitle({ title: mode === "online" ? "在线问诊 · 选择医生" : "医生列表" });
    this.loadDepts();
    this.loadDoctors();
  },

  loadDepts() {
    wx.request({
      url: `${BASE_URL}/api/hosp/department/nav/${HOSCODE}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          const groups = list.map((item) => ({
            bigname: item.bigname,
            bigcode: item.bigcode,
            depList: (item.depList || []).map((dept) => ({
              depcode: dept.depcode,
              depname: dept.depname
            }))
          })).filter((item) => item.depList.length > 0);
          if (groups.length > 0) {
            this.setData({ groups }, () => {
              this.refreshSub();
              this.loadDoctors();
            });
            return;
          }
        }
        this.setData({ groups: FALLBACK_GROUPS });
        this.refreshSub();
      },
      fail: () => {
        this.setData({ groups: FALLBACK_GROUPS });
        this.refreshSub();
      }
    });
  },

  refreshSub() {
    const group = this.data.groups.find((item) => item.bigname === this.data.activeBig);
    this.setData({ subDepts: group ? group.depList : [] });
  },

  scopeTarget() {
    if (this.data.selectedCode) {
      return { code: this.data.selectedCode, name: this.data.selectedDept };
    }
    const group = this.data.groups.find((item) => item.bigname === this.data.activeBig);
    if (group && group.depList.length) {
      return { code: group.depList[0].depcode, name: group.depList[0].depname };
    }
    return { code: "", name: "" };
  },

  loadDoctors() {
    const target = this.scopeTarget();
    this.setData({ loading: true });
    wx.request({
      url: `${BASE_URL}/api/hosp/department/doctor/list/${HOSCODE}?depcode=${encodeURIComponent(target.code)}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          this.applyDoctors(list, false);
          return;
        }
        this.loadDeptDoctors(target);
      },
      fail: () => this.loadDeptDoctors(target)
    });
  },

  // 旧版后端没有医生列表接口，退回按科室查询医生
  loadDeptDoctors(target) {
    if (!target.code) {
      this.applyDoctors(this.fallbackDoctors(target), true);
      return;
    }
    wx.request({
      url: `${BASE_URL}/api/hosp/department/doctors/${HOSCODE}/${encodeURIComponent(target.code)}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          this.applyDoctors(list.map((item) => Object.assign({}, item, {
            depcode: target.code,
            depname: target.name || item.depname
          })), false);
          return;
        }
        this.applyDoctors(this.fallbackDoctors(target), true);
      },
      fail: () => this.applyDoctors(this.fallbackDoctors(target), true)
    });
  },

  fallbackDoctors(target) {
    const depcode = target && target.code ? target.code : "";
    if (!depcode) return FALLBACK_DOCTORS;
    const matched = FALLBACK_DOCTORS.filter((item) => item.depcode === depcode);
    if (matched.length) return matched;
    return FALLBACK_DOCTORS.map((item) => Object.assign({}, item, {
      depcode,
      depname: (target && target.name) || item.depname
    }));
  },

  applyDoctors(list, usingDemo) {
    const doctors = list.map((item) => ({
      docname: item.docname || "医师",
      title: item.title || "医师",
      depcode: item.depcode || "",
      depname: item.depname || "门诊",
      skill: item.skill || "综合诊疗",
      avatar: item.avatar || "",
      amount: item.amount,
      initial: String(item.docname || "医").slice(0, 1),
      serviceCount: Number(item.serviceCount || 0),
      rating: item.rating || "5.0",
      waitMinutes: Number(item.waitMinutes || 0)
    }));
    this.setData({ doctors, loading: false, usingDemo }, () => this.refreshVisible());
  },

  refreshVisible() {
    const kw = this.data.keyword.trim();
    const scopeCodes = [];
    if (!kw) {
      if (this.data.selectedCode) {
        scopeCodes.push(this.data.selectedCode);
      } else if (this.data.activeBig) {
        const group = this.data.groups.find((item) => item.bigname === this.data.activeBig);
        if (group) group.depList.forEach((dept) => scopeCodes.push(dept.depcode));
      }
    }
    let list = this.data.doctors.filter((item) => {
      if (scopeCodes.length && item.depcode && scopeCodes.indexOf(item.depcode) < 0) return false;
      if (!matchType(item.depname, this.data.activeType)) return false;
      if (this.data.activeTitle !== "全部" && item.title.indexOf(this.data.activeTitle) < 0) return false;
      if (kw) {
        const text = `${item.docname} ${item.depname} ${item.skill}`;
        if (text.indexOf(kw) < 0) return false;
      }
      return true;
    });
    if (this.data.activeSort === "服务量") {
      list = list.slice().sort((a, b) => b.serviceCount - a.serviceCount);
    } else if (this.data.activeSort === "等待时间") {
      list = list.slice().sort((a, b) => a.waitMinutes - b.waitMinutes);
    } else if (this.data.activeSort === "好评") {
      list = list.slice().sort((a, b) => parseFloat(b.rating) - parseFloat(a.rating));
    }
    this.setData({
      visibleDoctors: list,
      deptLabel: shortLabel(this.data.selectedDept || this.data.activeBig || "全部科室")
    });
  },

  togglePanel(e) {
    const panel = e.currentTarget.dataset.panel;
    if (!panel) return;
    this.setData({ panel: this.data.panel === panel ? "" : panel });
  },

  closePanel() {
    if (!this.data.panel) return;
    this.setData({ panel: "" });
  },

  selectBig(e) {
    const big = e.currentTarget.dataset.big || "";
    this.setData({ activeBig: big, selectedDept: "", selectedCode: "" }, () => {
      this.refreshSub();
      this.loadDoctors();
    });
  },

  selectDept(e) {
    const dept = e.currentTarget.dataset.dept || "";
    const code = e.currentTarget.dataset.code || "";
    this.setData({ selectedDept: dept, selectedCode: code, panel: "" }, () => this.loadDoctors());
  },

  selectType(e) {
    const type = e.currentTarget.dataset.type;
    if (!type) return;
    this.setData({ activeType: type, panel: "" }, () => this.refreshVisible());
  },

  selectTitle(e) {
    const title = e.currentTarget.dataset.title;
    if (!title) return;
    this.setData({ activeTitle: title, panel: "" }, () => this.refreshVisible());
  },

  selectSort(e) {
    const sort = e.currentTarget.dataset.sort;
    if (!sort) return;
    this.setData({ activeSort: sort, panel: "" }, () => this.refreshVisible());
  },

  onKeyword(e) {
    this.setData({ keyword: e.detail.value || "" }, () => this.refreshVisible());
  },

  clearKeyword() {
    this.setData({ keyword: "" }, () => this.refreshVisible());
  },

  goDoctor(e) {
    const ds = e.currentTarget.dataset;
    const dept = ds.depname || this.data.selectedDept || "门诊";
    const code = ds.depcode || this.data.selectedCode || "";
    const user = wx.getStorageSync("med_user") || null;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "选择医生前需要先完成实名登录，请返回首页登录后再继续。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    wx.navigateTo({
      url: `/pages/reg/slot/slot?dept=${encodeURIComponent(dept)}&depcode=${encodeURIComponent(code)}&mode=${this.data.mode}&patient=${encodeURIComponent(this.data.patient)}&doctor=${encodeURIComponent(ds.doctor || "")}`
    });
  },

  confirmNotice() {
    this.setData({ showNotice: false, panel: "" });
  },

  goBack() {
    wx.navigateBack();
  }
}
}
</script>

<style scoped>
.mp-root {
  background: #f5f6f8;
  padding-bottom: 15px;
}

.page {
  min-height: calc(100vh - 44px);
}

.search-bar {
  display: flex;
  align-items: center;
  background: #f5f6f8;
  padding: 9px 12px;
}

.search-icon {
  font-size: 15px;
  color: #9aa0a6;
  margin-right: 6px;
}

.search-input {
  flex: 1;
  height: 34px;
  background: #eceef1;
  border-radius: 17px;
  padding: 0 14px;
  font-size: 13px;
  color: #1f2937;
}

.search-ph {
  color: #a9b0b8;
  font-size: 13px;
}

.search-clear {
  font-size: 13px;
  color: #9aa0a6;
  padding: 0 3px 0 8px;
}

.filter-bar {
  position: relative;
  z-index: 10;
  display: flex;
  align-items: center;
  background: #fff;
  height: 46px;
  border-bottom: 0.5px solid #f0f1f3;
}

.filter-item {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.filter-text {
  font-size: 14px;
  color: #222;
  max-width: 100%;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.filter-active .filter-text {
  color: #00a870;
  font-weight: 700;
}

.filter-arrow {
  font-size: 10px;
  color: #b6bcc3;
  margin-left: 4px;
  transform: rotate(0deg);
  transition: transform 0.15s;
}

.filter-active .filter-arrow {
  color: #00a870;
}

.arrow-up {
  transform: rotate(180deg);
}

.panel-mask {
  position: fixed;
  left: 50%;
  right: auto;
  top: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.35);
  z-index: 8;
 transform: translateX(-50%); width: 100%; max-width: 480px;}

.dept-panel {
  position: relative;
  z-index: 9;
  display: flex;
  background: #fff;
  height: 310px;
  max-height: 60vh;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.06);
}

.big-list {
  width: 32%;
  height: 100%;
  background: #f7f8fa;
}

.sub-list {
  width: 68%;
  height: 100%;
}

.big-item {
  padding: 15px 12px;
  font-size: 14px;
  color: #333;
}

.big-active {
  color: #00a870;
  font-weight: 700;
  background: #fff;
}

.sub-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 14px;
  font-size: 14px;
  color: #333;
  border-bottom: 0.5px solid #f2f3f5;
}

.sub-active {
  color: #00a870;
  font-weight: 700;
}

.sub-check {
  color: #00a870;
  font-size: 14px;
  font-weight: 700;
}

.option-panel {
  position: relative;
  z-index: 9;
  background: #fff;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.06);
}

.option-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 15px;
  font-size: 14px;
  color: #333;
  border-bottom: 0.5px solid #f2f3f5;
}

.option-active {
  color: #00a870;
  font-weight: 700;
}

.doctor-list {
  padding: 8px 12px 0;
}

.doctor-card {
  display: flex;
  align-items: flex-start;
  background: #fff;
  border-radius: 7px;
  padding: 13px 11px;
  margin-bottom: 8px;
}

.doc-avatar-wrap {
  width: 48px;
  height: 48px;
  margin-right: 10px;
  flex-shrink: 0;
}

.doc-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #e6f7f0;
}

.doc-avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 700;
  color: #00a870;
}

.doc-main {
  flex: 1;
  min-width: 0;
}

.doc-name-row {
  display: flex;
  align-items: center;
}

.doc-name {
  font-size: 15px;
  font-weight: 700;
  color: #1a1a1a;
  margin-right: 7px;
}

.doc-title {
  font-size: 11px;
  color: #00a870;
  background: #eaf8f2;
  border-radius: 3px;
  padding: 1.5px 5px;
}

.doc-dept {
  font-size: 12px;
  color: #5b6470;
  margin-top: 5px;
}

.doc-skill {
  font-size: 11.5px;
  color: #8a929c;
  line-height: 1.5;
  margin-top: 4px;
}

.doc-stats {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  margin-top: 7px;
}

.stat {
  font-size: 10.5px;
  color: #6b7480;
  margin-right: 9px;
  white-space: nowrap;
}

.stat:last-child {
  margin-right: 0;
}

.stat-rating {
  color: #e5484d;
  font-weight: 600;
}

.stat-wait {
  color: #e8710a;
}

.doc-action {
  align-self: center;
  font-size: 12px;
  color: #00a870;
  border: 0.5px solid #00a870;
  border-radius: 13px;
  padding: 4px 11px;
  margin-left: 6px;
}

.empty-tip {
  text-align: center;
  font-size: 12px;
  color: #9aa3ad;
  padding: 30px 0;
}

.demo-tip {
  font-size: 11px;
  color: #b45309;
  background: #fffbeb;
  border-radius: 5px;
  padding: 7px 9px;
  margin-bottom: 8px;
}

.no-more {
  text-align: center;
  font-size: 12px;
  color: #a3abb4;
  padding: 15px 0 20px;
}

.notice-mask {
  position: fixed;
  left: 50%;
  right: auto;
  top: 0;
  bottom: 0;
  background: rgba(15, 23, 42, 0.55);
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 24px;
 transform: translateX(-50%); width: 100%; max-width: 480px; box-sizing: border-box;}

.notice-box {
  width: 100%;
  max-height: 76vh;
  background: #1f2937;
  border-radius: 10px;
  padding: 18px 16px 12px;
  display: flex;
  flex-direction: column;
}

.notice-title {
  text-align: center;
  font-size: 16px;
  font-weight: 700;
  color: #f8fafc;
  margin-bottom: 13px;
}

.notice-scroll {
  flex: 1;
  max-height: 56vh;
}

.notice-item {
  font-size: 13px;
  line-height: 1.8;
  color: #cbd5e1;
  margin-bottom: 9px;
}

.notice-indent {
  padding-left: 20px;
}

.notice-em {
  color: #f97316;
  font-weight: 700;
}

.notice-confirm {
  margin-top: 14px;
  text-align: center;
  font-size: 15px;
  font-weight: 700;
  color: #10b981;
  padding: 10px 0 3px;
}
</style>

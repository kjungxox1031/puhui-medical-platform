<template>
  <div class="mp-root">
<div class="page">
<div class="triage-banner" @click="goTriage">
<div class="banner-left">
<span class="banner-icon">?</span>
<span class="banner-text">不知道挂什么科室？</span>
</div>
<span class="banner-link">使用智能导诊 ›</span>
</div>
<div class="body">
<div class="side">
<div v-if="historyDoctors.length" id="side-history-doc" :class="`side-item ${activeKey === 'history-doc' ? 'side-active' : ''}`" data-key="history-doc" @click="selectSide">
<span class="side-icon">医</span>
<span class="side-text">看过的医生</span>
</div>
<div v-if="historyDepts.length" id="side-history-dept" :class="`side-item ${activeKey === 'history-dept' ? 'side-active' : ''}`" data-key="history-dept" @click="selectSide">
<span class="side-icon">科</span>
<span class="side-text">看过的科室</span>
</div>
<div v-for="item in deptList" :key="item.depcode" :id="item.anchor ? 'dept-' + item.letter : 'dept-' + item.depcode" :class="`side-item ${activeKey === 'dept:' + item.depcode ? 'side-active' : ''}`" :data-key="`dept:${item.depcode}`" @click="selectSide">
<span class="side-text">{{item.depname}}</span>
</div>
<div class="side-pad"></div>
</div>
<div class="pane">
<div v-if="loading" class="pane-tip">医生加载中...</div>
<template v-else-if="rightMode === 'depts'">
<div v-for="item in historyDepts" :key="item.depname" class="dept-card" :data-depcode="item.depcode" :data-depname="item.depname" @click="goDept">
<div class="dept-card-main">
<span class="dept-card-name">{{item.depname}}</span>
<span class="dept-card-sub">{{item.bigname || '门诊科室'}}</span>
</div>
<span class="dept-card-arrow">›</span>
</div>
<div v-if="!historyDepts.length" class="pane-tip">{{emptyText}}</div>
</template>
<template v-else>
<div v-for="item in doctors" :key="item.docname" class="doc-row" :data-doctor="item.docname" :data-depname="item.depname" :data-depcode="item.depcode" @click="goDoctor">
<img v-if="item.avatar" class="doc-avatar" :src="item.avatar" />
<div v-else class="doc-avatar doc-avatar-ph">{{item.initial}}</div>
<div class="doc-info">
<div class="doc-line">
<span class="doc-name">{{item.docname}}</span>
<span class="doc-title">{{item.title}}</span>
</div>
<span class="doc-dept">{{item.depname}}</span>
<span v-if="item.hasSlot" class="doc-slot">有号</span>
<span v-else-if="item.slotKnown" class="doc-slot doc-slot-off">约满</span>
</div>
</div>
<div v-if="!doctors.length" class="pane-tip">{{emptyText}}</div>
<div v-if="doctors.length" class="pane-pad"></div>
</template>
</div>
<div class="alphabet">
<span v-for="item in letters" :key="item" class="letter" :data-letter="item" @click="tapLetter">{{item}}</span>
</div>
</div>
</div>
  </div>
</template>

<script>
const HOSCODE = "1000_0";
import booking from '~/utils/booking.js'

const FALLBACK_DEPTS = [
  { depcode: "fb-xnk", depname: "心血管内科", bigname: "内科" },
  { depcode: "fb-xhnk", depname: "消化内科", bigname: "内科" },
  { depcode: "fb-gk", depname: "骨科", bigname: "外科" },
  { depcode: "fb-pfk", depname: "皮肤科", bigname: "皮肤科" }
];

const PINYIN_INITIAL = {
  "儿": "E", "童": "T", "内": "N", "外": "W", "中": "Z", "医": "Y", "多": "D", "病": "B",
  "同": "T", "治": "Z", "门": "M", "诊": "Z", "院": "Y", "理": "L", "会": "H", "艾": "A",
  "滋": "Z", "彩": "C", "超": "C", "室": "S", "学": "X", "联": "L", "合": "H", "耳": "E",
  "鼻": "B", "咽": "Y", "喉": "H", "头": "T", "颈": "J", "肺": "F", "癌": "A", "心": "X",
  "风": "F", "湿": "S", "免": "M", "疫": "Y", "慢": "M", "管": "G", "腹": "F", "部": "B",
  "肿": "Z", "瘤": "L", "妇": "F", "产": "C", "骨": "G", "眼": "Y", "皮": "P", "口": "K",
  "腔": "K", "精": "J", "神": "S", "血": "X", "液": "Y", "泌": "M", "尿": "N", "消": "X",
  "化": "H", "呼": "H", "吸": "X", "感": "G", "染": "R", "急": "J", "麻": "M", "醉": "Z",
  "影": "Y", "像": "X", "检": "J", "验": "Y", "营": "Y", "养": "Y", "疼": "T", "痛": "T",
  "老": "L", "年": "N", "全": "Q", "小": "X", "男": "N", "乳": "R", "甲": "J", "状": "Z",
  "肛": "G", "肠": "C", "肝": "G", "胆": "D", "胰": "Y", "胃": "W", "肾": "S", "脑": "N",
  "创": "C", "伤": "S", "烧": "S", "整": "Z", "形": "X", "美": "M", "容": "R", "牙": "Y",
  "正": "Z", "畸": "J", "修": "X", "复": "F", "种": "Z", "植": "Z", "药": "Y", "护": "H",
  "体": "T", "保": "B", "预": "Y", "防": "F", "健": "J", "康": "K", "西": "X", "特": "T",
  "需": "X", "专": "Z", "综": "Z", "高": "G", "压": "Y", "糖": "T", "区": "Q", "经": "J",
  "肌": "J", "肉": "R", "关": "G", "节": "J", "脊": "J", "柱": "Z", "腰": "Y", "腿": "T",
  "足": "Z", "手": "S", "臂": "B", "运": "Y", "动": "D", "疗": "L", "未": "W", "知": "Z",
  "其": "Q", "他": "T", "余": "Y", "及": "J", "与": "Y", "和": "H", "分": "F", "生": "S",
  "殖": "Z", "计": "J", "划": "H", "育": "Y", "孕": "Y", "幼": "Y", "传": "C", "结": "J",
  "核": "H", "寄": "J", "虫": "C", "性": "X", "职": "Z", "业": "Y", "环": "H", "境": "J",
  "卫": "W", "放": "F", "射": "S", "介": "J", "入": "R", "毒": "D", "菌": "J", "真": "Z",
  "微": "W", "物": "W", "基": "J", "因": "Y", "遗": "Y", "变": "B", "态": "T", "反": "F",
  "应": "Y", "过": "G", "敏": "M", "脱": "T", "睡": "S", "眠": "M", "姑": "G", "息": "X",
  "安": "A", "宁": "N", "发": "F", "热": "R", "咳": "K", "嗽": "S", "胸": "X", "月": "Y",
  "干": "G"
};

const letterOf = (name) => {
  const text = String(name || "").trim();
  if (!text) return "#";
  const first = text.charAt(0);
  if (/[A-Za-z]/.test(first)) return first.toUpperCase();
  return PINYIN_INITIAL[first] || "#";
};

const sortByLetter = (a, b) => {
  if (a.letter === b.letter) return a.depname.localeCompare(b.depname);
  if (a.letter === "#") return 1;
  if (b.letter === "#") return -1;
  return a.letter < b.letter ? -1 : 1;
};

import { wx, BASE_URL, mpPageMixin, getCurrentPages } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    patient: "",
    user: null,
    deptList: [],
    letters: [],
    activeKey: "",
    activeTitle: "",
    scrollToId: "",
    historyDoctors: [],
    historyDepts: [],
    rightMode: "doctors",
    doctors: [],
    loading: true,
    emptyText: ""
  
    }
  },

  methods: {
onLoad(options) {
    const patient = decodeURIComponent((options && options.patient) || "") || wx.getStorageSync("med_patient") || "";
    const user = wx.getStorageSync("med_user") || null;
    this._initDept = decodeURIComponent((options && options.dept) || "");
    this.setData({ patient, user });
    this.loadDepts();
    this.loadHistory();
  },

  loadDepts() {
    wx.request({
      url: `${BASE_URL}/api/hosp/department/nav/${HOSCODE}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        const raw = [];
        if (Array.isArray(list)) {
          list.forEach((group) => {
            (group.depList || []).forEach((dept) => {
              if (dept && dept.depcode && dept.depname) {
                raw.push({ depcode: dept.depcode, depname: dept.depname, bigname: group.bigname || "" });
              }
            });
          });
        }
        this.applyDepts(raw.length ? raw : FALLBACK_DEPTS);
      },
      fail: () => this.applyDepts(FALLBACK_DEPTS)
    });
  },

  applyDepts(raw) {
    const seen = {};
    const list = [];
    raw.forEach((item) => {
      if (seen[item.depcode]) return;
      seen[item.depcode] = true;
      list.push({ depcode: item.depcode, depname: item.depname, bigname: item.bigname || "", letter: letterOf(item.depname) });
    });
    list.sort(sortByLetter);
    const anchors = {};
    const letters = [];
    list.forEach((item) => {
      item.anchor = !anchors[item.letter];
      if (!anchors[item.letter]) {
        anchors[item.letter] = true;
        letters.push(item.letter);
      }
    });
    this.setData({ deptList: list, letters });
    this._deptsReady = true;
    this.afterLoad();
  },

  loadHistory() {
    const header = {};
    if (this.data.user && this.data.user.token) header.token = this.data.user.token;
    wx.request({
      url: `${BASE_URL}/api/init?patient=${encodeURIComponent(this.data.patient)}`,
      header,
      timeout: 8000,
      success: (r) => {
        const remote = r.data && r.data.code === 200 && r.data.data ? r.data.data.orders : [];
        this.buildHistory(remote || []);
      },
      fail: () => this.buildHistory([])
    });
  },

  buildHistory(remoteOrders) {
    const patient = this.data.patient;
    const remote = booking.normalizeOrders(remoteOrders || [], patient);
    const local = booking.getLocalOrders().filter((item) => item.patient === patient);
    const orders = booking.mergeOrders(remote, local).filter((item) => {
      if (item.patient && item.patient !== patient) return false;
      return !booking.isCanceled(item) && booking.visitTypeOf(item) !== "online";
    });
    const docs = [];
    const depts = [];
    const docKeys = {};
    const deptKeys = {};
    orders.forEach((item) => {
      const depname = String(item.dept || "").trim();
      if (!depname) return;
      if (!deptKeys[depname]) {
        deptKeys[depname] = true;
        depts.push({ depname, depcode: "", bigname: "", letter: letterOf(depname), time: item.time || item.date_text || "" });
      }
      const docname = String(item.doctor || "").trim();
      if (!docname) return;
      const key = `${depname}|${docname}`;
      if (docKeys[key]) return;
      docKeys[key] = true;
      docs.push({
        docname,
        depname,
        depcode: "",
        title: item.title || "",
        avatar: "",
        initial: docname.slice(0, 1),
        hasSlot: false,
        slotKnown: false
      });
    });
    this._historyRaw = { docs, depts };
    this._historyReady = true;
    this.afterLoad();
  },

  afterLoad() {
    if (!this._deptsReady || !this._historyReady || this._inited) return;
    this._inited = true;
    this.enrichHistory();
  },

  enrichHistory() {
    const raw = this._historyRaw || { docs: [], depts: [] };
    const depts = raw.depts.map((item) => {
      const found = this.data.deptList.find((dept) => dept.depname === item.depname);
      return Object.assign({}, item, { depcode: found ? found.depcode : "" });
    });
    const docs = raw.docs.map((item) => {
      const dept = depts.find((d) => d.depname === item.depname);
      return Object.assign({}, item, { depcode: dept ? dept.depcode : "" });
    });
    const depcodes = [];
    depts.forEach((item) => {
      if (item.depcode && depcodes.indexOf(item.depcode) < 0) depcodes.push(item.depcode);
    });
    const targets = depcodes.slice(0, 4);
    if (!targets.length) {
      this.setData({ historyDepts: depts, historyDoctors: docs });
      this.initActive();
      return;
    }
    let pending = targets.length;
    const done = () => {
      pending -= 1;
      if (pending > 0) return;
      this.setData({ historyDepts: depts, historyDoctors: docs });
      this.initActive();
    };
    targets.forEach((depcode) => {
      wx.request({
        url: `${BASE_URL}/api/hosp/department/doctor/list/${HOSCODE}?depcode=${encodeURIComponent(depcode)}`,
        timeout: 8000,
        success: (r) => {
          const list = r.data && r.data.code === 200 ? r.data.data : null;
          if (Array.isArray(list)) {
            list.forEach((item) => {
              docs.forEach((doc) => {
                if (doc.docname !== item.docname) return;
                if (item.depcode && doc.depcode && item.depcode !== doc.depcode) return;
                doc.hasSlot = Number(item.availableNumber) > 0;
                doc.slotKnown = true;
                doc.title = doc.title || item.title || "";
                doc.avatar = item.avatar || "";
                doc.depcode = doc.depcode || item.depcode || depcode;
              });
            });
          }
          done();
        },
        fail: done
      });
    });
  },

  initActive() {
    const initDept = this._initDept || "";
    if (initDept) {
      const matched = this.data.deptList.find((item) => item.depcode === initDept || item.depname === initDept)
        || this.data.deptList.find((item) => item.depname.indexOf(initDept) >= 0 || initDept.indexOf(item.depname) >= 0);
      if (matched) {
        this.selectKey(`dept:${matched.depcode}`, matched.depname);
        this.setData({ scrollToId: `dept-${matched.letter}` });
        return;
      }
    }
    if (this.data.historyDoctors.length) {
      this.selectKey("history-doc");
      return;
    }
    if (this.data.deptList.length) {
      const first = this.data.deptList[0];
      this.selectKey(`dept:${first.depcode}`, first.depname);
      return;
    }
    this.setData({ loading: false, emptyText: "暂无可选科室" });
  },

  selectKey(key, depname) {
    if (!key) return;
    if (key === "history-doc") {
      this.setData({
        activeKey: key,
        activeTitle: "看过的医生",
        rightMode: "doctors",
        doctors: this.data.historyDoctors,
        loading: false,
        emptyText: "暂无看诊记录"
      });
      return;
    }
    if (key === "history-dept") {
      this.setData({
        activeKey: key,
        activeTitle: "看过的科室",
        rightMode: "depts",
        doctors: [],
        loading: false,
        emptyText: "暂无看诊记录"
      });
      return;
    }
    const depcode = key.replace("dept:", "");
    const dept = this.data.deptList.find((item) => item.depcode === depcode);
    this.setData({ activeKey: key, activeTitle: dept ? dept.depname : (depname || "科室") });
    this.loadDoctors(depcode);
  },

  selectSide(e) {
    const key = e.currentTarget.dataset.key;
    this.selectKey(key);
  },

  loadDoctors(depcode) {
    this.setData({ loading: true, rightMode: "doctors", doctors: [], emptyText: "" });
    wx.request({
      url: `${BASE_URL}/api/hosp/department/doctor/list/${HOSCODE}?depcode=${encodeURIComponent(depcode)}`,
      timeout: 8000,
      success: (r) => {
        const list = r.data && r.data.code === 200 ? r.data.data : null;
        if (Array.isArray(list) && list.length > 0) {
          this.setData({ doctors: list.map(this.normalizeDoctor), loading: false, emptyText: "该科室暂无可约医生" });
          return;
        }
        this.setData({ doctors: [], loading: false, emptyText: "该科室暂无可约医生" });
      },
      fail: () => this.setData({ doctors: [], loading: false, emptyText: "医生信息加载失败，请稍后重试" })
    });
  },

  normalizeDoctor(item) {
    const docname = item.docname || "医师";
    return {
      docname,
      depname: item.depname || "门诊",
      depcode: item.depcode || "",
      title: item.title || "医师",
      skill: item.skill || "",
      avatar: item.avatar || "",
      initial: docname.slice(0, 1),
      hasSlot: Number(item.availableNumber || 0) > 0,
      slotKnown: true
    };
  },

  tapLetter(e) {
    const letter = e.currentTarget.dataset.letter;
    const target = this.data.deptList.find((item) => item.letter === letter);
    if (!target) {
      wx.showToast({ title: `暂无 ${letter} 开头的科室`, icon: "none" });
      return;
    }
    this.setData({ scrollToId: `dept-${letter}` });
  },

  goDept(e) {
    const depcode = e.currentTarget.dataset.depcode || "";
    const depname = e.currentTarget.dataset.depname || "";
    if (!depcode) {
      wx.showToast({ title: "该科室暂未开通线上挂号", icon: "none" });
      return;
    }
    this.selectKey(`dept:${depcode}`, depname);
    const target = this.data.deptList.find((item) => item.depcode === depcode);
    if (target && target.letter) {
      this.setData({ scrollToId: `dept-${target.letter}` });
    }
  },

  goDoctor(e) {
    const ds = e.currentTarget.dataset;
    const dept = ds.depname || this.data.activeTitle || "门诊";
    const code = ds.depcode || "";
    const doctor = ds.doctor || "";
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
      url: `/pages/reg/slot/slot?dept=${encodeURIComponent(dept)}&depcode=${encodeURIComponent(code)}&doctor=${encodeURIComponent(doctor)}&mode=booking&patient=${encodeURIComponent(this.data.patient)}`
    });
  },

  goTriage() {
    const pages = getCurrentPages();
    let index = -1;
    pages.forEach((page, i) => {
      if (page.route === "pages/index/index") index = i;
    });
    if (index < 0) {
      wx.showToast({ title: "请返回首页使用智能分诊", icon: "none" });
      return;
    }
    const target = pages[index];
    if (target && target.setData) target.setData({ activePanel: "triage" });
    wx.navigateBack({ delta: pages.length - index - 1 });
  }
}
}
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 44px);
  background: #ffffff;
}

.triage-banner {
  margin: 10px 12px 8px;
  padding: 13px 14px;
  border-radius: 9px;
  background: #e8f7f2;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.banner-left {
  display: flex;
  align-items: center;
}

.banner-icon {
  width: 22px;
  height: 22px;
  line-height: 22px;
  border-radius: 50%;
  text-align: center;
  font-size: 13px;
  color: #ffffff;
  background: #14b8a6;
  margin-right: 8px;
}

.banner-text {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.banner-link {
  font-size: 13px;
  color: #14b8a6;
}

.body {
  flex: 1;
  display: flex;
  overflow: hidden;
  border-top: 0.5px solid #eef2f6;
}

.side {
  width: 150px;
  height: 100%;
  background: #f5f6f8;
}

.side-item {
  display: flex;
  align-items: center;
  padding: 13px 10px 13px 12px;
  font-size: 13.5px;
  color: #475569;
  line-height: 1.35;
  border-left: 4px solid transparent;
}

.side-active {
  background: #ffffff;
  border-left-color: #0f9d8c;
  color: #0f172a;
  font-weight: 600;
}

.side-icon {
  width: 20px;
  height: 20px;
  line-height: 20px;
  border-radius: 50%;
  background: #fde9b8;
  color: #b45309;
  font-size: 11px;
  text-align: center;
  margin-right: 6px;
}

.side-text {
  flex: 1;
}

.side-pad {
  height: 30px;
}

.pane {
  flex: 1;
  height: 100%;
  padding: 0 22px 0 10px;
  box-sizing: border-box;
}

.pane-tip {
  padding: 40px 0;
  text-align: center;
  font-size: 13px;
  color: #94a3b8;
}

.pane-pad {
  height: 30px;
}

.doc-row {
  display: flex;
  align-items: flex-start;
  padding: 12px 4px;
  border-bottom: 0.5px solid #f1f5f9;
}

.doc-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  margin-right: 10px;
  flex-shrink: 0;
  background: #eef2f6;
}

.doc-avatar-ph {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  color: #64748b;
}

.doc-info {
  flex: 1;
  min-width: 0;
}

.doc-line {
  display: flex;
  align-items: baseline;
}

.doc-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
  margin-right: 7px;
}

.doc-title {
  font-size: 11.5px;
  color: #475569;
}

.doc-dept {
  display: block;
  font-size: 11.5px;
  color: #94a3b8;
  margin-top: 4px;
}

.doc-slot {
  display: inline-block;
  margin-top: 6px;
  padding: 1px 7px;
  border-radius: 4px;
  font-size: 11px;
  color: #0f9d8c;
  background: #e8f7f2;
}

.doc-slot-off {
  color: #94a3b8;
  background: #f1f5f9;
}

.dept-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 10px;
  margin: 10px 0 0;
  border-radius: 7px;
  background: #f8fafc;
}

.dept-card-main {
  display: flex;
  flex-direction: column;
}

.dept-card-name {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.dept-card-sub {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 4px;
}

.dept-card-arrow {
  font-size: 15px;
  color: #cbd5e1;
}

.alphabet {
  width: 18px;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-bottom: 10px;
  box-sizing: border-box;
}

.letter {
  font-size: 10.5px;
  color: #64748b;
  line-height: 1.55;
  padding: 0 2px;
}
</style>

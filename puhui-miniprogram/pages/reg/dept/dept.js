const BASE_URL = "http://192.168.5.3:8080";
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

Page({
  data: {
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
  },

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
});
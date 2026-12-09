<template>
  <div class="mp-root">
<div class="notice-page">
<div class="notice-scroll">
<div class="notice-body">
<div class="lead">请仔细阅读以下内容：</div>
<div class="notice-title">挂号须知</div>
<div class="para">一、危急重症患者请到急诊科就诊。</div>
<div class="para">二、门诊施行“全预约诊疗服务”模式，请提前预约挂号，预约相关规则如下：</div>
<div class="para indent">（一）门诊号源预约周期为7天，放号时间为：</div>
<div class="para indent">1.上午8:00开放第7天的号源。</div>
<div class="para indent">2.晚上20:00开放7天内的爽约号源。</div>
<div class="para indent">（二）退号须在就诊日期前一天的19:00前操作，<span class="em">请合理安排就诊，避免医疗资源浪费。</span></div>
<div class="para indent">（三）支付成功后无需取号，请持身份证或电子就诊卡二维码报到候诊。</div>
<div class="para indent">（四）7天内预约未支付操作限五次以内，超过五次系统将自动取消预约资格。</div>
<div class="para indent">（五）请严格按照所挂号源的就诊院区、就诊时段到相应的就诊区域报到，<span class="em">避免早到无效等候，迟到延迟看诊</span>，上午11:30前，下午号15:30前必须到达就诊区报到候诊。</div>
<div class="para indent">（六）心理咨询门诊请严格按照提示时段就诊，迟到将无法安排当日接诊。</div>
<div class="para">三、施行“实名制就诊”，挂号信息与患者身份信息不符合，或患者未到现场者，医生有权拒绝看诊。</div>
<div class="para">四、请客观真实配合流行病学调查，遵守“一室一患”等规定，保障就诊秩序、维护好就诊环境。</div>
<div class="para">五、当您因疾病治疗需要将麻醉药品、精神药品（麻精药品）带离医疗机构使用时，请您阅读并同意以下事项：</div>
<div class="para indent">（一）麻精药品仅限您本人治疗使用，不得套开。不得通过多科室重复就诊、多次挂号、冒用或借用他人身份信息、隐瞒用药史等方式开药。</div>
<div class="para indent">（二）麻精药品具有成瘾性风险，不得擅自调整用药剂量。如症状控制不佳或出现不适，请及时就医。</div>
<div class="para indent">（三）使用麻精药品需按医嘱定期复诊。请按时回院复诊评估；未按时复诊或经评估不宜继续使用的，医师将暂停或终止开具。</div>
<div class="para indent">（四）过期、未使用的麻精药品及其废贴、空安瓿应当交回。请交回药房窗口，不得自行丢弃、销毁或转交他人。</div>
<div class="para indent">（五）转售麻精药品涉嫌毒品犯罪，需承担严重法律后果。</div>
<div class="para indent">（六）未成年患者使用麻精药品，须由监护人知情同意。</div>
<div class="para">六、同一就诊人同一科室当日仅可预约一次，请勿重复挂号；如需变更，请先取消原预约再重新挂号。</div>
<div class="para">七、本须知最终解释权归本院门诊部所有，如有疑问请咨询门诊服务台。</div>
</div>
</div>
<div class="bottom-bar">
<div class="agree-row" @click="toggleAgree">
<div :class="`radio ${agreed ? 'checked' : ''}`">{{agreed ? '✓' : ''}}</div>
<span class="agree-text">已阅读并同意《预约挂号须知》</span>
</div>
<button :class="`confirm-btn ${canConfirm ? '' : 'disabled'}`" @click="confirm">确认</button>
</div>
</div>
  </div>
</template>

<script>
import { wx, BASE_URL, mpPageMixin } from '~/utils/mp.js'

export default {
  layout: 'mobile',
  inject: { mp: { default: null } },
  mixins: [mpPageMixin],
  data () {
    return {
    dept: "",
    patient: "",
    from: "",
    agreed: false,
    canConfirm: false
  
    }
  },

  methods: {
onLoad(options) {
    const dept = decodeURIComponent(options.dept || "");
    const patient = decodeURIComponent(options.patient || "") || wx.getStorageSync("med_patient") || "";
    const from = options.from || "";
    this.setData({ dept, patient, from });
  },

  toggleAgree() {
    const agreed = !this.data.agreed;
    this.setData({ agreed, canConfirm: agreed });
  },

  confirm() {
    if (!this.data.agreed) {
      wx.showToast({ title: "请先勾选已阅读并同意《预约挂号须知》", icon: "none" });
      return;
    }
    const user = wx.getStorageSync("med_user") || null;
    if (!user || !user.token) {
      wx.showModal({
        title: "请先登录",
        content: "预约挂号需要先完成实名登录，请返回首页登录后再继续。",
        showCancel: false,
        success: () => wx.navigateBack()
      });
      return;
    }
    const dept = this.data.dept ? `&dept=${encodeURIComponent(this.data.dept)}` : "";
    wx.redirectTo({
      url: `/pages/reg/choose/choose?patient=${encodeURIComponent(this.data.patient)}${dept}`
    });
  }
}
}

</script>

<style scoped>
.mp-root {
  background: #f4f7f9;
  height: 100%;
}

.notice-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 44px);
}

.notice-scroll {
  flex: 1;
  overflow: hidden;
}

.notice-body {
  padding: 14px 15px 20px;
  background: #fff;
  min-height: 100%;
}

.lead {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 8px;
}

.notice-title {
  font-size: 15px;
  font-weight: 700;
  color: #dc2626;
  text-align: center;
  margin: 3px 0 8px;
}

.para {
  font-size: 14px;
  color: #1f2937;
  line-height: 1.75;
  margin-bottom: 6px;
  word-break: break-all;
}

.para.indent {
  padding-left: 10px;
}

.em {
  color: #dc2626;
  font-weight: 700;
}

.bottom-bar {
  flex-shrink: 0;
  background: #fff;
  padding: 9px 15px calc(9px + env(safe-area-inset-bottom));
  border-top: 0.5px solid #e2e8f0;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.04);
}

.agree-row {
  display: flex;
  align-items: center;
  gap: 7px;
}

.radio {
  width: 19px;
  height: 19px;
  border: 1px solid #cbd5e1;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #fff;
  flex-shrink: 0;
  box-sizing: border-box;
}

.radio.checked {
  background: #0f766e;
  border-color: #0f766e;
}

.agree-text {
  font-size: 13px;
  color: #475569;
}

.confirm-btn {
  margin-top: 9px;
  width: 100%;
  height: 44px;
  line-height: 44px;
  border-radius: 22px;
  background: #0f766e;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  border: none;
}

.confirm-btn::after {
  border: none;
}

.confirm-btn.disabled {
  background: #bfe6e2;
  color: #f6fbfa;
}

.confirm-btn.disabled::after {
  border: none;
}
</style>

<template>
  <div class="hos-home">
    <div class="nav-sticky">
      <HospitalNav :hospital="hospital" :hoscode="hoscode" active="booking"/>
    </div>

    <div class="home-banner">
      <div class="home-banner-inner">
        <div class="home-banner-left">
          <img v-if="hospital.logoData" class="home-banner-logo"
               :src="'data:image/jpeg;base64,'+hospital.logoData" :alt="hospital.hosname">
          <div class="home-banner-text">
            <div class="home-banner-name">{{ hospital.hosname }}</div>
            <div class="home-banner-desc">
              <span v-if="hospital.param && hospital.param.hostypeString">{{ hospital.param.hostypeString }}</span>
              <span class="dot">|</span>
              <span>在线预约挂号</span>
              <span class="dot">|</span>
              <span>门诊排班查询</span>
            </div>
          </div>
        </div>
        <div class="home-banner-right">
          <div class="banner-action" @click="goSite">返回主站</div>
        </div>
      </div>
    </div>

    <div class="home-body">
      <div class="quick-entry">
        <div
          v-for="item in entries"
          :key="item.key"
          :class="['quick-entry-item', tab === item.key ? 'active' : '']"
          @click="switchTab(item.key)">
          <div class="quick-entry-icon"><i :class="item.icon"/></div>
          <div class="quick-entry-name">{{ item.name }}</div>
        </div>
      </div>

      <div v-show="tab === 'booking'" class="tab-panel">
        <div class="booking-card">
          <div class="card-title"><span class="bar"/>挂号规则</div>
          <div class="booking-row">
            <div class="booking-item">
              <div class="booking-label">预约周期</div>
              <div class="booking-value">{{ bookingRule.cycle }} 天</div>
            </div>
            <div class="booking-item">
              <div class="booking-label">放号时间</div>
              <div class="booking-value">{{ bookingRule.releaseTime === '00:00' ? '24小时' : (bookingRule.releaseTime || '以医院公告为准') }}</div>
            </div>
            <div class="booking-item">
              <div class="booking-label">停挂时间</div>
              <div class="booking-value">{{ bookingRule.stopTime || '以医院公告为准' }}</div>
            </div>
            <div class="booking-item">
              <div class="booking-label">退号时间</div>
              <div class="booking-value">
                <span v-if="bookingRule.quitDay == -1">就诊前一天 {{ bookingRule.quitTime }} 前取消</span>
                <span v-else-if="bookingRule.quitDay == 0">就诊当天 {{ bookingRule.quitTime }} 前取消</span>
                <span v-else>以医院公告为准</span>
              </div>
            </div>
          </div>
          <ol class="booking-rule-list" v-if="bookingRule.rule && bookingRule.rule.length > 0">
            <li v-for="(item, index) in bookingRule.rule" :key="index">{{ item }}</li>
          </ol>
        </div>

        <div class="way-card">
          <div class="card-title"><span class="bar"/>预约挂号方式</div>
          <div class="way-list">
            <div class="way-item way-web">
              <div class="way-head">
                <span class="way-index">方式一</span>
                <span class="way-name">网站挂号</span>
              </div>
              <div class="way-icon"><i class="el-icon-monitor"/></div>
              <div class="way-desc">在本平台直接选择科室、医生与就诊时段，在线完成预约挂号</div>
              <ul class="way-points">
                <li>按科室、医生、日期筛选号源</li>
                <li>在线支付挂号费，订单实时可查</li>
                <li>支持绑定就诊人，为家人代挂号</li>
              </ul>
              <div class="way-btn" @click="goDeptSection">立即挂号 <i class="el-icon-arrow-right"/></div>
            </div>

            <div class="way-item way-wechat">
              <div class="way-head">
                <span class="way-index">方式二</span>
                <span class="way-name">公众号预约</span>
              </div>
              <div class="way-wechat-body">
                <div class="way-wechat-info">
                  <div class="way-desc light">关注医院微信公众号，随时随地完成预约挂号、门诊缴费、报告查询等就医服务</div>
                  <div class="way-steps">
                    <div class="way-step" v-for="(step, index) in wxSteps" :key="index">
                      <span class="way-step-no">{{ index + 1 }}</span>
                      <span class="way-step-text">{{ step }}</span>
                    </div>
                  </div>
                  <div class="way-tip"><i class="el-icon-info"/>公众号内可绑定就诊人，支持为家人代挂号</div>
                </div>
                <div class="way-qr">
                  <div class="way-qr-box">
                    <img :src="qrImg" class="way-qr-img" alt="公众号二维码">
                  </div>
                  <div class="way-qr-caption">微信扫一扫 · 关注公众号预约</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="dept-section">
          <div class="section-head">
            <div class="section-title">科室设置</div>
            <div class="section-search">
              <el-input
                v-model="keyword"
                placeholder="输入科室名称快速查找"
                prefix-icon="el-icon-search"
                size="small"
                clearable/>
            </div>
          </div>

          <div class="dept-tabs">
            <div
              v-for="(group, index) in departmentVoList"
              :key="group.depcode || group.id || index"
              :class="['dept-tab', activeIndex === index ? 'active' : '']"
              @click="selectGroup(index)">{{ group.depname }}</div>
          </div>

          <div class="dept-cards">
            <div
              v-for="dep in currentDeps"
              :key="dep.depcode"
              class="dept-card"
              @click="schedule(dep.depcode)">
              <span class="dept-card-name">{{ dep.depname }}</span>
              <span class="dept-card-arrow">挂号 &gt;</span>
            </div>
          </div>
          <div v-if="currentDeps.length === 0" class="empty">暂无可预约科室</div>
        </div>

        <div class="promo-row">
          <div class="promo-card promo-blue" @click="goDepartment">
            <div class="promo-title">重点学（专）科</div>
            <div class="promo-desc">查看医院重点学科与特色专科设置</div>
            <div class="promo-more">查看详情 &gt;</div>
          </div>
          <div class="promo-card promo-orange" @click="switchTab('navigation')">
            <div class="promo-title">院区导航服务</div>
            <div class="promo-desc">楼栋布局、科室定位与院内路线指引</div>
            <div class="promo-more">查看详情 &gt;</div>
          </div>
        </div>
      </div>

      <div v-show="tab === 'time'" class="tab-panel">
        <div class="time-section">
          <div class="time-title">医院门诊分布及开放时间</div>
          <div class="time-table">
            <div class="time-row time-head">
              <div class="time-cell">院区</div>
              <div class="time-cell">地址</div>
              <div class="time-cell">开放时间</div>
            </div>
            <div class="time-row" v-for="(row, index) in clinicRows" :key="index">
              <div class="time-cell campus">{{ row.campus }}</div>
              <div class="time-cell">
                <div>{{ row.address }}</div>
                <div class="time-phone" v-if="row.phone">咨询电话 {{ row.phone }}</div>
              </div>
              <div class="time-cell">{{ row.time }}</div>
            </div>
          </div>
        </div>
      </div>

      <div v-show="tab === 'notice'" class="tab-panel">
        <div class="guide-card">
          <div v-if="!guideKey">
            <div class="card-title"><span class="bar"/>就诊指南</div>
            <ul class="guide-article-list">
              <li v-for="item in guideArticles" :key="item.key" @click="openGuide(item.key)">
                <span class="guide-article-title">{{ item.title }}</span>
                <span class="guide-article-time">{{ item.date }}</span>
              </li>
            </ul>
          </div>

          <div v-else class="guide-detail">
            <div class="guide-detail-head">
              <div class="guide-detail-title">{{ currentGuide.title }}</div>
              <div class="guide-detail-meta">发布时间：{{ currentGuide.date }}</div>
            </div>

            <div v-if="guideKey === 'inspect'">
              <p class="guide-p">门诊患者持医生开具的检验、检查申请单，可选择以下任一方式预约：</p>
              <ul class="guide-list">
                <li>自助机预约：持身份证或社保卡到各楼层自助机，选择检查项目并缴费，按提示到相应科室报到；</li>
                <li>窗口预约：到门诊一楼、三楼挂号收费窗口或检验科、放射科登记窗口预约检查时间；</li>
                <li>微信预约：关注医院微信公众号，进入「检查预约」按提示选择项目与时段；</li>
                <li>电话预约：拨打预约电话（{{ hospital.phone || '028-82717005' }}）预约 CT、MRI、内镜等项目。</li>
              </ul>
              <div class="guide-h4">温馨提示</div>
              <ul class="guide-list">
                <li>部分检查（如腹部彩超、胃肠镜、血糖等）需空腹 8 小时以上，请提前咨询检查科室；</li>
                <li>增强 CT、MRI 等检查需提前告知过敏史，孕妇及备孕人群请提前向医生说明；</li>
                <li>请按预约时段提前 15 分钟到达检查科室报到，逾期号源作废需重新预约；</li>
                <li>检查报告可在自助报告机打印，也可通过医院微信公众号查询电子报告。</li>
              </ul>
            </div>

            <div v-else-if="guideKey === 'clinic'">
              <p class="guide-p">为保障就诊秩序与就医安全，请您遵守以下门诊就诊要求：</p>
              <ul class="guide-list">
                <li>门诊实行实名制就诊，请携带身份证、社保卡等有效证件，人证不符医生有权拒绝看诊；</li>
                <li>请按挂号时段提前 15 分钟到院，在自助机或分诊台报到后按挂号顺序排队候诊；</li>
                <li>就诊时请如实告知病史、过敏史及用药情况，配合医生完成问诊与体格检查；</li>
                <li>需空腹检查的患者请勿进食，抽血、腹部彩超等项目建议上午就诊；</li>
                <li>候诊期间请保持安静，勿大声喧哗，照顾好随行的儿童与老人；</li>
                <li>门诊病历与检查报告请妥善保存，复诊时请一并携带；</li>
                <li>如需退号退费，请在就诊当日 16:20 前到门诊挂号收费窗口办理。</li>
              </ul>
              <div class="guide-h4">门诊时间</div>
              <p class="guide-p">08:00-12:00、13:00-16:30，省医院专家门诊时间：08:30-12:00、14:00-16:30。</p>
            </div>

            <div v-else-if="guideKey === 'way'">
              <div class="guide-table">
                <div class="guide-table-row head">
                  <div class="guide-table-cell channel">预约渠道</div>
                  <div class="guide-table-cell wide">挂号方式</div>
                  <div class="guide-table-cell cycle">预约周期</div>
                  <div class="guide-table-cell wide">取号时间 / 地点</div>
                </div>
                <div class="guide-table-row" v-for="(row, index) in bookingWayRows" :key="index">
                  <div class="guide-table-cell channel">{{ row.channel }}</div>
                  <div class="guide-table-cell wide">{{ row.way }}</div>
                  <div class="guide-table-cell cycle">{{ row.cycle }}</div>
                  <div class="guide-table-cell wide">{{ row.pickup }}</div>
                </div>
              </div>

              <p class="guide-p">自助预约：持身份证或社保卡到各楼层自助挂号机预约及挂号。</p>
              <p class="guide-p">电话预约：拨打门诊预约电话（{{ hospital.phone || '028-82717005' }}），预约后可通过自助机（支持社保卡）、窗口缴费取号。</p>
              <p class="guide-p">诊间预约：当次就诊结束后医生诊间预约下次就诊，预约后可通过自助机（支持社保卡）或窗口缴费取号。</p>
              <p class="guide-p">微信预约：扫描下方二维码，关注医院微信公众号即可预约挂号，微信挂号成功后无需取号，根据预约时段至少提前 15 分钟到院签到，按挂号顺序排队候诊。</p>
              <div class="guide-qr">
                <img :src="qrImg" class="guide-qr-img" alt="公众号二维码">
                <div class="guide-qr-caption">微信扫一扫 · 关注公众号预约</div>
              </div>
              <p class="guide-p">现场预约：持身份证或社保卡到门诊大厅挂号收费窗口，到挂号/收费窗口预约。</p>

              <div class="guide-h4">温馨提示</div>
              <ul class="guide-list">
                <li>实名制就医，挂号信息与患者身份信息不符合，医生有权拒绝看诊。</li>
                <li>因疫情原因，诊疗时需摘除口罩的门诊患者，如进行口腔诊疗、鼻咽等诊疗，消化道内镜、支气管镜等检查须持有 48 小时内核酸阴性报告，请务必在当天就诊前完成该项检查并取得报告；行程码带 * 的人员来院，请提前准备好 48 小时内核酸阴性报告。</li>
                <li>预约成功的患者，请按挂号时段提前来院至自助机或分诊台报到候诊，按挂号顺序排队候诊。如需取消预约，请提前一天通过挂号途径申请退费，退号当日请在就诊当日 16:20 前到门诊挂号收费窗口现场退号退费，逾期不再办理。</li>
                <li>挂号当日有效，次日就诊及看报告需重新挂号；如无号源时请与门诊诊区护士或专科医生联系。</li>
                <li>3 日内有发热的成人/儿童患者（≥37.3℃），不能预约挂号，请到医院 1 号门预检分诊并至发热门诊就诊。</li>
                <li>预约及挂号前请详细了解医生专业，14 岁及以下病人请选择<span class="guide-em">儿科</span>就诊，部分疾病请到相关专业就诊，如<span class="guide-em">口腔科</span>、<span class="guide-em">眼科</span>、<span class="guide-em">耳鼻咽喉科</span>、<span class="guide-em">皮肤科</span>、<span class="guide-em">外科</span>等。</li>
                <li>门诊时间 08:00-12:00、13:00-16:30，省医院专家门诊时间：08:30-12:00、14:00-16:30。</li>
              </ul>
            </div>

            <div v-else-if="guideKey === 'refund'">
              <div class="flow">
                <div class="flow-step">患者因故不能按时就诊，需办理退号</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">就诊当日 16:20 前到门诊挂号收费窗口提出退号申请，线上预约可通过原预约途径申请退费</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">工作人员核对挂号信息、就诊人身份及缴费凭证</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">符合退号规则的办理退费，费用原路退回支付账户；逾期或已就诊的号源不予退号</div>
              </div>
              <div class="flow-meta">
                <p>办理地点：门诊一楼、三楼挂号收费窗口</p>
                <p>咨询电话（工作时间）：{{ hospital.phone || '028-82717005' }}</p>
              </div>
            </div>

            <div v-else-if="guideKey === 'complaint'">
              <div class="flow">
                <div class="flow-step">患者对门诊服务有意见，可通过现场、电话或意见箱提出投诉</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">患者服务中心（投诉接待处）受理并登记投诉内容与联系方式</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">相关科室负责人核实情况，5 个工作日内提出处理意见</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">向投诉人反馈处理结果，投诉人确认签字，投诉资料归档备案</div>
              </div>
              <div class="flow-meta">
                <p>接待地点：门诊一楼患者服务中心</p>
                <p>投诉电话（工作时间）：{{ hospital.phone || '028-82717005' }}</p>
              </div>
            </div>

            <div v-else-if="guideKey === 'cert'">
              <div class="flow">
                <div class="flow-step">门诊患者需开具病情诊断证明</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">接诊医生根据《门诊病情诊断证明书管理制度》通过电子病历系统填写门诊病情诊断证明书</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">患者持规范病情诊断证明（一式两份）到患者服务中心</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">患者服务中心服务人员审核病情诊断证明、登记患者信息后盖章，盖鲜章一联交患者，第二联留档备案</div>
              </div>
              <div class="flow-meta">
                <p>患者服务中心工作时间：上午 08:00-12:00；下午 13:00-17:00</p>
                <p>咨询电话（工作时间）：{{ hospital.phone || '028-82717005' }}</p>
              </div>
            </div>

            <div v-else-if="guideKey === 'mdt'">
              <div class="flow">
                <div class="flow-step">患者病情涉及多个学科，经首诊医生评估后提出 MDT 会诊申请</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">门诊服务中心登记申请，并收集病历、影像、检验等诊疗资料</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">MDT 协调员联系相关学科专家，约定会诊时间并通知患者</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">患者按约定时间到 MDT 诊区，多学科专家共同讨论并制定诊疗方案</div>
                <div class="flow-arrow"><i class="el-icon-bottom"/></div>
                <div class="flow-step">出具 MDT 会诊意见，交患者与首诊医生，按方案继续治疗或随访</div>
              </div>
              <div class="flow-meta">
                <p>会诊地点：门诊三楼 MDT 会诊中心</p>
                <p>预约电话（工作时间）：{{ hospital.phone || '028-82717005' }}</p>
              </div>
            </div>

            <div v-else>
              <p class="guide-lead">为方便您早日就医康复，请您认真阅读预约挂号须知：</p>
              <div class="guide-h4">一、预约实名制</div>
              <p class="guide-p">统一平台电话预约和网上预约挂号均采取实名制注册预约，请您如实提供就诊人员的真实姓名、有效证件号（身份证、护照）、性别、手机号码、社保卡号等基本信息。</p>
              <div class="guide-h4">二、预约挂号</div>
              <p class="guide-p">按照统一平台要求，预约挂号规则如下：</p>
              <ul class="guide-list">
                <li>在同一自然日，同一医院，同一科室，同一就诊单元，同一就诊人，可以预约最多 1 个号源；</li>
                <li>在同一自然周，同一就诊人，可以预约最多 8 个号源；</li>
                <li>在同一自然月，同一就诊人，可以预约最多 12 个号源；</li>
                <li>在同一自然季度，同一就诊人，可以预约最多 24 个号源。</li>
              </ul>
              <div class="guide-h4">三、取消预约</div>
              <p class="guide-p">已完成预约的号源，如需办理退号，请至少在就诊前一天 {{ quitTime }} 前通过网站、微信公众号等预约渠道进行取消预约。</p>
              <div class="guide-h4">四、爽约处理</div>
              <p class="guide-p">如预约成功后患者未能按时就诊且不办理取消预约号视为爽约，同一患者在自然年内爽约规则如下：</p>
              <ul class="guide-list">
                <li>累计爽约 3 次，自 3 次爽约日起，90 天内不允许通过平台进行预约挂号；</li>
                <li>累计爽约 6 次，自 6 次爽约日起，180 天内不允许通过平台进行预约挂号。</li>
              </ul>
            </div>

            <div class="guide-detail-back">
              <el-button size="small" icon="el-icon-arrow-left" @click="openGuide('')">返回列表</el-button>
            </div>
          </div>
        </div>
      </div>

      <div v-show="tab === 'publicNotice'" class="tab-panel">
        <div class="notice-card">
          <div v-if="!noticeDetailVisible">
            <div class="section-head">
              <div class="section-title">公示公告</div>
              <div class="notice-type-switch">
                <span :class="['type-btn', noticeType === 1 ? 'active' : '']" @click="loadNotice(1)">平台公告</span>
                <span :class="['type-btn', noticeType === 2 ? 'active' : '']" @click="loadNotice(2)">停诊公告</span>
              </div>
            </div>
            <ul class="notice-list">
              <li v-for="item in noticeList" :key="item.id">
                <span class="notice-item-title" @click="openNoticeDetail(item.id)">{{ item.title }}</span>
                <span class="notice-item-time">{{ item.createTime }}</span>
              </li>
              <li v-if="noticeList.length === 0" class="empty">暂无公告</li>
            </ul>
          </div>

          <div v-else class="guide-detail">
            <div class="guide-detail-head">
              <div class="guide-detail-title">{{ noticeDetail.title || '公告详情' }}</div>
              <div class="guide-detail-meta">
                <span>{{ noticeDetail.type == 2 ? '停诊公告' : '平台公告' }}</span>
                <span v-if="noticeDetail.createTime">发布时间：{{ noticeDetail.createTime }}</span>
              </div>
            </div>
            <div class="notice-detail-content">
              <p v-for="(line, index) in noticeContentLines" :key="index">{{ line }}</p>
              <p v-if="noticeContentLines.length === 0" class="empty">暂无公告内容</p>
            </div>
            <div class="guide-detail-back">
              <el-button size="small" icon="el-icon-arrow-left" @click="closeNoticeDetail">返回列表</el-button>
            </div>
          </div>
        </div>
      </div>

      <div v-show="tab === 'navigation'" class="tab-panel">
        <div class="loc-card">
          <div class="card-title"><span class="bar"/>医院位置</div>
          <div class="loc-row">
            <div class="loc-label">医院地址</div>
            <div class="loc-value">{{ hospital.address || '暂未维护' }}</div>
          </div>
          <div class="loc-row" v-if="hospital.phone">
            <div class="loc-label">医院总机</div>
            <div class="loc-value">{{ hospital.phone }}</div>
          </div>
          <div class="loc-row" v-if="hospital.emergencyPhone">
            <div class="loc-label">急救中心</div>
            <div class="loc-value">{{ hospital.emergencyPhone }}（24 小时）</div>
          </div>
          <div class="loc-row">
            <div class="loc-label">院内分布</div>
            <div class="loc-value">共 {{ navDepartments.length }} 个科室分布在 {{ buildingList.length }} 个楼栋</div>
          </div>
          <div class="loc-actions">
            <el-button type="primary" size="small" icon="el-icon-location-outline" @click="openMap">打开地图导航</el-button>
          </div>
        </div>

        <div class="layout-card">
          <div class="card-title"><span class="bar"/>院区楼栋布局</div>
          <div class="layout-main">
            <div class="layout-map">
              <CampusMap :buildings="buildingList" :selected="activeBuilding" @select="selectBuilding"/>
            </div>
            <div class="layout-side">
              <div class="layout-side-title">楼栋列表</div>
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

          <div class="layout-floors">
            <div class="layout-floors-title">{{ activeBuilding || '楼栋' }} · 楼层科室分布</div>
            <div v-if="currentFloors.length > 0">
              <div class="floor-block" v-for="floor in currentFloors" :key="floor.name">
                <div class="floor-name">{{ floor.name }}</div>
                <div class="floor-dept-list">
                  <div
                    class="floor-dept"
                    v-for="dep in floor.depList"
                    :key="dep.depcode"
                    @click="schedule(dep.depcode)">
                    <span class="floor-dep-name">{{ dep.depname }}</span>
                    <span class="floor-dep-addr">{{ dep.address }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-else class="empty">该楼栋暂无科室分布信息</div>
          </div>
        </div>
      </div>

      <div v-show="tab === 'route'" class="tab-panel">
        <div class="route-card">
          <div class="card-title"><span class="bar"/>交通路线</div>
          <div class="route-list" v-if="routeList.length > 0">
            <div class="route-item" v-for="(item, index) in routeList" :key="index">
              <div class="route-type">{{ item.type }}</div>
              <div class="route-text">{{ item.text }}</div>
            </div>
          </div>
          <div class="route-list" v-else>
            <div class="route-item">
              <div class="route-type">公交</div>
              <div class="route-text">可乘坐市内公交至「{{ hospital.hosname || '医院' }}」站点下车，步行即可到达院区</div>
            </div>
            <div class="route-item">
              <div class="route-type">地铁</div>
              <div class="route-text">可乘坐地铁至医院附近站点，出站后步行前往院区</div>
            </div>
            <div class="route-item">
              <div class="route-type">自驾</div>
              <div class="route-text">导航搜索「{{ hospital.address || hospital.hosname || '医院' }}」，院内设有停车场</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showBackTop" class="back-top-btn" @click="backTop">
      <i class="el-icon-caret-top"/>
      <span>顶部</span>
    </div>

    <HospitalQuickNav :hoscode="hoscode" active="booking"/>
  </div>
</template>

<script>
  import cookie from 'js-cookie'
  import userInfoApi from '@/api/userInfo'
  import hospitalApi from '@/api/hosp'
  import departmentApi from '@/api/department'
  import noticeApi from '@/api/notice'
  import CampusMap from '@/components/CampusMap'

  export default {
    components: {CampusMap},

    data() {
      return {
        hoscode: null,
        tab: 'booking',
        activeIndex: 0,
        keyword: '',
        showBackTop: false,
        hospital: {
          param: {}
        },
        bookingRule: {},
        departmentVoList: [],
        navGroups: [],
        activeBuilding: '',
        noticeType: 1,
        noticeList: [],
        noticeDetailVisible: false,
        noticeDetail: {},
        guideKey: '',
        guideArticles: [
          {key: 'inspect', title: '检验、检查预约流程', date: '2022.05.13'},
          {key: 'clinic', title: '门诊就诊须知', date: '2022.05.13'},
          {key: 'way', title: '门诊预约挂号途径', date: '2022.05.13'},
          {key: 'refund', title: '门诊患者退号流程', date: '2022.05.13'},
          {key: 'complaint', title: '门诊投诉接待处理流程', date: '2022.05.13'},
          {key: 'cert', title: '门诊患者开具门诊病情诊断证明流程', date: '2022.05.13'},
          {key: 'mdt', title: '多学科联合诊疗门诊（MDT clinic）就医流程', date: '2022.05.13'},
          {key: 'notice', title: '预约挂号须知', date: '2022.05.13'}
        ],
        qrImg: '/qrcode.png',
        wxSteps: [
          '微信扫描二维码，关注医院公众号',
          '菜单进入「预约挂号」并绑定就诊人',
          '选择科室与时段，在线支付完成预约'
        ],
        entries: [
          {key: 'booking', name: '预约挂号', icon: 'el-icon-date'},
          {key: 'time', name: '门诊时间', icon: 'el-icon-time'},
          {key: 'notice', name: '就诊指南', icon: 'el-icon-document'},
          {key: 'publicNotice', name: '公示公告', icon: 'el-icon-bell'},
          {key: 'navigation', name: '院区导航', icon: 'el-icon-location-outline'},
          {key: 'route', name: '交通路线', icon: 'el-icon-truck'}
        ]
      }
    },

    computed: {
      currentDeps() {
        const keyword = (this.keyword || '').trim()
        if (keyword) {
          const all = []
          this.departmentVoList.forEach(group => {
            (group.children || []).forEach(dep => {
              if (dep.depname.indexOf(keyword) !== -1) {
                all.push(dep)
              }
            })
          })
          return all
        }
        const current = this.departmentVoList[this.activeIndex]
        return current ? (current.children || []) : []
      },

      clinicRows() {
        const address = this.hospital.address || '以医院现场公示为准'
        const phone = this.hospital.phone || ''
        return [
          {
            campus: '院本部（门诊楼）',
            address: address,
            phone: phone,
            time: '08:00-12:00，13:30-17:00'
          },
          {
            campus: '东院区门诊',
            address: address,
            phone: phone,
            time: '08:00-11:30，13:00-16:30（周六下午、周日下午休息）'
          }
        ]
      },

      quitTime() {
        return this.bookingRule.quitTime || '14:00'
      },

      bookingWayRows() {
        const hosname = this.hospital.hosname || '医院'
        const phone = this.hospital.phone || '028-82717005'
        const longCycle = '普通预约 2 周，出院复诊及慢性病中长期预约 2 个月'
        return [
          {
            channel: '微信预约',
            way: '微信扫码或搜索「' + hosname + '」并关注：1、申请或授权绑定电子健康卡；2、按提示进行挂号',
            cycle: '2 周',
            pickup: '无需取号'
          },
          {
            channel: '自助机预约',
            way: '门诊一、二、三楼自助机',
            cycle: '2 周',
            pickup: '无需取号，支持医保卡'
          },
          {
            channel: '诊间预约',
            way: '医生当次诊疗完成后，可直接为患者预约下次就诊时间',
            cycle: longCycle,
            pickup: '可通过诊间扫码支付、自助机及窗口缴费取号'
          },
          {
            channel: '窗口预约',
            way: '门诊一楼、三楼挂号收费窗口预约',
            cycle: longCycle,
            pickup: '现场现金、医保卡、微信、支付宝等支付'
          },
          {
            channel: '电话预约',
            way: '拨打门诊预约电话（' + phone + '）',
            cycle: longCycle,
            pickup: '可通过自助机、现场窗口取号'
          },
          {
            channel: '住院科室预约',
            way: '各住院病区护士站为出院复诊、慢性病患者提供中长期预约',
            cycle: longCycle,
            pickup: '可通过诊间扫码支付、自助机及窗口缴费取号'
          }
        ]
      },

      navDepartments() {
        const list = []
        this.navGroups.forEach(group => {
          (group.depList || []).forEach(dep => {
            list.push(dep)
          })
        })
        return list
      },

      buildingList() {
        const buildingMap = {}
        this.navDepartments.forEach(dep => {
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
        this.navDepartments.forEach(dep => {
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
            }
            return {type: type, text: item}
          })
      },

      noticeContentLines() {
        if (!this.noticeDetail.content) {
          return []
        }
        return this.noticeDetail.content.split('\n')
      },

      currentGuide() {
        const current = this.guideArticles.find(item => item.key === this.guideKey)
        return current || {}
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

    created() {
      this.hoscode = this.$route.params.hoscode
      const queryTab = this.$route.query.tab
      if (queryTab && this.entries.some(item => item.key === queryTab)) {
        this.tab = queryTab
      }
      this.init()
    },

    mounted() {
      const wrap = document.querySelector('.el-scrollbar__wrap')
      this.scrollTarget = wrap || window
      this.scrollTarget.addEventListener('scroll', this.handleScroll)
    },

    beforeDestroy() {
      if (this.scrollTarget) {
        this.scrollTarget.removeEventListener('scroll', this.handleScroll)
      }
    },

    methods: {
      init() {
        hospitalApi.show(this.hoscode).then(response => {
          this.hospital = response.data.hospital || {}
          this.bookingRule = response.data.bookingRule || {}
        })

        hospitalApi.findDepartment(this.hoscode).then(response => {
          this.departmentVoList = response.data || []
        })

        departmentApi.getNav(this.hoscode).then(response => {
          this.navGroups = response.data || []
        }).catch(() => {
          this.navGroups = []
        })

        this.loadNotice(1)
      },

      switchTab(key) {
        this.tab = key
        if (key !== 'notice') {
          this.guideKey = ''
        }
        if (key !== 'publicNotice') {
          this.noticeDetailVisible = false
        }
        this.$nextTick(() => {
          const entry = document.querySelector('.quick-entry')
          const nav = document.querySelector('.nav-sticky')
          if (!entry) {
            return
          }
          const target = this.scrollTarget
          const navHeight = nav ? nav.offsetHeight : 0
          const baseTop = target && target !== window ? target.getBoundingClientRect().top : 0
          const offset = entry.getBoundingClientRect().top - baseTop - navHeight
          if (offset > 0) {
            if (target && target !== window) {
              target.scrollTop += offset
            } else {
              window.scrollBy(0, offset)
            }
          }
        })
      },

      openGuide(key) {
        this.guideKey = key
        const target = this.scrollTarget
        if (target && target !== window) {
          target.scrollTop = 0
        }
        window.scrollTo(0, 0)
      },

      loadNotice(type) {
        this.noticeType = type
        this.noticeDetailVisible = false
        this.noticeDetail = {}
        noticeApi.findByType(type).then(response => {
          this.noticeList = response.data || []
        }).catch(() => {
          this.noticeList = []
        })
      },

      openNoticeDetail(id) {
        noticeApi.get(id).then(response => {
          this.noticeDetail = response.data || {}
          this.noticeDetailVisible = true
          const target = this.scrollTarget
          if (target && target !== window) {
            target.scrollTop = 0
          }
          window.scrollTo(0, 0)
        }).catch(() => {
          this.noticeDetail = {}
        })
      },

      closeNoticeDetail() {
        this.noticeDetailVisible = false
        this.noticeDetail = {}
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
      },

      selectGroup(index) {
        this.activeIndex = index
        this.keyword = ''
      },

      handleScroll() {
        const target = this.scrollTarget
        const top = target && target !== window ? target.scrollTop : (window.pageYOffset || 0)
        this.showBackTop = top > 300
      },

      backTop() {
        const wrap = document.querySelector('.el-scrollbar__wrap')
        if (wrap) {
          wrap.scrollTop = 0
        }
        window.scrollTo({top: 0, behavior: 'smooth'})
      },

      goSite() {
        window.location.href = '/portal'
      },

      goDepartment() {
        window.location.href = '/department/' + this.hoscode
      },

      goDeptSection() {
        const el = document.querySelector('.dept-section')
        if (el) {
          el.scrollIntoView({behavior: 'smooth'})
        }
      },

      goNavigation() {
        this.switchTab('navigation')
      },

      schedule(depcode) {
        const token = cookie.get('token')
        if (!token) {
          loginEvent.$emit('loginDialogEvent')
          return
        }

        userInfoApi.getUserInfo().then(response => {
          const authStatus = response.data.authStatus
          if (!authStatus || authStatus != 2) {
            window.location.href = '/user'
            return
          }
          window.location.href = '/hospital/schedule?hoscode=' + this.hoscode + '&depcode=' + depcode
        })
      }
    }
  }
</script>

<style scoped>
  .hos-home {
    background: #f4f7f6;
    padding-bottom: 50px;
  }

  .home-banner {
    background: linear-gradient(120deg, #0a6f66 0%, #12988a 60%, #0d7f74 100%);
    color: #fff;
  }

  .home-banner-inner {
    width: 1200px;
    margin: 0 auto;
    height: 250px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .home-banner-left {
    display: flex;
    align-items: center;
  }

  .home-banner-logo {
    width: 92px;
    height: 92px;
    border-radius: 50%;
    object-fit: cover;
    background: #fff;
    border: 3px solid rgba(255, 255, 255, .8);
  }

  .home-banner-text {
    padding-left: 26px;
  }

  .home-banner-name {
    font-size: 36px;
    font-weight: bold;
    letter-spacing: 4px;
  }

  .home-banner-desc {
    margin-top: 14px;
    font-size: 14px;
    opacity: .85;
  }

  .home-banner-desc .dot {
    margin: 0 10px;
    opacity: .5;
  }

  .home-banner-right {
    display: flex;
  }

  .banner-action {
    height: 40px;
    line-height: 40px;
    padding: 0 26px;
    font-size: 15px;
    border: 1px solid rgba(255, 255, 255, .55);
    border-radius: 2px;
    cursor: pointer;
    margin-left: 14px;
    transition: all .2s;
  }

  .banner-action:hover {
    background: rgba(255, 255, 255, .16);
  }

  .banner-action.primary {
    background: #fff;
    color: #0a6f66;
    border-color: #fff;
    font-weight: bold;
  }

  .home-body {
    width: 1200px;
    margin: 0 auto;
  }

  .quick-entry {
    display: flex;
    background: #fff;
    margin-top: -46px;
    position: sticky;
    top: 87px;
    z-index: 1050;
    box-shadow: 0 8px 24px rgba(11, 74, 68, .12);
    padding: 18px 0;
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
    width: 46px;
    height: 46px;
    line-height: 46px;
    margin: 0 auto;
    border-radius: 50%;
    background: #eef8f6;
    color: #0f8b7f;
    font-size: 20px;
    transition: all .2s;
  }

  .quick-entry-item:hover .quick-entry-icon {
    background: #0f8b7f;
    color: #fff;
  }

  .quick-entry-name {
    margin-top: 8px;
    font-size: 14px;
    color: #33413f;
  }

  .quick-entry-item:hover .quick-entry-name {
    color: #0f8b7f;
  }

  .quick-entry-item.active .quick-entry-icon {
    background: #0f8b7f;
    color: #fff;
  }

  .quick-entry-item.active .quick-entry-name {
    color: #0f8b7f;
    font-weight: bold;
  }

  .quick-entry-item.active::after {
    content: '';
    display: block;
    width: 28px;
    height: 3px;
    margin: 8px auto 0;
    background: #0f8b7f;
  }

  .tab-panel {
    padding-top: 4px;
  }

  .nav-sticky {
    position: sticky;
    top: 0;
    z-index: 1100;
  }

  .guide-card {
    background: #fff;
    margin-top: 20px;
    padding: 26px 34px 30px;
  }

  .guide-lead {
    margin: 18px 0 6px;
    font-size: 14px;
    color: #52605e;
  }

  .guide-h4 {
    margin-top: 22px;
    font-size: 15px;
    font-weight: bold;
    color: #1c2b2a;
    letter-spacing: 1px;
  }

  .guide-p {
    margin-top: 8px;
    font-size: 14px;
    line-height: 28px;
    color: #4c5b59;
  }

  .guide-list {
    margin: 8px 0 0;
    padding-left: 20px;
    font-size: 14px;
    line-height: 28px;
    color: #4c5b59;
  }

  .guide-em {
    color: #0f8b7f;
  }

  .guide-table {
    margin-top: 18px;
    border: 1px solid #e6eeed;
    border-bottom: none;
  }

  .guide-table-row {
    display: flex;
  }

  .guide-table-row.head {
    background: #f4f9f8;
  }

  .guide-table-cell {
    flex: 1;
    min-width: 0;
    padding: 12px 14px;
    font-size: 14px;
    line-height: 22px;
    color: #4c5b59;
    border-right: 1px solid #e6eeed;
    border-bottom: 1px solid #e6eeed;
    display: flex;
    align-items: center;
  }

  .guide-table-cell:last-child {
    border-right: none;
  }

  .guide-table-cell.channel {
    flex: 0 0 120px;
    justify-content: center;
    color: #1c2b2a;
  }

  .guide-table-cell.cycle {
    flex: 0 0 150px;
    color: #1c2b2a;
  }

  .guide-table-cell.wide {
    flex: 2;
  }

  .guide-table-row.head .guide-table-cell {
    font-weight: bold;
    color: #1c2b2a;
    justify-content: center;
  }

  .guide-qr {
    display: flex;
    align-items: center;
    margin: 10px 0 6px;
    padding-left: 10px;
  }

  .guide-qr-img {
    width: 120px;
    height: 120px;
    object-fit: contain;
    border: 1px solid #e6eeed;
    background: #fff;
  }

  .guide-qr-caption {
    margin-left: 16px;
    font-size: 13px;
    color: #6d8580;
  }

  .flow {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-top: 24px;
  }

  .flow-step {
    width: 640px;
    padding: 14px 22px;
    text-align: center;
    font-size: 14px;
    line-height: 24px;
    color: #33413f;
    border: 1px solid #cfd9d6;
    background: #fff;
  }

  .flow-arrow {
    height: 34px;
    line-height: 34px;
    color: #9aaba8;
    font-size: 18px;
  }

  .flow-meta {
    margin-top: 26px;
    font-size: 14px;
    line-height: 30px;
    color: #4c5b59;
  }

  .flow-meta p {
    margin: 0;
  }

  .guide-article-list {
    margin: 20px 0 0;
    padding: 0;
    list-style: none;
  }

  .guide-article-list li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 62px;
    padding: 0 26px;
    margin-bottom: 10px;
    font-size: 15px;
    background: #fbfdfc;
    border: 1px solid #eef3f1;
    cursor: pointer;
    transition: all .2s;
  }

  .guide-article-list li:hover {
    border-color: #0f8b7f;
    background: #f4f9f8;
  }

  .guide-article-title {
    display: flex;
    align-items: center;
    color: #33413f;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    padding-right: 20px;
  }

  .guide-article-title::before {
    content: '';
    width: 4px;
    height: 4px;
    margin-right: 12px;
    border-top: 1px solid #9aaba8;
    border-right: 1px solid #9aaba8;
    transform: rotate(45deg);
    flex-shrink: 0;
  }

  .guide-article-list li:hover .guide-article-title {
    color: #0f8b7f;
  }

  .guide-article-time {
    flex-shrink: 0;
    font-size: 13px;
    color: #9aaba8;
  }

  .guide-detail-head {
    padding-bottom: 16px;
    margin-bottom: 20px;
    border-bottom: 1px dashed #eef3f1;
  }

  .guide-detail-title {
    font-size: 20px;
    font-weight: bold;
    color: #1c2b2a;
    line-height: 30px;
  }

  .guide-detail-meta {
    margin-top: 10px;
    font-size: 13px;
    color: #9aaba8;
  }

  .guide-detail-back {
    margin-top: 30px;
    padding-top: 18px;
    border-top: 1px dashed #eef3f1;
  }

  .guide-detail-back /deep/ .el-button {
    border-color: #cfe3e0;
    color: #52605e;
    background: #f4f9f8;
  }

  .guide-detail-back /deep/ .el-button:hover {
    border-color: #0f8b7f;
    color: #0f8b7f;
  }

  .notice-card {
    background: #fff;
    margin-top: 20px;
    padding: 26px 34px 20px;
  }

  .notice-type-switch {
    display: flex;
  }

  .type-btn {
    height: 32px;
    line-height: 32px;
    padding: 0 18px;
    margin-left: 10px;
    font-size: 13px;
    border: 1px solid #e6eeed;
    color: #52605e;
    cursor: pointer;
    transition: all .2s;
  }

  .type-btn.active {
    background: #0f8b7f;
    border-color: #0f8b7f;
    color: #fff;
  }

  .notice-list {
    padding: 0;
    margin: 6px 0 0;
    list-style: none;
  }

  .notice-list li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    line-height: 46px;
    border-bottom: 1px dashed #eef3f1;
    font-size: 15px;
  }

  .notice-list li.empty {
    display: block;
    text-align: center;
    color: #9aaba8;
  }

  .notice-item-title {
    color: #33413f;
    cursor: pointer;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    padding-right: 20px;
  }

  .notice-item-title:hover {
    color: #0f8b7f;
  }

  .notice-item-time {
    flex-shrink: 0;
    font-size: 13px;
    color: #9aaba8;
  }

  .loc-card,
  .layout-card,
  .route-card {
    background: #fff;
    margin-top: 20px;
    padding: 22px 26px;
  }

  .loc-row {
    display: flex;
    padding: 10px 0;
    font-size: 14px;
    border-bottom: 1px dashed #eef3f1;
  }

  .loc-label {
    width: 100px;
    flex-shrink: 0;
    color: #9aaba8;
  }

  .loc-value {
    flex: 1;
    color: #33413f;
  }

  .loc-actions {
    margin-top: 18px;
  }

  .loc-actions /deep/ .el-button--primary {
    background-color: #0f8b7f;
    border-color: #0f8b7f;
  }

  .loc-actions /deep/ .el-button--primary:hover {
    background-color: #0a6f66;
    border-color: #0a6f66;
  }

  .layout-main {
    display: flex;
    margin-top: 16px;
  }

  .layout-map {
    flex: 1;
    min-width: 0;
  }

  .layout-side {
    width: 220px;
    flex-shrink: 0;
    margin-left: 20px;
    border: 1px solid #eef3f1;
  }

  .layout-side-title {
    height: 40px;
    line-height: 40px;
    padding: 0 14px;
    font-size: 14px;
    font-weight: bold;
    color: #1c2b2a;
    background: #f6fbfa;
    border-bottom: 1px solid #eef3f1;
  }

  .layout-building-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 44px;
    padding: 0 14px;
    font-size: 13px;
    color: #33413f;
    border-bottom: 1px solid #f4f8f7;
    cursor: pointer;
    transition: all .2s;
  }

  .layout-building-item:hover {
    background: #f6fbfa;
    color: #0f8b7f;
  }

  .layout-building-item.active {
    background: #0f8b7f;
    color: #fff;
  }

  .layout-building-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .layout-building-count {
    margin-left: 8px;
    font-size: 12px;
    opacity: .75;
  }

  .layout-floors {
    margin-top: 22px;
    border-top: 1px dashed #eef3f1;
    padding-top: 18px;
  }

  .layout-floors-title {
    font-size: 15px;
    font-weight: bold;
    color: #1c2b2a;
    margin-bottom: 14px;
  }

  .floor-block {
    display: flex;
    align-items: flex-start;
    padding: 10px 0;
    border-bottom: 1px dashed #f2f6f5;
  }

  .floor-name {
    width: 90px;
    flex-shrink: 0;
    font-size: 14px;
    color: #0f8b7f;
    font-weight: bold;
  }

  .floor-dept-list {
    flex: 1;
    display: flex;
    flex-wrap: wrap;
  }

  .floor-dept {
    display: flex;
    align-items: center;
    width: 200px;
    height: 34px;
    padding: 0 12px;
    margin: 0 10px 10px 0;
    border: 1px solid #eef3f1;
    background: #fff;
    font-size: 13px;
    cursor: pointer;
    transition: all .2s;
  }

  .floor-dept:hover {
    border-color: #0f8b7f;
    color: #0f8b7f;
  }

  .floor-dep-name {
    color: #33413f;
  }

  .floor-dep-addr {
    margin-left: 8px;
    font-size: 12px;
    color: #9aaba8;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .route-list {
    margin-top: 16px;
  }

  .route-item {
    display: flex;
    align-items: center;
    padding: 12px 0;
    border-bottom: 1px dashed #eef3f1;
  }

  .route-type {
    width: 52px;
    height: 26px;
    line-height: 26px;
    flex-shrink: 0;
    margin-right: 14px;
    text-align: center;
    font-size: 12px;
    color: #0f8b7f;
    background: #eef8f6;
    border-radius: 2px;
  }

  .route-text {
    flex: 1;
    font-size: 14px;
    line-height: 26px;
    color: #33413f;
  }

  .booking-card {
    background: #fff;
    margin-top: 20px;
    padding: 20px 26px;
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

  .booking-row {
    display: flex;
    flex-wrap: wrap;
  }

  .booking-item {
    width: 25%;
    padding: 12px 0;
    border-right: 1px dashed #eef3f1;
  }

  .booking-item:last-child {
    border-right: none;
  }

  .booking-label {
    font-size: 13px;
    color: #8a9b99;
  }

  .booking-value {
    margin-top: 6px;
    font-size: 15px;
    color: #0f8b7f;
    font-weight: bold;
  }

  .booking-rule-list {
    margin: 8px 0 0;
    padding-left: 20px;
    font-size: 13px;
    line-height: 26px;
    color: #5d7d79;
  }

  .way-card {
    background: #fff;
    margin-top: 20px;
    padding: 20px 26px 26px;
  }

  .way-list {
    display: flex;
  }

  .way-item {
    flex: 1;
    min-width: 0;
    padding: 24px 26px;
    border-radius: 4px;
  }

  .way-item + .way-item {
    margin-left: 20px;
  }

  .way-web {
    background: #f2f9f7;
    border: 1px solid #e2f0ec;
  }

  .way-wechat {
    background: linear-gradient(115deg, #0f8b7f 0%, #12a396 55%, #0a6f66 100%);
    color: #fff;
  }

  .way-head {
    display: flex;
    align-items: center;
  }

  .way-index {
    padding: 0 8px;
    line-height: 22px;
    font-size: 12px;
    color: #0f8b7f;
    background: #fff;
    border: 1px solid #0f8b7f;
    border-radius: 2px;
  }

  .way-wechat .way-index {
    color: #fff;
    background: rgba(255, 255, 255, .16);
    border-color: rgba(255, 255, 255, .7);
  }

  .way-name {
    margin-left: 10px;
    font-size: 18px;
    font-weight: bold;
    letter-spacing: 1px;
  }

  .way-icon {
    width: 52px;
    height: 52px;
    line-height: 52px;
    margin: 18px 0 12px;
    text-align: center;
    border-radius: 50%;
    background: #e3f3ef;
    color: #0f8b7f;
    font-size: 24px;
  }

  .way-desc {
    font-size: 14px;
    line-height: 1.9;
    color: #5d7d79;
  }

  .way-desc.light {
    color: #dcf2ef;
  }

  .way-points {
    margin: 12px 0 0;
    padding: 0;
    list-style: none;
    font-size: 13px;
    line-height: 28px;
    color: #7d928f;
  }

  .way-points li::before {
    content: '';
    display: inline-block;
    width: 5px;
    height: 5px;
    margin-right: 8px;
    vertical-align: middle;
    background: #0f8b7f;
    border-radius: 50%;
  }

  .way-btn {
    display: inline-block;
    margin-top: 18px;
    padding: 0 22px;
    height: 38px;
    line-height: 38px;
    font-size: 14px;
    color: #fff;
    background: #f6a623;
    border-radius: 2px;
    cursor: pointer;
    transition: background .2s;
  }

  .way-btn:hover {
    background: #e0961b;
  }

  .way-btn i {
    margin-left: 4px;
  }

  .way-wechat-body {
    display: flex;
    align-items: center;
    margin-top: 14px;
  }

  .way-wechat-info {
    flex: 1;
    min-width: 0;
    padding-right: 24px;
  }

  .way-steps {
    margin-top: 12px;
  }

  .way-step {
    display: flex;
    align-items: center;
    margin-bottom: 8px;
  }

  .way-step-no {
    flex-shrink: 0;
    width: 22px;
    height: 22px;
    line-height: 22px;
    text-align: center;
    border-radius: 50%;
    background: #f6a623;
    color: #fff;
    font-size: 12px;
  }

  .way-step-text {
    margin-left: 10px;
    font-size: 13px;
    color: #f2fbfa;
  }

  .way-tip {
    margin-top: 6px;
    font-size: 12px;
    color: #b9e6e1;
  }

  .way-tip i {
    margin-right: 6px;
  }

  .way-qr {
    flex-shrink: 0;
    width: 160px;
    text-align: center;
  }

  .way-qr-box {
    width: 150px;
    height: 150px;
    margin: 0 auto;
    padding: 6px;
    background: #fff;
    border-radius: 4px;
    box-shadow: 0 8px 22px rgba(0, 0, 0, .18);
  }

  .way-qr-img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: contain;
  }

  .way-qr-caption {
    margin-top: 10px;
    font-size: 12px;
    letter-spacing: 1px;
    color: #dcf2ef;
  }

  .dept-section {
    background: #fff;
    margin-top: 20px;
    padding: 26px;
  }

  .section-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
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

  .section-search {
    width: 280px;
  }

  .time-section {
    background: #fff;
    margin-top: 20px;
    padding: 26px;
  }

  .time-title {
    width: 280px;
    height: 44px;
    line-height: 44px;
    margin: 0 auto 24px;
    text-align: center;
    background: #2f7d74;
    color: #fff;
    font-size: 18px;
    letter-spacing: 2px;
  }

  .time-table {
    background: #2f7d74;
    border: 1px solid rgba(255, 255, 255, .5);
  }

  .time-row {
    display: flex;
  }

  .time-row + .time-row {
    border-top: 1px solid rgba(255, 255, 255, .5);
  }

  .time-cell {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    flex: 1;
    min-height: 74px;
    padding: 12px 16px;
    text-align: center;
    font-size: 15px;
    color: #fff;
  }

  .time-cell:first-child {
    flex: .8;
  }

  .time-cell:nth-child(2) {
    flex: 1.4;
  }

  .time-cell + .time-cell {
    border-left: 1px solid rgba(255, 255, 255, .5);
  }

  .time-cell.campus {
    font-weight: bold;
  }

  .time-head .time-cell {
    min-height: 54px;
    background: rgba(0, 0, 0, .12);
    font-size: 16px;
    font-weight: bold;
    letter-spacing: 2px;
  }

  .time-phone {
    margin-top: 6px;
    font-size: 13px;
    color: #d8f1ee;
  }

  .dept-tabs {
    display: flex;
    border: 1px solid #e6eeed;
  }

  .dept-tab {
    flex: 1;
    height: 48px;
    line-height: 48px;
    text-align: center;
    font-size: 15px;
    color: #33413f;
    background: #fff;
    border-right: 1px solid #e6eeed;
    cursor: pointer;
    transition: all .2s;
  }

  .dept-tab:last-child {
    border-right: none;
  }

  .dept-tab:hover {
    color: #0f8b7f;
  }

  .dept-tab.active {
    background: #3aa79b;
    color: #fff;
    font-weight: bold;
  }

  .dept-cards {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 20px;
    padding-top: 22px;
  }

  .dept-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 46px;
    padding: 0 16px;
    border: 1px solid #e6eeed;
    background: #fff;
    cursor: pointer;
    transition: all .2s;
  }

  .dept-card:hover {
    border-color: #0f8b7f;
    background: #f6fbfa;
  }

  .dept-card-name {
    font-size: 14px;
    color: #33413f;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .dept-card-arrow {
    flex-shrink: 0;
    margin-left: 8px;
    font-size: 12px;
    color: #0f8b7f;
    opacity: 0;
    transition: all .2s;
  }

  .dept-card:hover .dept-card-arrow {
    opacity: 1;
  }

  .back-top-btn {
    position: fixed;
    right: 26px;
    bottom: 90px;
    z-index: 1300;
    width: 48px;
    height: 48px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    background: #fff;
    border: 1px solid #e6eeed;
    box-shadow: 0 6px 20px rgba(15, 139, 127, .16);
    color: #0f8b7f;
    cursor: pointer;
    transition: all .2s;
  }

  .back-top-btn i {
    font-size: 20px;
  }

  .back-top-btn span {
    margin-top: 2px;
    font-size: 11px;
  }

  .back-top-btn:hover {
    background: #0f8b7f;
    color: #fff;
  }

  .promo-row {
    display: flex;
    margin-top: 20px;
  }

  .promo-card {
    flex: 1;
    height: 150px;
    padding: 30px 34px;
    color: #fff;
    cursor: pointer;
    position: relative;
    overflow: hidden;
    transition: all .2s;
  }

  .promo-card:hover {
    transform: translateY(-3px);
  }

  .promo-card + .promo-card {
    margin-left: 20px;
  }

  .promo-blue {
    background: linear-gradient(120deg, #2f86c9, #6cb0dd);
  }

  .promo-orange {
    background: linear-gradient(120deg, #e79a3c, #f2c06a);
  }

  .promo-title {
    font-size: 24px;
    font-weight: bold;
    letter-spacing: 3px;
  }

  .promo-desc {
    margin-top: 12px;
    font-size: 13px;
    opacity: .9;
  }

  .promo-more {
    margin-top: 18px;
    font-size: 13px;
  }

  .empty {
    text-align: center;
    color: #9aaba8;
    padding: 60px 0;
    font-size: 14px;
  }

  .notice-detail-content {
    font-size: 14px;
    line-height: 28px;
    color: #33413f;
  }

  .notice-detail-content p {
    margin: 0 0 8px;
  }

  .guide-detail-meta span {
    margin-right: 16px;
  }
</style>
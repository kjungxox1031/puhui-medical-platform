<#
  普惠医疗 · 提测前 Bug 注入包（练测试用）
  ------------------------------------------------------------
  用法：
    powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action List
    powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Status
    powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply -Ids 9,10,12
    powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Apply
    powershell -ExecutionPolicy Bypass -File scripts\bug-inject.ps1 -Action Revert

  说明：
    1. 注入点分布在 service-hosp / service-user / service-msm / service-cmn 与运营后台 platform-side
    2. 后端按服务分别编译打包重启；前端（BUG-32~39）直接改 dist 产物，不编译、不重启
    3. 每次 Apply/Revert 自动：编译 -> 注入 jar -> 重建镜像 -> 重启容器 -> 健康检查
    4. 源码备份为 xxx.java.bugbak / xxx.js.bugbak，Revert 从备份还原，可反复切换
    5. 前端注入后浏览器需 Ctrl+F5 强刷；BUG-39 会让全站 401，建议单独验证
    6. 注入后请用 scripts\smoke.ps1 或小程序找 bug；答案用 -Action List 查看
#>
param(
    [ValidateSet('List', 'Status', 'Apply', 'Revert')]
    [string]$Action = 'List',
    [string]$Ids = '',
    [switch]$NoDeploy
)

$ErrorActionPreference = 'Stop'

$Root = 'D:\puhui'
$Utf8 = New-Object System.Text.UTF8Encoding($false)

$Targets = @{
    'hosp' = [pscustomobject]@{
        Key       = 'hosp'
        Svc       = 'service-hosp'
        Container = 'puhui-service-hosp'
        Src       = Join-Path $Root 'service\service_hosp\src\main\java\com\atguigu\yygh\hosp\service\impl\MpVisitServiceImpl.java'
        Jar       = Join-Path $Root 'service\service_hosp\target\service-hosp.jar'
        Health    = 'http://localhost:8201/api/slots?depcode=200048273'
    }
    'user' = [pscustomobject]@{
        Key       = 'user'
        Svc       = 'service-user'
        Container = 'puhui-service-user'
        Src       = Join-Path $Root 'service\service_user\src\main\java\com\atguigu\yygh\user\controller\MpLoginApiController.java'
        Jar       = Join-Path $Root 'service\service_user\target\service_user-0.0.1-SNAPSHOT.jar'
        Health    = 'http://localhost:8150/api/login/phone'
    }
    'msm' = [pscustomobject]@{
        Key       = 'msm'
        Svc       = 'service-msm'
        Container = 'puhui-service-msm'
        Src       = Join-Path $Root 'service\service_msm\src\main\java\com\atguigu\yygh\msm\controller\MsmApiController.java'
        Jar       = Join-Path $Root 'service\service_msm\target\service_msm-0.0.1-SNAPSHOT.jar'
        Health    = 'http://localhost:8204/api/msm/send/13000000000'
    }
    'cmn' = [pscustomobject]@{
        Key       = 'cmn'
        Svc       = 'service-cmn'
        Container = 'puhui-service-cmn'
        Src       = Join-Path $Root 'service\service_cmn\src\main\java\com\atguigu\yygh\cmn\service\impl\NoticeServiceImpl.java'
        Jar       = Join-Path $Root 'service\service_cmn\target\service-cmn.jar'
        Health    = 'http://localhost:8202/api/cmn/notice/findByType/1'
    }
    'admin' = [pscustomobject]@{
        Key       = 'admin'
        Svc       = 'platform-side'
        Container = 'puhui-nginx'
        Src       = Join-Path $Root 'platform-side\dist\app.js'
        Dist      = Join-Path $Root 'platform-side\dist'
        Jar       = ''
        Health    = 'http://localhost:8091/'
        Static    = $true
    }
}

function Get-BugFile([object]$t, [object]$bug) {
    if ($t.Static -and $bug.PSObject.Properties['File'] -and $bug.File) {
        return (Join-Path $t.Dist $bug.File)
    }
    return $t.Src
}

$rawProbe = [System.IO.File]::ReadAllText($Targets['hosp'].Src, [System.Text.Encoding]::UTF8)
$NL = if ($rawProbe.Contains("`r`n")) { "`r`n" } else { "`n" }

function P([string]$old, [string]$new) {
    return [pscustomobject]@{ Old = $old; New = $new }
}

$Bugs = @(
    [pscustomobject]@{
        Id = 1; Target = 'hosp'; Area = '预约挂号'
        Name = '号源边界判断写错（满号仍可挂号）'
        Pairs = @(P `
                '        if (!online && !StringUtils.isEmpty(periodValue) && remainingQuota(depcode, deptName, doctorName, periodValue, day) <= 0) {' `
                '        if (!online && !StringUtils.isEmpty(periodValue) && remainingQuota(depcode, deptName, doctorName, periodValue, day) < 0) {')
        Symptom = '余号为 0 的时段依然能挂号成功，号源被超卖'
        Repro = '挂「200048273#沈悦」上午（am_left=0），期望被拒，实际成功并生成订单'
        Root = '边界条件 <=0 写成 <0，等于 0 时漏判'
    }
    [pscustomobject]@{
        Id = 2; Target = 'hosp'; Area = '入参校验'
        Name = '非法就诊时段被静默当成上午'
        Pairs = @(P `
                ('        if ("pm".equals(value) || "下午".equals(value)) {' + $NL + '            return "pm";' + $NL + '        }' + $NL + '        return "";') `
                ('        if ("pm".equals(value) || "下午".equals(value)) {' + $NL + '            return "pm";' + $NL + '        }' + $NL + '        return "am";'))
        Symptom = '传 period=abc 这类非法值不会报错，直接按上午挂号'
        Repro = 'period 传 "abc" 或 "早班"，期望拒绝，实际挂号成功且记录为上午'
        Root = '未知时段的兜底值从「空」改成了「上午」，导致校验被绕过'
    }
    [pscustomobject]@{
        Id = 3; Target = 'hosp'; Area = '缴费金额'
        Name = '金额用 double 运算导致精度丢失'
        Pairs = @(P `
                '        BigDecimal fee = online ? ONLINE_FEE : feeOf(depcode, deptName, doctorName);' `
                '        BigDecimal fee = online ? ONLINE_FEE : new BigDecimal(feeOf(depcode, deptName, doctorName).doubleValue() + 0.1);')
        Symptom = '缴费单金额出现 200.09999999999999 这类脏数字，对账不平'
        Repro = '正常挂号后查看缴费单金额，期望 200.1，实际带一长串小数'
        Root = '用 double 做金额累加后直接 new BigDecimal(double)'
    }
    [pscustomobject]@{
        Id = 4; Target = 'hosp'; Area = '缴费支付'
        Name = '重复支付非幂等，二次支付报错'
        Pairs = @(P `
                ('        if (BILL_PAID.equals(bill.getStatus())) {' + $NL + '            return true;' + $NL + '        }') `
                ('        if (BILL_PAID.equals(bill.getStatus())) {' + $NL + '            return false;' + $NL + '        }'))
        Symptom = '已缴费的单据再次支付会提示「缴费单不存在或无权缴费」'
        Repro = '对同一 bill_id 连续调用两次 /api/pay，第二次期望仍返回成功，实际报错'
        Root = '幂等分支返回值从 true 改成 false'
    }
    [pscustomobject]@{
        Id = 5; Target = 'hosp'; Area = '在线问诊'
        Name = '问诊消息截断未判长度导致 500'
        Pairs = @(P `
                '        String content = hasImage ? image : (text == null ? "" : text);' `
                '        String content = hasImage ? image : (text == null ? "" : text.substring(0, 200));')
        Symptom = '发送较短文字直接 500，较长文字反而正常'
        Repro = 'POST /api/consult/send 传 text="你好"，期望正常回显，实际 500'
        Root = 'substring 固定截取 200 位，未判断字符串实际长度'
    }
    [pscustomobject]@{
        Id = 6; Target = 'hosp'; Area = '智能分诊'
        Name = '智能分诊关键词包含方向写反'
        Pairs = @(P `
                '                if (input.contains(rule[i])) {' `
                '                if (rule[i].contains(input)) {')
        Symptom = '输入完整句子时永远落到「全科门诊」，只有恰好等于关键词才命中'
        Repro = 'POST /api/triage 传 symptom="最近胸闷气短心慌"，期望心内科，实际全科门诊'
        Root = 'contains 的主客体写反，判断方向错误'
    }
    [pscustomobject]@{
        Id = 7; Target = 'hosp'; Area = '号源列表'
        Name = '医生状态过滤条件取反'
        Pairs = @(P `
                ('            if (null != doctor.getStatus() && 0 == doctor.getStatus()) {' + $NL + '                continue;' + $NL + '            }') `
                ('            if (null != doctor.getStatus() && 0 != doctor.getStatus()) {' + $NL + '                continue;' + $NL + '            }'))
        Symptom = '正常出诊医生全部消失，科室号源退化成「全科门诊 / 值班医生」'
        Repro = '查 /api/slots?depcode=200048273，期望沈悦、顾文博，实际变成全科门诊值班医生'
        Root = '0 == status 写成 0 != status，过滤逻辑反转'
    }
    [pscustomobject]@{
        Id = 8; Target = 'hosp'; Area = '订单状态'
        Name = '缴费状态判断取反，未缴费显示已缴费'
        Pairs = @(P `
                ('        if (null != bill && BILL_UNPAID.equals(bill.getStatus())) {' + $NL + '            return "unpaid";' + $NL + '        }') `
                ('        if (null != bill && !BILL_UNPAID.equals(bill.getStatus())) {' + $NL + '            return "unpaid";' + $NL + '        }'))
        Symptom = '刚挂完号还没交钱，订单就显示「已缴费」；交完钱反而显示未缴费'
        Repro = '挂号后调 /api/init，期望 pay_status=unpaid，实际 paid；缴费后变回 unpaid'
        Root = '状态比较多了个取反，未缴费与已缴费判断颠倒'
    }
    [pscustomobject]@{
        Id = 9; Target = 'hosp'; Area = '单号生成'
        Name = '订单号随机段过短导致撞号'
        Pairs = @(P `
                '        int random = new Random().nextInt(9000) + 1000;' `
                '        int random = new Random().nextInt(9) + 1;')
        Symptom = '同一秒内连续下单偶发订单号/缴费单号重复，列表出现串单或覆盖'
        Repro = '1 秒内连续给 3 个就诊人挂号，检查返回的 order_id 是否重复'
        Root = '随机数区间从 9000 缩到 9，冲突概率放大两个数量级'
    }
    [pscustomobject]@{
        Id = 10; Target = 'hosp'; Area = '日期时区'
        Name = '就诊日期按 UTC 计算（容器时区坑）'
        Pairs = @(P `
                '        return new SimpleDateFormat("yyyyMMdd").format(new Date());' `
                ('        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");' + $NL + '        format.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));' + $NL + '        return format.format(new Date());'))
        Symptom = '北京时间 08:00 前挂号，订单 slot_date 记成前一天，跨天号源统计错乱'
        Repro = '凌晨时段挂号后查 /api/init，对比 slot_date 与本机日期，会差一天'
        Root = '容器默认 UTC，日期格式化未指定 Asia/Shanghai'
    }
    [pscustomobject]@{
        Id = 11; Target = 'hosp'; Area = '并发'
        Name = 'SimpleDateFormat 静态共享（并发不安全）'
        Pairs = @(
            P `
                '    private static final String SLOT_SEPARATOR = "#";' `
                ('    private static final String SLOT_SEPARATOR = "#";' + $NL + '    private static final SimpleDateFormat SHARED_FMT = new SimpleDateFormat("yyyyMMddHHmmss");')
            P `
                '        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");' `
                '        SimpleDateFormat format = SHARED_FMT;'
        )
        Symptom = '并发压测时订单号日期段错乱，偶发同一订单号被两个请求生成'
        Repro = '并行发起 20 次挂号，批量校验 order_id 长度与日期段是否统一'
        Root = 'SimpleDateFormat 非线程安全却被声明为 static 共享'
    }
    [pscustomobject]@{
        Id = 12; Target = 'hosp'; Area = '缴费支付'
        Name = '支付成功但未落库'
        Pairs = @(P `
                ('        bill.setPayTime(formatDateTime(now));' + $NL + '        bill.setUpdateTime(now);' + $NL + '        mpBillRepository.save(bill);' + $NL + '        return true;') `
                ('        bill.setPayTime(formatDateTime(now));' + $NL + '        bill.setUpdateTime(now);' + $NL + '        return true;'))
        Symptom = '支付接口返回成功，刷新后仍是「待缴费」，还能再付一次，存在资损风险'
        Repro = '支付后查 /api/init，缴费单状态应变为「已缴费」，实际仍「待缴费」；再次支付仍成功'
        Root = '更新了内存对象却漏掉 save，事务里没有任何落库动作'
    }
    [pscustomobject]@{
        Id = 13; Target = 'user'; Area = '登录安全'
        Name = '验证码登录后未失效'
        Pairs = @(P `
                '        redisTemplate.delete(phone);' `
                '        redisTemplate.opsForValue().set(phone, cacheCode, 5, java.util.concurrent.TimeUnit.MINUTES);')
        Symptom = '同一个短信验证码可以反复登录，验证码形同虚设（可重放）'
        Repro = '用同一 sms_code 连续调用两次 /api/login/phone，期望第二次 400，实际两次都成功'
        Root = '登录成功后没有删除 Redis 中的验证码，反而刷新了有效期'
    }
    [pscustomobject]@{
        Id = 14; Target = 'hosp'; Area = '重复预约'
        Name = '有过在线问诊就拦线下挂号'
        Pairs = @(P `
                '            if (type.equals(visitType)) {' `
                '            if (type.equals(visitType) || VISIT_ONLINE.equals(type)) {')
        Symptom = '用户做过在线问诊后，同科室线下挂号被误判为重复预约'
        Repro = '先在线问诊下单并支付，再挂同科室线下号，期望成功，实际被拒'
        Root = '重复判定把「历史在线问诊」也当成冲突，类型判断多加了一个条件'
    }
    [pscustomobject]@{
        Id = 15; Target = 'hosp'; Area = '智能分诊'
        Name = '分诊同分时后者覆盖前者'
        Pairs = @(P `
                '            if (score > bestScore) {' `
                '            if (score >= bestScore) {')
        Symptom = '多个症状命中不同科室且分数相同时，结果永远落在最后一个科室（皮肤专科）'
        Repro = 'POST /api/triage 传 symptom="胸闷 皮肤痒"，期望心内科，实际皮肤专科'
        Root = '最优分比较用 >=，同分时后面的规则覆盖前面'
    }
    [pscustomobject]@{
        Id = 16; Target = 'hosp'; Area = '号源列表'
        Name = '下午号源被计入上午'
        Pairs = @(P `
                ('            String key = null != schedule.getWorkTime() && 1 == schedule.getWorkTime() ? "pm" : "am";' + $NL + '            quota.put(key, (Integer) quota.get(key) + available);') `
                ('            String key = "am";' + $NL + '            quota.put(key, (Integer) quota.get(key) + available);'))
        Symptom = '上午余号虚高、下午余号恒为 0，用户挂不到下午号'
        Repro = '查 /api/slots?depcode=200048273，沈悦 am_left 明显偏大而 pm_left=0'
        Root = '按 workTime 区分上下午的三元表达式被写死成 "am"'
    }
    [pscustomobject]@{
        Id = 17; Target = 'hosp'; Area = '订单列表'
        Name = '订单列表写死只返回 3 条'
        Pairs = @(P `
                '        for (MpOrder order : mpOrderRepository.findByUserIdAndPatientOrderByCreateTimeDesc(uid, name)) {' `
                ('        int shownOrders = 0;' + $NL + '        for (MpOrder order : mpOrderRepository.findByUserIdAndPatientOrderByCreateTimeDesc(uid, name)) {' + $NL + '            if (shownOrders++ >= 3) {' + $NL + '                break;' + $NL + '            }'))
        Symptom = '用户订单超过 3 单后，首页只剩最近 3 单，历史订单「凭空消失」'
        Repro = '给同一就诊人挂 4 个不同科室的号，调 /api/init，期望 4 条订单，实际只有 3 条'
        Root = '循环里加了写死的条数上限，接口未暴露分页参数'
    }
    [pscustomobject]@{
        Id = 18; Target = 'hosp'; Area = '缴费金额'
        Name = '缴费单比订单多收 1 分钱'
        Pairs = @(P `
                '        bill.setAmount(fee);' `
                '        bill.setAmount(fee.add(new BigDecimal("0.01")));')
        Symptom = '缴费单金额与订单金额不一致，差 0.01 元，对账永远不平'
        Repro = '挂号后对比 /api/init 中订单 fee 与缴费单 amount，期望相等，实际差 0.01'
        Root = '生成缴费单时对金额额外做了一次加法，两处金额来源不一致'
    }
    [pscustomobject]@{
        Id = 19; Target = 'hosp'; Area = '数据初始化'
        Name = '首页初始化没有幂等保护，账单报告越刷越多'
        Pairs = @(
            P `
                '        if (mpBillRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient).isEmpty()) {' `
                '        if (true) {'
            P `
                '        if (mpReportRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient).isEmpty()) {' `
                '        if (true) {'
        )
        Symptom = '用户反复刷新首页，示例账单和检查报告成倍增加，列表越刷越长'
        Repro = '同一就诊人连续调用 3 次 /api/init，期望账单恒为 2 条，实际 2→4→6 条'
        Root = '初始化数据前少了存在性判断，重复插入（真实项目中定时任务/初始化脚本无幂等的典型事故）'
    }
    [pscustomobject]@{
        Id = 20; Target = 'hosp'; Area = '号源列表'
        Name = '号源列表余号多显示 1 个（off-by-one）'
        Pairs = @(P `
                ('            item.put("slot_id", deptName + SLOT_SEPARATOR + doctorName);' + $NL + '            item.put("dept", deptName);' + $NL + '            item.put("doctor", doctorName);' + $NL + '            item.put("fee", new BigDecimal(doctor[1]));' + $NL + '            item.put("title", doctor[2] + " · 今日出诊");' + $NL + '            item.put("am_label", "上午 08:30-11:30");' + $NL + '            item.put("am_left", amLeft);') `
                ('            item.put("slot_id", deptName + SLOT_SEPARATOR + doctorName);' + $NL + '            item.put("dept", deptName);' + $NL + '            item.put("doctor", doctorName);' + $NL + '            item.put("fee", new BigDecimal(doctor[1]));' + $NL + '            item.put("title", doctor[2] + " · 今日出诊");' + $NL + '            item.put("am_label", "上午 08:30-11:30");' + $NL + '            item.put("am_left", amLeft + 1);'))
        Symptom = '列表显示还有 1 个号，点进去却提示已约满，用户反复重试'
        Repro = '把某医生上午号全部挂满后查 /api/slots，期望 am_left=0，实际仍显示 1'
        Root = '余号输出时多加了 1，展示值与实际可约值不一致（经典 off-by-one）'
    }
    [pscustomobject]@{
        Id = 21; Target = 'hosp'; Area = '在线问诊'
        Name = '问诊聊天记录倒序'
        Pairs = @(P `
                '        consultation.getMessages().add(consultMessage("patient", content, formatTime(now)));' `
                '        consultation.getMessages().add(0, consultMessage("patient", content, formatTime(now)));')
        Symptom = '一问一答顺序颠倒，最新消息显示在最上面，患者以为医生没回复'
        Repro = '连续发送 3 条消息，查看 /api/init 的 consult.messages 顺序，期望正序，实际倒序'
        Root = '新消息插入到列表头部而不是尾部'
    }
    [pscustomobject]@{
        Id = 22; Target = 'hosp'; Area = '单号生成'
        Name = '缴费单号前缀写成订单号前缀'
        Pairs = @(P `
                '        String billId = generateNo("BJ", now);' `
                '        String billId = generateNo("GH", now);')
        Symptom = '缴费单号与订单号前缀相同，退款/对账按前缀区分单据时会串数据'
        Repro = '挂号后查 /api/init，期望 bills[0].bill_id 以 BJ 开头，实际以 GH 开头'
        Root = '生成单号时前缀常量传错，单据类型无法区分'
    }
    [pscustomobject]@{
        Id = 23; Target = 'hosp'; Area = '日期格式化'
        Name = '缴费时间丢失年份'
        Pairs = @(P `
                '        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);' `
                '        return new SimpleDateFormat("MM-dd HH:mm").format(date);')
        Symptom = '缴费时间显示成 12-09 10:20，跨年后对账无法区分年份'
        Repro = '挂号后查 /api/init 的 bills[].time，期望含年份，实际只有月日'
        Root = '日期格式串漏写 yyyy'
    }
    [pscustomobject]@{
        Id = 24; Target = 'hosp'; Area = '号源列表'
        Name = '科室无排班时返回空列表（前端白屏）'
        Pairs = @(P `
                ('            List<Map<String, Object>> realList = realDoctorSlots(depcode);' + $NL + '            if (!realList.isEmpty()) {' + $NL + '                return realList;' + $NL + '            }') `
                ('            List<Map<String, Object>> realList = realDoctorSlots(depcode);' + $NL + '            return realList;'))
        Symptom = '老科室/新科室没有排班数据时号源接口返回空数组，小程序科室页白屏'
        Repro = 'GET /api/slots?depcode=999999，期望兜底显示全科门诊，实际返回空列表'
        Root = '空结果没有走兜底分支，直接返回空集合'
    }
    [pscustomobject]@{
        Id = 25; Target = 'hosp'; Area = '智能分诊'
        Name = '分诊关键词下标偏移，把就医建议当关键词'
        Pairs = @(P `
                '            for (int i = 3; i < rule.length; i++) {' `
                '            for (int i = 2; i < rule.length; i++) {')
        Symptom = '输入「建议」「尽快」这类词也会命中专科，分诊结果全乱'
        Repro = 'POST /api/triage 传 symptom="建议"，期望全科门诊未匹配，实际命中某个专科'
        Root = '规则数组下标从 3 写成 2，把第三列的推荐建议文本也当成了匹配关键词'
    }
    [pscustomobject]@{
        Id = 26; Target = 'hosp'; Area = '缴费金额'
        Name = '在线问诊挂号费多写一个 0'
        Pairs = @(P `
                '    private static final BigDecimal ONLINE_FEE = BigDecimal.valueOf(20);' `
                '    private static final BigDecimal ONLINE_FEE = BigDecimal.valueOf(200);')
        Symptom = '在线图文问诊收费 200 元，是预期的 10 倍，用户投诉乱收费'
        Repro = '下在线问诊单后查 /api/init，期望 fee=20，实际 200'
        Root = '金额常量多打一个 0（真实项目中配置值手误的经典事故）'
    }
    [pscustomobject]@{
        Id = 27; Target = 'msm'; Area = '验证码'
        Name = '验证码有效期单位写成秒'
        Pairs = @(P `
                '            redisTemplate.opsForValue().set(phone, mockCode, 5, TimeUnit.MINUTES);' `
                '            redisTemplate.opsForValue().set(phone, mockCode, 5, TimeUnit.SECONDS);')
        Symptom = '收到验证码还没输完就提示已过期，5 秒后必然登录失败'
        Repro = '取验证码后等待 10 秒再登录，期望成功，实际 400 验证码错误或已过期'
        Root = 'TimeUnit.MINUTES 写成 TimeUnit.SECONDS，有效期从 5 分钟变 5 秒'
    }
    [pscustomobject]@{
        Id = 28; Target = 'user'; Area = '参数校验'
        Name = '登录接口漏校验手机号'
        Pairs = @(P `
                ('        if (StringUtils.isEmpty(phone) || StringUtils.isEmpty(smsCode)) {' + $NL + '            return Result.build(400, "手机号或验证码不能为空");' + $NL + '        }') `
                ('        if (StringUtils.isEmpty(smsCode)) {' + $NL + '            return Result.build(400, "手机号或验证码不能为空");' + $NL + '        }'))
        Symptom = '不传手机号直接 500，异常栈暴露到日志，前端只看到「系统繁忙」'
        Repro = 'POST /api/login/phone 只传 sms_code，期望 400 参数校验，实际 500'
        Root = '入参校验条件被削掉一半，phone 为 null 直接进 Redis 查询'
    }
    [pscustomobject]@{
        Id = 29; Target = 'user'; Area = '用户信息'
        Name = '昵称截取下标写错（短号 500、长号泄露）'
        Pairs = @(P `
                '            userInfo.setNickName("手机用户" + phone.substring(phone.length() - 4));' `
                '            userInfo.setNickName("手机用户" + phone.substring(4));')
        Symptom = '手机号较短时注册直接 500；正常号码则昵称里带出一长串号码，隐私泄露'
        Repro = '用 phone="12" 取码后登录，期望正常建号，实际 500；正常号码昵称异常'
        Root = '想取后 4 位却写成跳过前 4 位，且没做长度校验'
    }
    [pscustomobject]@{
        Id = 30; Target = 'user'; Area = '隐私'
        Name = '登录响应返回未脱敏手机号'
        Pairs = @(P `
                '        data.put("masked_phone", maskPhone(phone));' `
                '        data.put("masked_phone", phone);')
        Symptom = '接口返回完整手机号，抓包即可拿到明文号码，等保测评直接挂'
        Repro = '登录后检查响应 masked_phone，期望 139****9099，实际完整号码'
        Root = '脱敏方法被绕过，直接返回原始手机号'
    }
    [pscustomobject]@{
        Id = 31; Target = 'cmn'; Area = '公告'
        Name = '公告列表排序方向写反'
        Pairs = @(P `
                ('                .orderByDesc("is_top")' + $NL + '                .orderByDesc("create_time")' + $NL + '                .last("limit 10");') `
                ('                .orderByAsc("is_top")' + $NL + '                .orderByAsc("create_time")' + $NL + '                .last("limit 10");'))
        Symptom = '置顶公告沉底、最新公告排最后，用户端公告永远看到最旧的一条'
        Repro = 'GET /api/cmn/notice/findByType/1，期望置顶公告在第一条，实际在最后'
        Root = 'orderByDesc 改成 orderByAsc，排序方向反转'
    }
    [pscustomobject]@{
        Id = 32; Target = 'admin'; File = '17.js'; Area = '运营后台·医院列表'
        Name = '翻页永远停在第一页（页码被写死）'
        Pairs = @(P `
                '      this.page = page;' `
                '      this.page = 1;')
        Symptom = '医院列表点第 2 页、第 3 页数据完全没变，始终是第一页那 10 条'
        Repro = '医院管理列表点分页「2」，期望看到第 11~20 条，实际仍是第 1~10 条'
        Root = 'fetchData 内把入参 page 覆盖成 1，页码状态永远回到第一页'
    }
    [pscustomobject]@{
        Id = 33; Target = 'admin'; File = '17.js'; Area = '运营后台·医院列表'
        Name = '上线状态列文案显示颠倒'
        Pairs = @(P `
                '_vm._s(scope.row.status === 0 ? "未上线" : "已上线")' `
                '_vm._s(scope.row.status === 0 ? "已上线" : "未上线")')
        Symptom = '已上线的医院状态列显示「未上线」，未上线的反而显示「已上线」'
        Repro = '对比一家已上线与一家未上线医院的状态列，文案与实际状态相反'
        Root = '三元表达式两个分支文案写反，数据本身没错'
    }
    [pscustomobject]@{
        Id = 34; Target = 'admin'; File = '17.js'; Area = '运营后台·医院列表'
        Name = '序号列从 0 开始（off-by-one）'
        Pairs = @(P `
                '_vm._s((_vm.page - 1) * _vm.limit + scope.$index + 1)' `
                '_vm._s((_vm.page - 1) * _vm.limit + scope.$index)')
        Symptom = '序号列第一页是 0~9、第二页是 10~19，整体比实际行号少 1'
        Repro = '观察列表序号列，期望第一页从 1 开始，实际从 0 开始'
        Root = '序号计算漏加偏移量 +1，翻页后与真实序号错位'
    }
    [pscustomobject]@{
        Id = 35; Target = 'admin'; File = '17.js'; Area = '运营后台·医院列表'
        Name = '上下线请求状态值被写死（下不了线）'
        Pairs = @(P `
                '__WEBPACK_IMPORTED_MODULE_0__api_hosp__["a" /* default */].updateStatus(id, status).then(function (response) {' `
                '__WEBPACK_IMPORTED_MODULE_0__api_hosp__["a" /* default */].updateStatus(id, 1).then(function (response) {')
        Symptom = '点「下线」提示操作成功，但医院状态仍是「已上线」，永远下不了线'
        Repro = '对已上线医院点「下线」，刷新列表状态未变；点「上线」则正常'
        Root = '调用接口时把 status 参数写死成 1，所有操作都变成上线'
    }
    [pscustomobject]@{
        Id = 36; Target = 'admin'; File = '7.js'; Area = '运营后台·预约订单'
        Name = '挂号费整列空白（字段名对不上）'
        Pairs = @(P `
                'attrs: { prop: "amount", label: "挂号费", width: "70" }' `
                'attrs: { prop: "amt", label: "挂号费", width: "70" }')
        Symptom = '订单列表「挂号费」整列空白，但点进详情金额又是正常的'
        Repro = '打开预约订单列表，期望看到 200.1 之类的金额，实际整列为空'
        Root = '表格列 prop 写成后端不存在的 amt，前端取不到值且不报错'
    }
    [pscustomobject]@{
        Id = 37; Target = 'admin'; File = '8.js'; Area = '运营后台·公告管理'
        Name = '删除公告后列表不刷新'
        Pairs = @(P `
                '        _this6.fetchData(_this6.page);' `
                '        // _this6.fetchData(_this6.page);')
        Symptom = '删除提示「删除成功」，但被删公告仍留在列表里，手动刷新才消失'
        Repro = '删除任意一条公告，期望该行立即消失，实际仍在（F5 后才消失）'
        Root = '删除成功回调里漏掉重新拉取列表'
    }
    [pscustomobject]@{
        Id = 38; Target = 'admin'; File = '3.js'; Area = '运营后台·登录'
        Name = '登录成功后停留在登录页'
        Pairs = @(P `
                "_this.`$router.push({ path: _this.redirect || '/' });" `
                "// _this.`$router.push({ path: _this.redirect || '/' });")
        Symptom = '账号密码正确、loading 正常结束，但页面停在登录页没有任何跳转'
        Repro = '用 admin/admin 登录，期望进入首页，实际仍停在登录页且无任何提示'
        Root = '登录成功回调里的路由跳转被注释掉，token 已存但没进后台'
    }
    [pscustomobject]@{
        Id = 39; Target = 'admin'; File = 'app.js'; Area = '运营后台·全局请求'
        Name = '请求头漏带 token（全站 401）'
        Pairs = @(P `
                "config.headers['token'] = Object(__WEBPACK_IMPORTED_MODULE_4__utils_auth__[`"a`" /* getToken */])();" `
                "// config.headers['token'] = Object(__WEBPACK_IMPORTED_MODULE_4__utils_auth__[`"a`" /* getToken */])();")
        Symptom = '登录后所有列表接口 401/非法 token，页面大面积空白并弹红色错误提示'
        Repro = '登录后打开任意列表页，期望正常出数据，实际接口全部 401（建议单独注入验证）'
        Root = '请求拦截器不再写入 token 请求头，后端鉴权全部拒绝'
    }
)

function Show-Catalog {
    Write-Output ''
    Write-Output '==================== Bug 注入目录 ===================='
    foreach ($b in $Bugs) {
        $svc = $Targets[$b.Target].Svc
        $where = if ($b.PSObject.Properties['File'] -and $b.File) { ' / dist\' + $b.File } else { '' }
        Write-Output ''
        Write-Output ("[BUG-{0}] {1}    （服务：{2}{3} / 影响面：{4}）" -f $b.Id, $b.Name, $svc, $where, $b.Area)
        Write-Output ("  现象    : {0}" -f $b.Symptom)
        Write-Output ("  复现    : {0}" -f $b.Repro)
        Write-Output ("  根因    : {0}" -f $b.Root)
    }
    Write-Output ''
}

function Get-TargetState([object]$t, [object]$bug) {
    $text = [System.IO.File]::ReadAllText((Get-BugFile $t $bug), [System.Text.Encoding]::UTF8)
    $allNew = $true
    $allOld = $true
    foreach ($p in $bug.Pairs) {
        if (-not $text.Contains($p.New)) { $allNew = $false }
        if (-not $text.Contains($p.Old)) { $allOld = $false }
    }
    if ($allNew) { return '已注入' }
    if ($allOld) { return '未注入' }
    return '部分注入'
}

function Invoke-Compile([object]$t) {
    $work = Join-Path $Root (".build\inject\" + $t.Key)
    $clsDir = Join-Path $work 'classes'
    $libDir = Join-Path $work 'lib'
    $stage = Join-Path $work 'stage'
    if (-not (Test-Path $clsDir)) { New-Item -ItemType Directory $clsDir -Force | Out-Null }
    if (-not (Test-Path $libDir)) { New-Item -ItemType Directory $libDir -Force | Out-Null }
    Remove-Item $stage -Recurse -Force -ErrorAction SilentlyContinue
    New-Item -ItemType Directory (Join-Path $stage 'BOOT-INF\classes') -Force | Out-Null

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($t.Jar)
    foreach ($e in $zip.Entries) {
        if ($e.FullName -match '^BOOT-INF/classes/(.+)$' -and $e.Length -gt 0) {
            $dest = Join-Path $clsDir $Matches[1]
            $dir = Split-Path $dest -Parent
            if (-not (Test-Path $dir)) { New-Item -ItemType Directory $dir -Force | Out-Null }
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
        }
        elseif ($e.FullName -match '^BOOT-INF/lib/(.+\.jar)$') {
            $dest = Join-Path $libDir $Matches[1]
            if (-not (Test-Path $dest)) {
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
            }
        }
    }
    $zip.Dispose()

    $cp = "$clsDir;" + (Join-Path $Root 'model\target\classes') + ";$libDir\*"
    $lombokJar = Join-Path $Root '.build\lombok-1.18.34.jar'
    if (-not (Test-Path $lombokJar)) {
        Write-Host '[编译] 下载 lombok-1.18.34（JDK21 兼容）...'
        Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/projectlombok/lombok/1.18.34/lombok-1.18.34.jar' `
            -OutFile $lombokJar -TimeoutSec 90 -UseBasicParsing
    }
    $javacArgs = @('-J-Duser.language=en', '-J-Duser.country=US', '--release', '8',
        '-parameters',
        '-processorpath', $lombokJar,
        '-encoding', 'UTF-8', '-nowarn', '-cp', $cp,
        '-d', (Join-Path $stage 'BOOT-INF\classes'), $t.Src)
    $out = & javac @javacArgs 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host ("[" + $t.Svc + "] 编译失败：")
        $out | Select-Object -First 20 | ForEach-Object { Write-Host ("  " + $_) }
        throw 'javac failed'
    }
    Write-Host ("[" + $t.Svc + "] 编译通过")
    return $stage
}

function Invoke-PackJar([object]$t, [string]$stage) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $r = & jar uf $t.Jar -C $stage 'BOOT-INF/classes' 2>&1
        $ok = ($LASTEXITCODE -eq 0)
    }
    finally {
        $ErrorActionPreference = $prev
    }
    if ($ok) {
        Write-Host ("[" + $t.Svc + "] class 已注入 fat jar")
        return
    }
    Write-Host ("[" + $t.Svc + "] jar uf 不支持该 jar（EXT descriptor），改用 ZipArchive 重写")
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $fs = [System.IO.File]::Open($t.Jar, 'Open', 'ReadWrite')
    try {
        $zip = New-Object System.IO.Compression.ZipArchive($fs, [System.IO.Compression.ZipArchiveMode]::Update)
        $base = (Join-Path $stage 'BOOT-INF\classes').TrimEnd('\')
        Get-ChildItem $base -Recurse -File | ForEach-Object {
            $rel = 'BOOT-INF/classes/' + ($_.FullName.Substring($base.Length + 1) -replace '\\', '/')
            $old = $zip.GetEntry($rel)
            if ($old) { $old.Delete() }
            $e = $zip.CreateEntry($rel, [System.IO.Compression.CompressionLevel]::Optimal)
            $s = $e.Open()
            $bytes = [System.IO.File]::ReadAllBytes($_.FullName)
            $s.Write($bytes, 0, $bytes.Length)
            $s.Dispose()
        }
        $zip.Dispose()
    }
    finally {
        $fs.Dispose()
    }
    Write-Host ("[" + $t.Svc + "] class 已注入 fat jar（重写模式）")
}

function Invoke-Deploy([object]$t) {
    Write-Host ("[" + $t.Svc + "] 重建镜像并重启容器 ...")
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    Push-Location $Root
    try {
        $b = (& docker compose build $t.Svc 2>&1 | Out-String)
        ($b -split "`n" | Where-Object { $_.Trim() -ne '' } | Select-Object -Last 2) | ForEach-Object { Write-Output ("  " + $_.Trim()) }
        $u = (& docker compose up -d --no-deps $t.Svc 2>&1 | Out-String)
        ($u -split "`n" | Where-Object { $_.Trim() -ne '' } | Select-Object -Last 2) | ForEach-Object { Write-Output ("  " + $_.Trim()) }
    }
    finally {
        Pop-Location
        $ErrorActionPreference = $prev
    }
    $deadline = (Get-Date).AddSeconds(150)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 5
        $code = (& curl.exe -s -o NUL -m 5 -w "%{http_code}" $t.Health 2>$null)
        if ($code -and $code -ne '000') {
            Write-Host ("[" + $t.Svc + "] 服务已就绪（HTTP " + $code + "）")
            return
        }
    }
    Write-Output ("警告：" + $t.Container + " 150 秒内未就绪，请查看 docker logs")
}

function Invoke-Sync([object]$t) {
    if ($t.Static) {
        Write-Output ("[" + $t.Svc + "] 前端静态产物已更新，无需编译/重启；浏览器 Ctrl+F5 强刷后生效")
        return
    }
    $stage = Invoke-Compile $t
    Invoke-PackJar $t $stage
    if (-not $NoDeploy) { Invoke-Deploy $t }
}

$bugIds = @()
$idsGiven = -not [string]::IsNullOrWhiteSpace($Ids)
if ($idsGiven) {
    $bugIds = @($Ids -split '[,;\s]+' | Where-Object { $_ -match '^\d+$' } | ForEach-Object { [int]$_ })
}
if ($bugIds.Count -eq 0) { $bugIds = @($Bugs | ForEach-Object { $_.Id }) }

switch ($Action) {

    'List' { Show-Catalog }

    'Status' {
        Write-Output ''
        Write-Output '==================== 当前源码注入状态 ===================='
        foreach ($b in $Bugs) {
            $state = Get-TargetState $Targets[$b.Target] $b
            Write-Output ("  BUG-{0,2}  {1,-30}  {2,-8}  {3}" -f $b.Id, $b.Name, $state, $Targets[$b.Target].Svc)
        }
        Write-Output ''
        foreach ($k in $Targets.Keys) {
            $t = $Targets[$k]
            if ($t.Static) {
                $n = @(Get-ChildItem $t.Dist -Filter '*.bugbak' -File -Recurse).Count
                Write-Output ("  备份 " + $t.Svc + ": " + $(if ($n -gt 0) { $n.ToString() + ' 个 dist 文件有备份' } else { '不存在' }))
                continue
            }
            Write-Output ("  备份 " + $t.Svc + ": " + $(if (Test-Path ($t.Src + '.bugbak')) { '存在' } else { '不存在' }))
        }
        Write-Output ''
    }

    'Apply' {
        $changed = @{}
        foreach ($id in $bugIds) {
            $b = $Bugs | Where-Object { $_.Id -eq $id }
            if (-not $b) { Write-Output ("跳过 BUG-{0}：编号不存在" -f $id); continue }
            $t = $Targets[$b.Target]
            $src = Get-BugFile $t $b
            $bak = $src + '.bugbak'
            if (-not (Test-Path $bak)) { Copy-Item $src $bak -Force }
            $text = [System.IO.File]::ReadAllText($src, [System.Text.Encoding]::UTF8)
            $hit = $false
            $miss = $false
            foreach ($p in $b.Pairs) {
                if ($text.Contains($p.New)) { $hit = $true; continue }
                if (-not $text.Contains($p.Old)) { $miss = $true; continue }
                $text = $text.Replace($p.Old, $p.New)
                $hit = $true
            }
            if ($miss) { Write-Output ("跳过 BUG-{0}：源码中找不到目标片段（可能已被改动）" -f $id); continue }
            [System.IO.File]::WriteAllText($src, $text, $Utf8)
            $changed[$t.Key] = $t
            Write-Output ("已注入 BUG-{0}  {1}" -f $b.Id, $b.Name)
        }
        if ($changed.Count -eq 0) { Write-Output '没有需要注入的 bug'; break }
        Write-Output ''
        foreach ($k in $changed.Keys) { Invoke-Sync $changed[$k] }
        Write-Output ''
        Write-Output '下一步：跑 scripts\smoke.ps1 或直接在小程序上找问题；答案用 -Action List 查看'
    }

    'Revert' {
        $changed = @{}
        if ($idsGiven) {
            foreach ($id in $bugIds) {
                $b = $Bugs | Where-Object { $_.Id -eq $id }
                if (-not $b) { Write-Output ("跳过 BUG-{0}：编号不存在" -f $id); continue }
                $t = $Targets[$b.Target]
                $src = Get-BugFile $t $b
                $text = [System.IO.File]::ReadAllText($src, [System.Text.Encoding]::UTF8)
                $hit = $false
                $miss = $false
                foreach ($p in $b.Pairs) {
                    if ($text.Contains($p.Old)) { $hit = $true; continue }
                    if (-not $text.Contains($p.New)) { $miss = $true; continue }
                    $text = $text.Replace($p.New, $p.Old)
                    $hit = $true
                }
                if ($miss) { Write-Output ("跳过 BUG-{0}：源码中找不到已注入片段" -f $id); continue }
                [System.IO.File]::WriteAllText($src, $text, $Utf8)
                $changed[$t.Key] = $t
                Write-Output ("已回滚 BUG-{0}  {1}" -f $b.Id, $b.Name)
            }
            if ($changed.Count -eq 0) { Write-Output '没有需要回滚的 bug'; break }
            Write-Output ''
            foreach ($k in $changed.Keys) { Invoke-Sync $changed[$k] }
            Write-Output ''
            Write-Output '指定缺陷已回滚，其余注入点保持不变'
            break
        }
        foreach ($k in $Targets.Keys) {
            $t = $Targets[$k]
            if ($t.Static) {
                $baks = @(Get-ChildItem $t.Dist -Filter '*.bugbak' -File -Recurse)
                if ($baks.Count -eq 0) { continue }
                foreach ($bk in $baks) {
                    $dst = $bk.FullName.Substring(0, $bk.FullName.Length - 7)
                    Copy-Item $bk.FullName $dst -Force
                    Remove-Item $bk.FullName -Force
                    Write-Output ("[" + $t.Svc + "] 已还原 dist\" + $bk.Name.Replace('.bugbak', ''))
                }
                $changed[$t.Key] = $t
                continue
            }
            $bak = $t.Src + '.bugbak'
            if (-not (Test-Path $bak)) { continue }
            Copy-Item $bak $t.Src -Force
            Remove-Item $bak -Force
            $changed[$t.Key] = $t
            Write-Output ("[" + $t.Svc + "] 源码已还原，备份已删除")
        }
        if ($changed.Count -eq 0) { Write-Output '没有备份文件，源码未被本脚本修改过，无需还原'; break }
        foreach ($k in $changed.Keys) { Invoke-Sync $changed[$k] }
        Write-Output ''
        Write-Output '环境已回到干净基线'
    }
}
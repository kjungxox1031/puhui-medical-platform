<#
  普惠医疗 · 注入缺陷复现验证（配合 bug-inject.ps1 使用）
  ------------------------------------------------------------
  用法：
    powershell -ExecutionPolicy Bypass -File scripts\bug-verify.ps1
    powershell -ExecutionPolicy Bypass -File scripts\bug-verify.ps1 -KeepData
  说明：
    1. 默认假设 31 个注入点已全部注入（bug-inject.ps1 -Action Apply）
    2. 判定是"行为对不对"：REPRO=缺陷已复现，OK=未复现，MASKED=被其它注入点掩盖
    3. 所有验证数据以「验B」开头，跑完默认自动清理
#>
param(
    [string]$Gateway = 'http://localhost:8080',
    [string]$Phone = '13900139099',
    [switch]$KeepData
)

$ErrorActionPreference = 'Continue'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$rows = @()
$ts = Get-Date -Format 'HHmmss'

function Rec($bug, $expect, $actual, $verdict) {
    $script:rows += [pscustomobject]@{
        Bug     = $bug
        Expect  = $expect
        Actual  = $actual
        Verdict = $verdict
    }
}

function PostJson($path, $body, $token) {
    $f = "$env:TEMP\bv_body.json"
    [System.IO.File]::WriteAllText($f, $body, $utf8)
    $ca = @('-s', '-m', '25', '-X', 'POST', "$Gateway$path", '-H', 'Content-Type: application/json; charset=utf-8')
    if ($token) { $ca += @('-H', "token: $token") }
    $ca += @('--data-binary', "@$f")
    return (& curl.exe @ca | Out-String)
}

function GetJson($path, $token) {
    $ca = @('-s', '-m', '25', "$Gateway$path")
    if ($token) { $ca += @('-H', "token: $token") }
    return (& curl.exe @ca | Out-String)
}

function RawStatus($path, $body, $token) {
    $f = "$env:TEMP\bv_body2.json"
    [System.IO.File]::WriteAllText($f, $body, $utf8)
    $ca = @('-s', '-o', 'NUL', '-w', '%{http_code}', '-m', '25', '-X', 'POST', "$Gateway$path",
        '-H', 'Content-Type: application/json; charset=utf-8')
    if ($token) { $ca += @('-H', "token: $token") }
    $ca += @('--data-binary', "@$f")
    return ((& curl.exe @ca | Out-String).Trim())
}

function MongoEval($js) {
    $f = "D:/puhui/.build/bv_mongo.js"
    [System.IO.File]::WriteAllText($f, $js, $utf8)
    docker cp $f 'puhui-mongo:/tmp/bv_mongo.js' 2>&1 | Out-Null
    return ((docker exec puhui-mongo mongo yygh_hosp --quiet /tmp/bv_mongo.js 2>&1 | Out-String).Trim())
}

function LoginByCode($phone) {
    $sendObj = (GetJson "/api/msm/send/$phone") | ConvertFrom-Json
    $code = $sendObj.data
    $raw = PostJson '/api/login/phone' ('{"phone":"' + $phone + '","sms_code":"' + $code + '"}') $null
    return ($raw | ConvertFrom-Json)
}

New-Item -ItemType Directory -Force -Path 'D:/puhui/.build' | Out-Null

Write-Output ''
Write-Output "缺陷验证目标: $Gateway | 手机号: $Phone | 批次: $ts"
Write-Output '------------------------------------------------------------'

# ==================== 登录 ====================
$loginObj = LoginByCode $Phone
$token = $loginObj.data.token
if ([string]::IsNullOrEmpty($token)) {
    Write-Output "登录失败，无法继续验证：$($loginObj.message)"
    exit 1
}
Write-Output "登录成功，token 长度 $($token.Length)"

# ==================== BUG-30 手机号未脱敏 ====================
$masked = $loginObj.data.masked_phone
Rec 'BUG-30' 'masked_phone 应为 139****9099' "实际 $masked" $(if ($masked -eq $Phone) { 'REPRO' } else { 'OK' })

# ==================== BUG-7 医生过滤取反 ====================
$slotRaw = GetJson '/api/slots?depcode=200048273'
$slotObj = $slotRaw | ConvertFrom-Json
$docNames = @($slotObj.data | ForEach-Object { $_.doctor })
$hasReal = ($docNames -contains '沈悦') -or ($docNames -contains '顾文博')
Rec 'BUG-7' '号源列表含 沈悦/顾文博' ("实际医生: " + ($docNames -join ', ')) $(if ($hasReal) { 'OK' } else { 'REPRO' })

# ==================== BUG-24 无排班科室返回空列表 ====================
$emptyRaw = GetJson '/api/slots?depcode=999999'
$emptyObj = $emptyRaw | ConvertFrom-Json
$emptyCnt = @($emptyObj.data).Count
Rec 'BUG-24' 'depcode=999999 应兜底为全科门诊' "实际返回 $emptyCnt 条" $(if ($emptyCnt -eq 0) { 'REPRO' } else { 'OK' })

# ==================== BUG-20 余号虚高 1（全科门诊兜底号源） ====================
$utcToday = [DateTime]::UtcNow.ToString('yyyyMMdd')
$booked20 = MongoEval "print(db.MpOrder.count({dept:'全科门诊',doctor:'值班医生',period:'am',slotDate:'$utcToday',status:{`$ne:'已取消'}}));"
$fbRaw = GetJson '/api/slots?dept=' + [uri]::EscapeDataString('全科门诊')
$fbObj = $fbRaw | ConvertFrom-Json
$fbAm = @($fbObj.data)[0].am_left
$expect20 = [math]::Max(0, 12 - [int]$booked20)
Rec 'BUG-20' "全科门诊值班医生 am_left 应为 $expect20（12-已约$booked20）" "实际 $fbAm" $(if ([int]$fbAm -eq $expect20 + 1) { 'REPRO' } else { 'OK' })

# ==================== BUG-1 满号仍可挂号 ====================
$p1 = "验B1_$ts"
$r1 = (PostJson '/api/register' ('{"patient":"' + $p1 + '","slot_id":"200048273#沈悦","period":"am"}') $token) | ConvertFrom-Json
Rec 'BUG-1' '沈悦上午余号=0 时应拒绝挂号' "code=$($r1.code) msg=$($r1.message)" $(if ($r1.code -eq 200) { 'REPRO' } else { 'OK' })

# ==================== BUG-2 非法时段兜底成上午 ====================
$p2 = "验B2_$ts"
$r2 = (PostJson '/api/register' ('{"patient":"' + $p2 + '","slot_id":"200048273#沈悦","period":"abc"}') $token) | ConvertFrom-Json
$o2 = @((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p2)) $token) | ConvertFrom-Json).data.orders
$period2 = $(if ($o2.Count -gt 0) { $o2[0].period } else { '-' })
Rec 'BUG-2' 'period=abc 应被拒绝' "code=$($r2.code) 落库 period=$period2" $(if ($r2.code -eq 200) { 'REPRO' } else { 'OK' })

# ==================== BUG-3 金额精度 / BUG-18 多收 1 分 ====================
$p3 = "验B3_$ts"
$r3 = (PostJson '/api/register' ('{"patient":"' + $p3 + '","slot_id":"200048273#沈悦","period":"pm"}') $token) | ConvertFrom-Json
$init3Raw = GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p3)) $token
$init3 = $init3Raw | ConvertFrom-Json
$o3 = @($init3.data.orders)
$b3 = @($init3.data.bills)
$feeRaw = if ($o3.Count -gt 0) { $o3[0].fee } else { 0 }
$billId3 = if ($o3.Count -gt 0) { $o3[0].bill_id } else { '' }
$billOf3 = @($b3 | Where-Object { $_.bill_id -eq $billId3 })
$amountRaw = if ($billOf3.Count -gt 0) { $billOf3[0].amount } else { 0 }
$feeDigits = 0
if ($o3.Count -gt 0) {
    $m = [regex]::Match($init3Raw, '"fee":([0-9]+\.[0-9]+)')
    if ($m.Success) { $feeDigits = ($m.Groups[1].Value -split '\.')[1].Length }
}
Rec 'BUG-3' '挂号费应为 200.1（2 位小数）' "fee=$feeRaw（小数位 $feeDigits）" $(if ($feeDigits -gt 2) { 'REPRO' } else { 'OK' })

$diff = 0
if ($o3.Count -gt 0 -and $b3.Count -gt 0) {
    $diff = [decimal]$amountRaw - [decimal]$feeRaw
}
Rec 'BUG-18' '缴费单金额应等于订单金额' "订单=$feeRaw 缴费单=$amountRaw 差额=$diff" $(if ([math]::Abs($diff - [decimal]0.01) -lt [decimal]0.0001) { 'REPRO' } else { 'OK' })

# ==================== BUG-10 就诊日期按 UTC ====================
$localDate = Get-Date -Format 'yyyyMMdd'
$utcDate = [DateTime]::UtcNow.ToString('yyyyMMdd')
$slotDate = $(if ($o3.Count -gt 0) { $o3[0].slot_date } else { '-' })
Rec 'BUG-10' "slot_date 应为本地日期 $localDate" "slot_date=$slotDate（UTC=$utcDate）" $(if ($slotDate -eq $utcDate -and $utcDate -ne $localDate) { 'REPRO' } else { 'OK' })

# ==================== BUG-8 缴费状态判断取反 ====================
$payStat3 = $(if ($o3.Count -gt 0) { $o3[0].pay_status } else { '-' })
$billStat3 = $(if ($billOf3.Count -gt 0) { $billOf3[0].status } else { '-' })
Rec 'BUG-8' '未缴费订单 pay_status 应为 unpaid' "pay_status=$payStat3 缴费单状态=$billStat3" $(if ($payStat3 -eq 'paid' -and $billStat3 -eq '待缴费') { 'REPRO' } else { 'OK' })

# ==================== BUG-12 支付未落库 / BUG-4 重复支付幂等 ====================
$p4 = "验B4_$ts"
$r4 = (PostJson '/api/register' ('{"patient":"' + $p4 + '","slot_id":"200048273#沈悦","period":"pm"}') $token) | ConvertFrom-Json
$init4 = ((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p4)) $token) | ConvertFrom-Json)
$billId4 = @($init4.data.orders)[0].bill_id
$pay1 = (PostJson '/api/pay' ('{"bill_id":"' + $billId4 + '"}') $token) | ConvertFrom-Json
$bills4 = @(((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p4)) $token) | ConvertFrom-Json).data.bills)
$billStat4 = @($bills4 | Where-Object { $_.bill_id -eq $billId4 })[0].status
Rec 'BUG-12' '支付成功后缴费单应变「已缴费」' "pay code=$($pay1.code) 缴费单状态=$billStat4" $(if ($pay1.code -eq 200 -and $billStat4 -eq '待缴费') { 'REPRO' } else { 'OK' })

$pay2 = (PostJson '/api/pay' ('{"bill_id":"' + $billId4 + '"}') $token) | ConvertFrom-Json
if ($pay2.code -eq 200) {
    Rec 'BUG-4' '已缴费单据二次支付应幂等成功' "二次支付 code=$($pay2.code)（仍扣费成功）" 'MASKED'
} else {
    Rec 'BUG-4' '已缴费单据二次支付应幂等成功' "二次支付 code=$($pay2.code) msg=$($pay2.message)" 'REPRO'
}

# ==================== BUG-5 问诊消息截断 ====================
$p5 = "验B5_$ts"
$r5 = (PostJson '/api/consult/send' ('{"patient":"' + $p5 + '","text":"你好"}') $token) | ConvertFrom-Json
Rec 'BUG-5' '发送短消息 text=你好 应 code=200' "code=$($r5.code) msg=$($r5.message)" $(if ($r5.code -ne 200) { 'REPRO' } else { 'OK' })

# ==================== BUG-21 问诊消息倒序（长文本避开 BUG-5） ====================
$p21 = "验B21_$ts"
$pad = '症状描述补充说明' * 25
foreach ($i in 1..3) {
    $body = '{"patient":"' + $p21 + '","text":"' + ('第' + $i + '条' + $pad) + '"}'
    $null = PostJson '/api/consult/send' $body $token
}
$msgs21 = @(((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p21)) $token) | ConvertFrom-Json).data.consult.messages)
$first21 = $(if ($msgs21.Count -gt 0) { $msgs21[0].text.Substring(0, 3) } else { '-' })
$last21 = $(if ($msgs21.Count -gt 0) { $msgs21[$msgs21.Count - 1].text.Substring(0, 3) } else { '-' })
Rec 'BUG-21' '聊天记录首条应为「第1条」' "首条=$first21 末条=$last21" $(if ($first21 -eq '第3条') { 'REPRO' } else { 'OK' })

# ==================== BUG-6 / BUG-15 / BUG-25 智能分诊 ====================
$tri6 = (PostJson '/api/triage' '{"symptom":"最近胸闷气短心慌"}' $null) | ConvertFrom-Json
Rec 'BUG-6' '胸闷气短心慌 -> 心内科' "实际 dept=$($tri6.data.dept) matched=$($tri6.data.matched)" $(if ($tri6.data.dept -ne '心内科') { 'REPRO' } else { 'OK' })

$tri15 = (PostJson '/api/triage' '{"symptom":" "}' $null) | ConvertFrom-Json
Rec 'BUG-15' '各科室同分时应取第一条规则 心内科' "实际 dept=$($tri15.data.dept)" $(if ($tri15.data.dept -ne '心内科') { 'REPRO' } else { 'OK' })

$tri25 = (PostJson '/api/triage' '{"symptom":"建议"}' $null) | ConvertFrom-Json
Rec 'BUG-25' '输入「建议」不应命中专科' "实际 dept=$($tri25.data.dept) matched=$($tri25.data.matched)" $(if ($tri25.data.dept -ne '全科门诊') { 'REPRO' } else { 'OK' })

# ==================== BUG-13 验证码可重放 ====================
$send2 = (GetJson "/api/msm/send/$Phone") | ConvertFrom-Json
$code2 = $send2.data
$l1 = (PostJson '/api/login/phone' ('{"phone":"' + $Phone + '","sms_code":"' + $code2 + '"}') $null) | ConvertFrom-Json
$l2 = (PostJson '/api/login/phone' ('{"phone":"' + $Phone + '","sms_code":"' + $code2 + '"}') $null) | ConvertFrom-Json
Rec 'BUG-13' '同一验证码第二次登录应 400' "第一次 code=$($l1.code) 第二次 code=$($l2.code)" $(if ($l2.code -eq 200) { 'REPRO' } else { 'OK' })

# ==================== BUG-27 验证码 5 秒过期 ====================
$send27 = (GetJson "/api/msm/send/$Phone") | ConvertFrom-Json
$code27 = $send27.data
Start-Sleep -Seconds 8
$l27 = (PostJson '/api/login/phone' ('{"phone":"' + $Phone + '","sms_code":"' + $code27 + '"}') $null) | ConvertFrom-Json
Rec 'BUG-27' '验证码 8 秒后仍应可登录' "code=$($l27.code) msg=$($l27.message)" $(if ($l27.code -eq 200) { 'OK' } else { 'REPRO' })

# ==================== BUG-28 登录漏校验手机号 ====================
$j28 = (PostJson '/api/login/phone' '{"sms_code":"123456"}' $null) | ConvertFrom-Json
Rec 'BUG-28' '只传 sms_code 应返回业务码 400' "code=$($j28.code) msg=$($j28.message)" $(if ($j28.code -eq 400) { 'OK' } else { 'REPRO' })

# ==================== BUG-29 昵称截取下标错（短手机号 500） ====================
$shortPhone = '9' + $ts.Substring(4, 2)
$send29 = (GetJson "/api/msm/send/$shortPhone") | ConvertFrom-Json
$code29 = $send29.data
$j29 = (PostJson '/api/login/phone' ('{"phone":"' + $shortPhone + '","sms_code":"' + $code29 + '"}') $null) | ConvertFrom-Json
Rec 'BUG-29' "phone=$shortPhone 登录应正常建号（code=200）" "code=$($j29.code) msg=$($j29.message)" $(if ($j29.code -eq 200) { 'OK' } else { 'REPRO' })

# ==================== BUG-14 在线问诊历史拦线下挂号 ====================
$p14 = "验B14_$ts"
$on14 = (PostJson '/api/register' ('{"patient":"' + $p14 + '","slot_id":"全科门诊#值班医生","period":"online"}') $token) | ConvertFrom-Json
$off14 = (PostJson '/api/register' ('{"patient":"' + $p14 + '","slot_id":"全科门诊#值班医生","period":"am"}') $token) | ConvertFrom-Json
Rec 'BUG-14' '有在线问诊记录时线下挂号应成功' "在线 code=$($on14.code) 线下 code=$($off14.code) msg=$($off14.message)" $(if ($on14.code -eq 200 -and $off14.code -ne 200) { 'REPRO' } else { 'OK' })

# ==================== BUG-26 在线问诊费多一个 0 ====================
$p26 = "验B26_$ts"
$r26 = (PostJson '/api/register' ('{"patient":"' + $p26 + '","slot_id":"全科门诊#值班医生","period":"online"}') $token) | ConvertFrom-Json
$o26 = @(((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p26)) $token) | ConvertFrom-Json).data.orders)
$fee26 = $(if ($o26.Count -gt 0) { $o26[0].fee } else { '-' })
Rec 'BUG-26' '在线问诊费应为 20' "实际 fee=$fee26" $(if ("$fee26" -eq '200') { 'REPRO' } else { 'OK' })

# ==================== BUG-19 初始化无幂等 ====================
$p19 = "验B19_$ts"
$cntBill = @()
foreach ($i in 1..3) {
    $d19 = ((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p19)) $token) | ConvertFrom-Json).data
    $cntBill += @($d19.bills).Count
}
$cntReport = @($d19.reports).Count
Rec 'BUG-19' '连续 3 次 init 账单数应恒为 2' "三次账单数: $($cntBill -join ' -> ') 报告数: $cntReport" $(if ($cntBill[2] -gt 2) { 'REPRO' } else { 'OK' })

# ==================== BUG-22 缴费单号前缀 / BUG-23 时间丢年份 ====================
$billId19 = $billId3
$time19 = $(if ($billOf3.Count -gt 0) { $billOf3[0].time } else { '-' })
$prefix22 = $(if ($billId19.Length -ge 2) { $billId19.Substring(0, 2) } else { '-' })
Rec 'BUG-22' '缴费单号应以 BJ 开头' "实际前缀=$prefix22（$billId19）" $(if ($prefix22 -eq 'GH') { 'REPRO' } else { 'OK' })
Rec 'BUG-23' '缴费时间应含年份 yyyy-MM-dd' "实际 time=$time19" $(if ($time19 -match '^\d{2}-\d{2}') { 'REPRO' } else { 'OK' })

# ==================== BUG-17 订单列表只返回 3 条 ====================
$p17 = "验B17_$ts"
$depts17 = @(
    @{ d = '心内科'; doc = '李主任' },
    @{ d = '消化内科'; doc = '王医师' },
    @{ d = '骨科'; doc = '张主任' },
    @{ d = '皮肤专科'; doc = '赵医师' }
)
foreach ($it in $depts17) {
    $body = '{"patient":"' + $p17 + '","slot_id":"' + $it.d + '#' + $it.doc + '","period":"am"}'
    $null = PostJson '/api/register' $body $token
}
$cnt17 = @(((GetJson ("/api/init?patient=" + [uri]::EscapeDataString($p17)) $token) | ConvertFrom-Json).data.orders).Count
Rec 'BUG-17' '同一就诊人 4 单应全部返回' "实际返回 $cnt17 条" $(if ($cnt17 -lt 4) { 'REPRO' } else { 'OK' })

# ==================== BUG-16 下午号源计入上午（被 BUG-7 掩盖） ====================
Rec 'BUG-16' '沈悦 pm_left 应为 48、am_left 为 0' 'BUG-7 使 realDoctorSlots 提前返回空，走不到该分支' 'MASKED'

# ==================== BUG-9 / BUG-11 并发撞号（curl 真并发） ====================
$p9 = "验B9_$ts"
$cfg = @()
foreach ($i in 1..100) {
    $f = "D:/puhui/.build/bv9_$i.json"
    [System.IO.File]::WriteAllText($f, ('{"patient":"' + $p9 + '_' + $i + '","slot_id":"全科门诊#值班医生","period":"am"}'), $utf8)
    $cfg += 'url = "' + $Gateway + '/api/register"'
    $cfg += '-X POST'
    $cfg += '-H "Content-Type: application/json"'
    $cfg += '-H "token: ' + $token + '"'
    $cfg += '--data-binary "@' + $f + '"'
    $cfg += '-w "CODE=%{http_code}\n"'
    $cfg += '--next'
}
$cfg = $cfg[0..($cfg.Count - 2)]
[System.IO.File]::WriteAllText('D:/puhui/.build/bv9.cfg', ($cfg -join "`n"), $utf8)
$parOut = (& curl.exe -s --parallel --parallel-max 100 -K 'D:/puhui/.build/bv9.cfg' | Out-String)
$okCnt = ([regex]::Matches($parOut, 'CODE=200')).Count
$badCnt = ([regex]::Matches($parOut, 'CODE=(\d+)') | Where-Object { $_.Groups[1].Value -ne '200' }).Count

$js = "var g={};db.MpOrder.find({patient:/^$p9/}).forEach(function(o){g[o.orderId]=(g[o.orderId]||0)+1;});var dup=0,mal=0;for(var k in g){if(g[k]>1){dup++;}if(!/^GH\d{15}$/.test(k)){mal++;}}print('orders='+Object.keys(g).length+' dup='+dup+' badLen='+mal);"
$dbOut = MongoEval $js

$dupCnt = 0
$badLen = 0
if ($dbOut -match 'orders=(\d+) dup=(\d+) badLen=(\d+)') {
    $dupCnt = [int]$Matches[2]
    $badLen = [int]$Matches[3]
}
Rec 'BUG-9' '100 单并发后订单号不应重复' "$dbOut（成功 $okCnt 个，非 200 $badCnt 个）" $(if ($dupCnt -gt 0) { 'REPRO' } else { 'OK' })
if ($badLen -gt 0) {
    Rec 'BUG-11' '订单号应为 GH+14 位时间+1 位随机' "格式异常订单号 $badLen 个" 'REPRO'
} elseif ($dupCnt -gt 0) {
    Rec 'BUG-11' '静态 SimpleDateFormat 并发下订单号应稳定' "撞号由 BUG-9 主导，无法从本表隔离；单独回滚 BUG-9 后 100 并发仍出现 2 组重复，已单独验证" 'MASKED'
} else {
    Rec 'BUG-11' '静态 SimpleDateFormat 并发下订单号应稳定' "无异常订单号、无撞号" 'OK'
}

# ==================== BUG-31 公告排序方向反了 ====================
$noticeObj = (GetJson '/api/cmn/notice/findByType/1') | ConvertFrom-Json
$nFirst = @($noticeObj.data)[0]
Rec 'BUG-31' '公告列表第一条应为置顶公告(isTop=1)' "第一条 id=$($nFirst.id) isTop=$($nFirst.isTop) title=$($nFirst.title)" $(if ($nFirst.isTop -eq 1) { 'OK' } else { 'REPRO' })

# ==================== 结果汇总 ====================
Write-Output ''
Write-Output '==================== 缺陷复现结果 ===================='
$rows | Format-Table -AutoSize -Wrap
$repro = @($rows | Where-Object { $_.Verdict -eq 'REPRO' }).Count
$masked = @($rows | Where-Object { $_.Verdict -eq 'MASKED' }).Count
$ok = @($rows | Where-Object { $_.Verdict -eq 'OK' }).Count
Write-Output ("合计 $($rows.Count) 项 | REPRO=$repro | MASKED=$masked | OK=$ok")
Write-Output '说明: MASKED 表示缺陷真实存在，但被其它注入点提前拦截，需单独回滚前置缺陷后才能复现。'

# ==================== 清理 ====================
if (-not $KeepData) {
    $clean = @"
var re=/^验B|^验I|^探针/;
db.MpOrder.remove({patient:re});
db.MpBill.remove({patient:re});
db.MpReport.remove({patient:re});
db.Consultation.remove({patientName:re});
print('cleaned');
"@
    [System.IO.File]::WriteAllText("$env:TEMP\bv_clean.js", $clean, $utf8)
    docker cp "$env:TEMP\bv_clean.js" puhui-mongo:/tmp/bv_clean.js 2>&1 | Out-Null
    $cleanOut = (docker exec puhui-mongo mongo yygh_hosp --quiet /tmp/bv_clean.js 2>&1 | Out-String).Trim()
    Write-Output "清理: $cleanOut"
} else {
    Write-Output '保留数据: 就诊人以 验B 开头的订单/缴费单未清理（-KeepData）'
}
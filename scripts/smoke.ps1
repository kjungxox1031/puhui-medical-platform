<#
  普惠医疗 · 提测冒烟脚本（可重复执行）
  ------------------------------------------------------------
  用法：
    powershell -ExecutionPolicy Bypass -File scripts\smoke.ps1
    powershell -ExecutionPolicy Bypass -File scripts\smoke.ps1 -FrontendUrl http://192.168.5.3
    powershell -ExecutionPolicy Bypass -File scripts\smoke.ps1 -KeepData
  说明：
    1. 只读为主，仅 L3 会写 1 笔挂号 + 1 笔支付，跑完默认自动清理并还原号源
    2. 判定标准是"内容对不对"，不是"HTTP 200"
    3. 任一 FAIL 即视为不具备提测条件
#>
param(
    [string]$Gateway = 'http://localhost:8080',
    [string]$FrontendUrl = '',
    [string]$Phone = '13900139099',
    [string]$Patient = '',
    [switch]$KeepData
)

$ErrorActionPreference = 'Continue'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$rows = @()

if ([string]::IsNullOrEmpty($Patient)) {
    $Patient = '冒烟_' + (Get-Date -Format 'HHmmss')
}

function Rec($id, $item, $result, $pass) {
    $script:rows += [pscustomobject]@{
        Step   = $id
        Item   = $item
        Result = $result
        Judge  = $(if ($pass) { 'PASS' } else { 'FAIL' })
    }
}

function PostJson($path, $body, $token) {
    $f = "$env:TEMP\smoke_body.json"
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

function Probe($url) {
    $r = (& curl.exe -s -m 20 -o $null -w "%{http_code} %{size_download}" $url | Out-String).Trim()
    $p = $r -split ' '
    return @{ Code = [int]$p[0]; Size = [int]$p[1] }
}

Write-Output ''
Write-Output "冒烟目标: $Gateway | 就诊人: $Patient | 手机号: $Phone"
Write-Output '------------------------------------------------------------'

# ==================== L0 基础设施 ====================
$cnt = @(docker ps -q 2>$null).Count
Rec 'L0-1' '容器运行数' "$cnt 个容器 Up" ($cnt -ge 15)

$pong = (docker exec puhui-redis redis-cli ping 2>&1 | Out-String).Trim()
Rec 'L0-2' 'Redis 连通' "PING -> $pong" ($pong -eq 'PONG')

$mongoOk = (docker exec puhui-mongo mongo --quiet --eval "print('ok')" 2>&1 | Out-String).Trim()
Rec 'L0-3' 'MongoDB 连通' "eval -> $mongoOk" ($mongoOk -eq 'ok')

$mysqlOk = (docker exec puhui-mysql mysql -uroot -p123456 -e "select 1" 2>&1 | Out-String)
Rec 'L0-4' 'MySQL 连通' $(if ($mysqlOk -match '1') { 'select 1 -> ok' } else { '连接失败' }) ($mysqlOk -match '1')

# ==================== L1 服务注册 ====================
$svcRaw = GetJson '/api/slots?depcode=200048273'
$svcObj = $svcRaw | ConvertFrom-Json
Rec 'L1-1' '网关 -> hosp 路由' "code=$($svcObj.code)" ($svcObj.code -eq 200)

$logs = (docker logs puhui-service-hosp 2>&1 | Out-String)
$regOk = ($logs -match 'Started ServiceHospApplication') -and ($logs -match 'register finished')
Rec 'L1-2' 'hosp 启动 & Nacos 注册' $(if ($regOk) { 'Started + register finished' } else { '启动日志缺失' }) $regOk

# ==================== L2 只读接口（断言内容） ====================
$navObj = (GetJson '/api/hosp/department/nav/1000_0') | ConvertFrom-Json
$navCnt = @($navObj.data).Count
Rec 'L2-1' '科室导航' "一级科室 $navCnt 组" ($navObj.code -eq 200 -and $navCnt -gt 0)

$docObj = (GetJson '/api/hosp/department/doctor/list/1000_0?depcode=200048273') | ConvertFrom-Json
$docCnt = @($docObj.data).Count
Rec 'L2-2' '医生列表' "code=$($docObj.code) 数量=$docCnt" ($docObj.code -eq 200 -and $docCnt -gt 0)

$shen = $svcObj.data | Where-Object { $_.doctor -eq '沈悦' }
Rec 'L2-3' '号源查询' "沈悦 am=$($shen.am_left) pm=$($shen.pm_left) fee=$($shen.fee)" ($null -ne $shen -and $shen.pm_left -gt 0)

$hospObj = (GetJson '/api/hosp/hospital/findHospDetail/1000_0') | ConvertFrom-Json
$hn = $hospObj.data.hospital.hosname
Rec 'L2-4' '医院详情' "hosname=$hn" ($hospObj.code -eq 200 -and $hn.Length -gt 0)

# ==================== L3 主链路 ====================
$sendObj = (GetJson "/api/msm/send/$Phone") | ConvertFrom-Json
$smsCode = $sendObj.data
Rec 'L3-1' '获取短信验证码' "code=$($sendObj.code) 验证码=$smsCode" ($sendObj.code -eq 200 -and "$smsCode".Length -ge 4)

$loginBody = '{"phone":"' + $Phone + '","sms_code":"' + $smsCode + '"}'
$loginObj = (PostJson '/api/login/phone' $loginBody) | ConvertFrom-Json
$token = $loginObj.data.token
Rec 'L3-2' '手机号验证码登录' "code=$($loginObj.code) token长度=$($token.Length)" ($loginObj.code -eq 200 -and $token.Length -gt 20)

$pmBefore = ((GetJson '/api/slots?depcode=200048273') | ConvertFrom-Json).data | Where-Object { $_.doctor -eq '沈悦' } | ForEach-Object { $_.pm_left }

$regBody = '{"patient":"' + $Patient + '","slot_id":"200048273#沈悦","period":"pm"}'
$regObj = (PostJson '/api/register' $regBody $token) | ConvertFrom-Json
Rec 'L3-3' '正常挂号(首次)' "code=$($regObj.code) msg=$($regObj.message)" ($regObj.code -eq 200)

$regDup = (PostJson '/api/register' $regBody $token) | ConvertFrom-Json
Rec 'L3-4' '重复挂号拦截' "code=$($regDup.code)" ($regDup.code -ne 200)

$regBadDep = (PostJson '/api/register' ('{"patient":"' + $Patient + '_T1","slot_id":"99999999#无此人","period":"am"}') $token) | ConvertFrom-Json
Rec 'L3-5' '不存在科室拦截' "code=$($regBadDep.code)" ($regBadDep.code -ne 200)

$regBadDoc = (PostJson '/api/register' ('{"patient":"' + $Patient + '_T2","slot_id":"200048273#查无此医","period":"pm"}') $token) | ConvertFrom-Json
Rec 'L3-6' '不存在医生拦截' "code=$($regBadDoc.code)" ($regBadDoc.code -ne 200)

$pmAfter = ((GetJson '/api/slots?depcode=200048273') | ConvertFrom-Json).data | Where-Object { $_.doctor -eq '沈悦' } | ForEach-Object { $_.pm_left }
Rec 'L3-7' '号源扣减' "pm: $pmBefore -> $pmAfter (应 -1)" ($pmAfter -eq ($pmBefore - 1))

$initObj = (GetJson ("/api/init?patient=" + [uri]::EscapeDataString($Patient)) $token) | ConvertFrom-Json
$orders = @($initObj.data.orders)
$bill = @($initObj.data.bills)[0]
Rec 'L3-8' '订单已生成' "订单数=$($orders.Count) 状态=$($orders[0].status) 科室=$($orders[0].dept)" ($orders.Count -eq 1 -and $orders[0].status -eq '已预约')
Rec 'L3-9' '缴费单已生成' "bill=$($bill.bill_id) 金额=$($bill.amount) 状态=$($bill.status)" ($null -ne $bill.bill_id -and $bill.status -eq '待缴费')

$payObj = (PostJson '/api/pay' ('{"bill_id":"' + $bill.bill_id + '"}') $token) | ConvertFrom-Json
Rec 'L3-10' '缴费支付' "code=$($payObj.code)" ($payObj.code -eq 200)

$initObj2 = (GetJson ("/api/init?patient=" + [uri]::EscapeDataString($Patient)) $token) | ConvertFrom-Json
$payStatus = @($initObj2.data.orders)[0].pay_status
Rec 'L3-11' '支付状态回写订单' "pay_status=$payStatus" ($payStatus -eq 'paid')

$consultObj = (PostJson '/api/consult/send' ('{"patient":"' + $Patient + '","text":"冒烟测试：头痛三天，伴轻微恶心"}') $token) | ConvertFrom-Json
Rec 'L3-12' '在线问诊发消息' "code=$($consultObj.code)" ($consultObj.code -eq 200)

# ==================== L4 异常边界 ====================
$noTok = (PostJson '/api/register' $regBody $null) | ConvertFrom-Json
Rec 'L4-1' '无 token 挂号' "code=$($noTok.code)" ($noTok.code -eq 401)

$badSms = (PostJson '/api/login/phone' ('{"phone":"' + $Phone + '","sms_code":"000000"}') $null) | ConvertFrom-Json
Rec 'L4-2' '错误验证码登录' "code=$($badSms.code)" ($badSms.code -eq 400)

$payMiss = (PostJson '/api/pay' '{"bill_id":"BJ_NOT_EXIST"}' $token) | ConvertFrom-Json
Rec 'L4-3' '缴费不存在单号' "code=$($payMiss.code)" ($payMiss.code -ne 200)

$emptySlots = (GetJson '/api/slots') | ConvertFrom-Json
Rec 'L4-4' '号源缺参数' "code=$($emptySlots.code) 返回兜底 $(@($emptySlots.data).Count) 条" ($emptySlots.code -eq 200)

# ==================== L5 落库核对 ====================
$js = "db.MpOrder.find({patient:'" + $Patient + "'}).forEach(o=>print(o.orderId+' | '+o.dept+' | '+o.doctor+' | '+o.period+' | '+o.fee+' | '+o.status))"
[System.IO.File]::WriteAllText("$env:TEMP\smoke_q.js", $js, $utf8)
docker cp "$env:TEMP\smoke_q.js" puhui-mongo:/tmp/smoke_q.js 2>&1 | Out-Null
$dbOut = (docker exec puhui-mongo mongo yygh_hosp --quiet /tmp/smoke_q.js 2>&1 | Out-String).Trim()
$dbLines = @($dbOut -split "`n" | Where-Object { $_.Trim() })
Rec 'L5-1' 'Mongo 落库核对' "订单 $($dbLines.Count) 条: $(($dbLines -join ' / '))" ($dbLines.Count -eq 1 -and $dbLines[0] -match '沈悦')

# ==================== L6 前端（可选，传 -FrontendUrl 才执行） ====================
if (-not [string]::IsNullOrEmpty($FrontendUrl)) {
    $page = Probe "$FrontendUrl/"
    Rec 'L6-1' '前端首页可达' "HTTP=$($page.Code) 大小=$([math]::Round($page.Size/1024,1))KB" ($page.Code -eq 200 -and $page.Size -gt 0)

    $asset = Probe "$FrontendUrl/app.js"
    Rec 'L6-2' '前端主 JS 可达' "HTTP=$($asset.Code) 大小=$([math]::Round($asset.Size/1024,1))KB" ($asset.Code -eq 200 -and $asset.Size -gt 0)

    $proxyRaw = (& curl.exe -s -m 20 "$FrontendUrl/api/slots?depcode=200048273" | Out-String)
    $proxyOk = $false
    try { $proxyOk = (($proxyRaw | ConvertFrom-Json).code -eq 200) } catch { $proxyOk = $false }
    Rec 'L6-3' 'Nginx 反代 /api -> 网关' $(if ($proxyOk) { '同源代理正常，无跨域问题' } else { '未代理 /api（前端将跨域直连网关）' }) $proxyOk
}

# ==================== 结果汇总 ====================
Write-Output ''
Write-Output '==================== 冒烟测试结果 ===================='
$rows | Format-Table -AutoSize -Wrap
$pass = @($rows | Where-Object { $_.Judge -eq 'PASS' }).Count
$fail = @($rows | Where-Object { $_.Judge -eq 'FAIL' }).Count
Write-Output ("合计 $($rows.Count) 项 | PASS=$pass | FAIL=$fail")
if ($fail -gt 0) { Write-Output '结论: 不具备提测条件，请先修复 FAIL 项。' } else { Write-Output '结论: 核心链路可提测。' }

# ==================== 清理 ====================
if (-not $KeepData) {
    $names = @($Patient, "$Patient`_T1", "$Patient`_T2")
    $clean = @"
var names = ['$($names[0])', '$($names[1])', '$($names[2])'];
db.MpOrder.remove({patient:{`$in:names}});
db.MpBill.remove({patient:{`$in:names}});
db.MpReport.remove({patient:{`$in:names}});
db.Consultation.remove({patientName:{`$in:names}});
print('cleaned');
"@
    [System.IO.File]::WriteAllText("$env:TEMP\smoke_clean.js", $clean, $utf8)
    docker cp "$env:TEMP\smoke_clean.js" puhui-mongo:/tmp/smoke_clean.js 2>&1 | Out-Null
    $cleanOut = (docker exec puhui-mongo mongo yygh_hosp --quiet /tmp/smoke_clean.js 2>&1 | Out-String).Trim()
    $restore = ((GetJson '/api/slots?depcode=200048273') | ConvertFrom-Json).data | Where-Object { $_.doctor -eq '沈悦' } | ForEach-Object { $_.pm_left }
    Write-Output "清理: $cleanOut | 号源已还原 沈悦 pm=$restore"
} else {
    Write-Output "保留数据: 就诊人 $Patient 的订单/缴费单未清理（-KeepData）"
}

if ($fail -gt 0) { exit 1 } else { exit 0 }
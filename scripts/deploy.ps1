<#
  普惠医疗 · 部署脚本（按 commit sha 拉取镜像并重启）
  ------------------------------------------------------------
  用法：
    powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d
    powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag latest
    powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d -SkipSmoke
    powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag a1b2c3d -DryRun
  说明：
    1. 只做"拉镜像 + 重启 + 冒烟"，不在本机编译，编译由 CI 负责
    2. -Tag 建议使用 commit sha，回滚时换回上一个 sha 即可
    3. GHCR 私有镜像需先 docker login；可设环境变量 GHCR_TOKEN 自动登录
#>
param(
    [Parameter(Mandatory = $true)][string]$Tag,
    [string]$Registry = 'ghcr.io/kjungxox1031/puhui-medical-platform',
    [string]$ComposeFile = 'docker-compose.ci.yml',
    [int]$WaitSeconds = 300,
    [switch]$SkipSmoke,
    [switch]$DryRun
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function Step($msg) { Write-Output "==> $msg" }

Step "目标版本: $Tag | 镜像前缀: $Registry"

$compose = if (Get-Command docker-compose -ErrorAction SilentlyContinue) { 'docker-compose' } else { 'docker compose' }
Step "Compose 命令: $compose"

if (-not $env:COMPOSE_PROJECT_NAME) { $env:COMPOSE_PROJECT_NAME = 'puhui' }
Step "Compose 项目名: $env:COMPOSE_PROJECT_NAME（与本地 docker-compose.yml 保持一致，避免容器名冲突）"

$nets = @(docker network ls --format '{{.Name}}')
if ($nets -notcontains 'puhui-net') {
    Step '创建 docker 网络 puhui-net'
    docker network create puhui-net 2>&1 | Out-Null
}

Step '检查基础设施容器（MySQL/Redis/Mongo/RabbitMQ/Nacos）'
$infra = @('puhui-mysql', 'puhui-redis', 'puhui-mongo', 'puhui-rabbitmq', 'puhui-nacos')
$needStart = @()
foreach ($n in $infra) {
    $running = (docker inspect -f '{{.State.Running}}' $n 2>$null)
    if ($running -ne 'true') {
        if ((docker inspect -f '{{.Name}}' $n 2>$null)) { $needStart += $n }
        else { Write-Output "缺少基础设施容器 $n，请先按 README 初始化基础设施"; exit 1 }
    }
}
if ($needStart.Count -gt 0) {
    Step "启动未运行的基础设施：$($needStart -join ', ')"
    docker start $needStart 2>&1 | Out-String | Write-Output
    $deadlineInfra = (Get-Date).AddSeconds(180)
    do {
        $stillDown = @($needStart | Where-Object { (docker inspect -f '{{.State.Running}}' $_) -ne 'true' })
        if ($stillDown.Count -eq 0) { break }
        Start-Sleep -Seconds 5
    } while ((Get-Date) -lt $deadlineInfra)
    if ($stillDown.Count -gt 0) {
        Write-Output "基础设施启动失败：$($stillDown -join ', ')，已中止部署"
        exit 1
    }
    Start-Sleep -Seconds 5
    Step '等待基础设施就绪（Nacos 可响应、MySQL 可连接）'
    $infraDeadline = (Get-Date).AddSeconds(180)
    $infraReady = $false
    while ((Get-Date) -lt $infraDeadline) {
        $nacosOk = $false
        try {
            $resp = Invoke-WebRequest -Uri 'http://localhost:8848/nacos/v1/ns/service/list?pageNo=1&pageSize=1' -UseBasicParsing -TimeoutSec 5
            $nacosOk = ($resp.StatusCode -eq 200)
        } catch { }
        $mysqlOk = ((docker exec puhui-mysql mysql -uroot -p123456 -e "select 1" 2>&1 | Out-String) -match '1')
        if ($nacosOk -and $mysqlOk) { $infraReady = $true; break }
        Start-Sleep -Seconds 5
    }
    if (-not $infraReady) {
        Write-Output '基础设施未在预期时间内就绪（Nacos/MySQL），已中止部署'
        exit 1
    }
    Step '基础设施已就绪'
}

if ($env:GHCR_TOKEN) {
    Step '登录 GHCR'
    $env:GHCR_TOKEN | docker login ghcr.io -u $env:GITHUB_ACTOR --password-stdin
}

$env:REGISTRY = $Registry
$env:TAG = $Tag

if ($DryRun) {
    Step 'DryRun：仅校验编排文件'
    Invoke-Expression "$compose -f $ComposeFile config --quiet"
    Write-Output '编排文件校验通过（未实际部署）'
    exit 0
}

Step '拉取镜像'
Invoke-Expression "$compose -f $ComposeFile pull"
if ($LASTEXITCODE -ne 0) {
    Write-Output '镜像拉取失败，已中止部署（现有容器未受影响）'
    Write-Output '排查：确认已 docker login ghcr.io，或镜像 tag 是否存在'
    exit 1
}

Step '重启服务'
Invoke-Expression "$compose -f $ComposeFile up -d"
if ($LASTEXITCODE -ne 0) {
    Write-Output '服务启动失败，可回滚到上一个版本：powershell -File scripts\deploy.ps1 -Tag <上一个 sha>'
    exit 1
}

Step "等待服务就绪（最长 ${WaitSeconds}s，以启动日志与 Nacos 注册为准）"
$services = @(
    'puhui-service-gateway', 'puhui-service-user', 'puhui-service-hosp', 'puhui-service-cmn',
    'puhui-service-msm', 'puhui-service-oss', 'puhui-service-order', 'puhui-service-task',
    'puhui-service-statistics', 'puhui-hospital-side'
)
$deadline = (Get-Date).AddSeconds($WaitSeconds)
$pending = @{}
while ((Get-Date) -lt $deadline) {
    $pending = @{}
    foreach ($n in $services) {
        $logs = (docker logs --tail 400 $n 2>&1 | Out-String)
        if ($logs -notmatch 'Started ') { $pending[$n] = '未打印 Started'; continue }
        if ($n -ne 'puhui-hospital-side' -and $logs -notmatch 'register finished') {
            $pending[$n] = '未完成 Nacos 注册'
        }
    }
    if ($pending.Count -eq 0) { break }
    Start-Sleep -Seconds 5
}

if ($pending.Count -gt 0) {
    Write-Output '以下服务未在预期时间内就绪：'
    $pending.GetEnumerator() | ForEach-Object { Write-Output ("  - {0}：{1}" -f $_.Key, $_.Value) }
    foreach ($n in $pending.Keys) { docker logs --tail 40 $n 2>&1 | Out-String }
    Write-Output '可回滚到上一个版本：powershell -File scripts\deploy.ps1 -Tag <上一个 sha>'
    exit 1
}
Step '全部服务已就绪（启动完成并完成注册）'

if (-not $SkipSmoke) {
    Step '执行冒烟'
    & powershell -ExecutionPolicy Bypass -File "$root\scripts\smoke.ps1"
    if ($LASTEXITCODE -ne 0) {
        Write-Output "冒烟失败，可回滚：powershell -File scripts\deploy.ps1 -Tag <上一个 sha>"
        exit 1
    }
}

Step '当前容器状态'
docker ps --filter 'name=puhui-' --format '{{.Names}}\t{{.Status}}\t{{.Image}}' | Out-String

Write-Output "部署完成：$Tag"
Write-Output "回滚命令：powershell -ExecutionPolicy Bypass -File scripts\deploy.ps1 -Tag <上一个 sha>"
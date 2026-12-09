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
    [int]$WaitSeconds = 90,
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
Invoke-Expression "$compose -f $ComposeFile up -d --remove-orphans"
if ($LASTEXITCODE -ne 0) {
    Write-Output '服务启动失败，可回滚到上一个版本：powershell -File scripts\deploy.ps1 -Tag <上一个 sha>'
    exit 1
}

Step "等待网关就绪（最长 ${WaitSeconds}s）"
$deadline = (Get-Date).AddSeconds($WaitSeconds)
$ready = $false
while ((Get-Date) -lt $deadline) {
    $code = (& curl.exe -s -m 5 -o $null -w "%{http_code}" 'http://localhost:8080/swagger-ui.html' | Out-String).Trim()
    if ($code -eq '200') { $ready = $true; break }
    Start-Sleep -Seconds 3
}

if (-not $ready) {
    Write-Output '网关未在预期时间内就绪，输出最近日志：'
    docker logs --tail 60 puhui-service-gateway 2>&1 | Out-String
    exit 1
}
Step '网关已就绪'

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
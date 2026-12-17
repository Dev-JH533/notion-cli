# notion-cli 실행기. 루트의 run.bat이 이 스크립트를 부른다.
#   run.bat      메뉴에서 번호를 골라 실행
#   run.bat 1    환경설정 점검
#   run.bat 2    백엔드, 프런트엔드 빌드 후 실행
#   run.bat 3    백엔드, 프런트엔드 종료 (포트 반납)
#   run.bat 4    최근 로그 보기 (logs\backend.log, logs\frontend.log)
# Windows PowerShell 5.1에서 돌아야 한다. 한글이 깨지지 않게 UTF-8(BOM)으로 저장한다.
# 토큰 값은 화면에 출력하지 않는다.
param([string]$Action = '')

$Root = Split-Path -Parent $PSScriptRoot
$BackendPort = 8080
$FrontendPort = 3000
$FrontendUrl = "http://localhost:$FrontendPort"
$MinJava = 21
# Nuxt 4.7의 engines 범위(^22.22.3 || ^24.15.0 || >=26)를 따른다. 23, 25 같은 홀수 버전은 범위 밖이다.
$NodeRequirement = '22.22.3 이상(22), 24.15.0 이상(24), 26 이상'
$WaitSeconds = 120
# 2번으로 실행한 프로세스의 명령줄에 넣는 표식. 3번은 이 표식이 있는 프로세스만 종료한다.
$RoleMark = 'NOTION_CLI_ROLE'
# 백그라운드 실행의 출력 파일 위치. git에 올리지 않는다.
$LogDir = Join-Path $Root 'logs'

$script:ErrCount = 0
$script:WarnCount = 0
$script:Interactive = $false

function Write-Ok([string]$Message) { Write-Host "    [OK]   $Message" -ForegroundColor Green }
function Write-Note([string]$Message) { Write-Host "    [안내] $Message" -ForegroundColor Cyan }
function Write-Warn([string]$Message) { $script:WarnCount++; Write-Host "    [경고] $Message" -ForegroundColor Yellow }
function Write-Fail([string]$Message) { $script:ErrCount++; Write-Host "    [실패] $Message" -ForegroundColor Red }

function Confirm-Yes([string]$Question) {
  if (-not $script:Interactive) { return $false }
  $answer = Read-Host "  $Question [Y/N]"
  return $answer -match '^[Yy]'
}

# 포트를 열고 기다리는 프로세스 ID. 없으면 $null.
function Get-PortOwner([int]$Port) {
  $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($conn) { return [int]$conn.OwningProcess }
  return $null
}

function Get-ProcName([int]$ProcessId) {
  $p = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
  if ($p) { return "$($p.ProcessName).exe" }
  return '알 수 없음'
}

# ------------------------------------------------------------
# 1. 환경설정 점검

# .env의 NOTION_TOKEN 줄을 검사한다. Spring은 이 파일을 properties 형식으로 읽는다.
function Test-TokenFile([string]$Path) {
  if (-not (Test-Path -LiteralPath $Path)) {
    Write-Fail '.env 파일이 없습니다. 백엔드가 Notion 토큰을 읽을 수 없습니다.'
    $example = Join-Path $Root '.env.example'
    if (-not (Test-Path -LiteralPath $example)) { return }
    if (Confirm-Yes '.env.example을 복사해 .env를 만들고 메모장으로 열까요?') {
      Copy-Item -LiteralPath $example -Destination $Path
      Write-Note '.env를 만들었습니다. NOTION_TOKEN= 뒤에 토큰을 붙여넣고 저장한 뒤 다시 점검하세요.'
      Start-Process notepad.exe -ArgumentList "`"$Path`""
    }
    else {
      Write-Note '.env.example을 .env로 복사하고 NOTION_TOKEN 값을 넣으세요.'
    }
    return
  }
  Write-Ok '.env 파일 있음'

  $line = Get-Content -LiteralPath $Path -Encoding UTF8 |
    Where-Object { $_ -match '^\s*NOTION_TOKEN\s*[=:]' } |
    Select-Object -Last 1
  if (-not $line) {
    Write-Fail '.env에 NOTION_TOKEN= 줄이 없습니다.'
    return
  }
  # 앞 공백은 Spring이 무시한다. 뒤 공백은 값에 남는다.
  $value = ($line -replace '^\s*NOTION_TOKEN\s*[=:]\s*', '')
  if ($value -eq '') {
    Write-Fail 'NOTION_TOKEN 값이 비어 있습니다. README의 토큰 발급 순서를 따라 값을 넣으세요.'
  }
  elseif ($value -match '여기에') {
    Write-Fail 'NOTION_TOKEN에 예시 문구가 그대로 있습니다. 발급받은 토큰으로 바꾸세요.'
  }
  elseif ($value -match '^["'']') {
    Write-Fail 'NOTION_TOKEN 값이 따옴표로 시작합니다. 따옴표 없이 토큰만 적으세요.'
  }
  else {
    if ($value -match '\s$') { Write-Warn 'NOTION_TOKEN 값 끝에 공백이 있습니다. 인증이 실패할 수 있으니 지우세요.' }
    if ($value -match '^ntn_') { Write-Ok 'NOTION_TOKEN 값 있음 (ntn_ 형식)' }
    elseif ($value -match '^secret_') { Write-Ok 'NOTION_TOKEN 값 있음 (secret_ 형식)' }
    else { Write-Warn 'NOTION_TOKEN 값이 ntn_ 또는 secret_로 시작하지 않습니다. 복사한 값을 확인하세요.' }
  }
  $value = $null
  $line = $null
}

function Test-Java {
  if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Fail "java를 찾을 수 없습니다. JDK $MinJava 이상을 설치하고 JAVA_HOME이나 PATH에 등록하세요."
    return
  }
  $out = (cmd /c 'java -version 2>&1') -join "`n"
  if ($out -notmatch 'version "(\d+)(?:\.(\d+))?[^"]*"') {
    Write-Fail "java 버전을 알 수 없습니다: $out"
    return
  }
  $major = [int]$Matches[1]
  if ($major -eq 1 -and $Matches[2]) { $major = [int]$Matches[2] }
  $version = ($out -split "`n")[0]
  if ($major -ge $MinJava) { Write-Ok "Java $major ($version)" }
  else { Write-Fail "Java ${major} 버전은 낮습니다. JDK $MinJava 이상이 필요합니다." }
}

function Test-NodeVersionSupported([version]$v) {
  switch ($v.Major) {
    22 { return $v -ge [version]'22.22.3' }
    24 { return $v -ge [version]'24.15.0' }
    default { return $v.Major -ge 26 }
  }
}

function Test-Node {
  if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    Write-Fail "node를 찾을 수 없습니다. Node.js $NodeRequirement 버전을 설치하세요."
    return
  }
  $version = (& node -v) -join ''
  if ($version -notmatch '^v(\d+\.\d+\.\d+)') {
    Write-Fail "node 버전을 알 수 없습니다: $version"
    return
  }
  if (Test-NodeVersionSupported ([version]$Matches[1])) { Write-Ok "Node.js $version" }
  else { Write-Fail "Node.js $version 버전은 쓸 수 없습니다. $NodeRequirement 버전이 필요합니다." }
  if (Get-Command npm -ErrorAction SilentlyContinue) { Write-Ok 'npm 있음' }
  else { Write-Fail 'npm을 찾을 수 없습니다.' }
}

function Test-Port([int]$Port, [string]$Name, [bool]$ForStart) {
  $owner = Get-PortOwner $Port
  if ($null -eq $owner) { Write-Ok "$Name 포트 $Port 비어 있음"; return }
  $who = "$(Get-ProcName $owner) PID $owner"
  # 2번은 실행 중인 것을 먼저 종료하고 다시 빌드하므로 경고로 세지 않는다.
  if ($ForStart) { Write-Note "$Name 포트 $Port 사용 중: $who. 종료한 뒤 다시 빌드합니다." }
  else { Write-Warn "$Name 포트 $Port 사용 중: $who. 2번을 고르면 종료한 뒤 다시 빌드합니다." }
}

function Invoke-Check([bool]$ForStart = $false) {
  $script:ErrCount = 0
  $script:WarnCount = 0
  Write-Host ''
  Write-Host '[1] 환경설정 점검'
  Write-Host ''
  Write-Host '  - 토큰 설정'
  Test-TokenFile (Join-Path $Root '.env')
  # 시스템 환경변수는 .env보다 우선한다.
  if ($env:NOTION_TOKEN) { Write-Warn '시스템 환경변수 NOTION_TOKEN이 설정되어 있어 .env 값 대신 쓰입니다.' }
  Write-Host ''
  Write-Host '  - 실행 도구'
  Test-Java
  Test-Node
  Write-Host ''
  Write-Host '  - 프로젝트 파일'
  foreach ($f in @('backend\gradlew.bat', 'frontend\package.json')) {
    if (Test-Path (Join-Path $Root $f)) { Write-Ok "$f 있음" } else { Write-Fail "$f 파일이 없습니다." }
  }
  if (Test-Path (Join-Path $Root 'frontend\node_modules')) { Write-Ok 'frontend\node_modules 있음' }
  else { Write-Note 'frontend\node_modules가 없습니다. 2번 실행 때 npm install로 설치합니다.' }
  Write-Host ''
  Write-Host '  - 포트'
  Test-Port $BackendPort '백엔드' $ForStart
  Test-Port $FrontendPort '프런트엔드' $ForStart
  Write-Host ''
  if ($script:ErrCount -gt 0) {
    Write-Host "  결과: 실패 $($script:ErrCount)건, 경고 $($script:WarnCount)건. 실패 항목을 고친 뒤 다시 점검하세요." -ForegroundColor Red
    return $false
  }
  Write-Host "  결과: 실행할 수 있습니다. 경고 $($script:WarnCount)건." -ForegroundColor Green
  return $true
}

# ------------------------------------------------------------
# 2. 빌드 후 실행. 백엔드와 프런트엔드는 창 없이 백그라운드에서 돌고, 출력은 logs\<역할>.log에 쓴다.

# 표식이 붙은 cmd 프로세스(백그라운드 실행의 부모)
function Get-RoleProcess([string]$Role) {
  return @(Get-CimInstance Win32_Process -Filter "Name='cmd.exe'" |
      Where-Object { $_.CommandLine -like "*$RoleMark=$Role*" })
}

function Get-LogPath([string]$Role) { return (Join-Path $LogDir "$Role.log") }

# 로그 끝부분을 보여 준다. 실행에 실패했을 때와 4번 메뉴에서 쓴다.
function Show-LogTail([string]$Role, [string]$Name, [int]$Lines = 20) {
  $log = Get-LogPath $Role
  Write-Host ''
  Write-Host "  - $Name 로그 마지막 ${Lines}줄: $log"
  if (-not (Test-Path -LiteralPath $log)) { Write-Note '로그 파일이 아직 없습니다.'; return }
  Get-Content -LiteralPath $log -Encoding UTF8 -Tail $Lines | ForEach-Object { Write-Host "    $_" }
}

# 포트가 열릴 때까지 기다린다. 그 전에 프로세스가 끝나면 바로 실패로 본다.
function Wait-Port([int]$Port, [string]$Role) {
  for ($i = 0; $i -lt $WaitSeconds; $i++) {
    if ($null -ne (Get-PortOwner $Port)) { return $true }
    if ((Get-RoleProcess $Role).Count -eq 0) { return $false }
    Start-Sleep -Seconds 1
  }
  return $false
}

# 창 없이 실행한다. 출력은 로그 파일로 보내고(실행할 때마다 새로 씀), 3번이 찾을 수 있게 표식을 넣는다.
function Start-Background([string]$Role, [string]$Dir, [string]$Command) {
  New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
  $log = Get-LogPath $Role
  $cmdLine = "/c `"set $RoleMark=$Role&& $Command > `"$log`" 2>&1`""
  Start-Process -FilePath cmd.exe -ArgumentList $cmdLine -WorkingDirectory $Dir -WindowStyle Hidden | Out-Null
}

# 순서: 점검 → 기존 실행 종료(포트 반납) → 빌드 → 실행.
# 실행 중인 jar는 Windows가 잠가 덮어쓸 수 없으므로 빌드 전에 반드시 종료한다.
function Invoke-Start {
  if (-not (Invoke-Check $true)) {
    Write-Host ''
    Write-Host '  환경설정에 실패 항목이 있어 실행하지 않습니다.' -ForegroundColor Red
    return $false
  }
  # 포트가 비어 있어도 이전에 띄운 창(오류로 멈춘 창 포함)이 남아 있을 수 있어 항상 정리한다.
  if (-not (Invoke-Stop '[2] 기존 실행 종료')) {
    Write-Host ''
    Write-Host '  포트를 반납하지 못해 다시 빌드하지 않습니다.' -ForegroundColor Red
    return $false
  }

  $script:ErrCount = 0
  Write-Host ''
  Write-Host '[2] 빌드 후 실행'
  Write-Host ''
  Write-Host '  - 백엔드 빌드: gradlew bootJar'
  $backendDir = Join-Path $Root 'backend'
  Push-Location $backendDir
  # 실행 자체가 안 되면 $LASTEXITCODE가 이전 값으로 남으므로 실패로 정해 두고 시작한다.
  $rc = 1
  try { & .\gradlew.bat bootJar --console=plain -q | Out-Host; $rc = $LASTEXITCODE } catch { Write-Host $_ }
  Pop-Location
  if ($rc -ne 0) { Write-Fail '백엔드 빌드에 실패했습니다. 위 오류를 확인하세요.'; return $false }
  $jar = Get-ChildItem -Path (Join-Path $backendDir 'build\libs') -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.BaseName -notlike '*-plain' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
  if (-not $jar) { Write-Fail 'backend\build\libs에서 실행할 jar를 찾지 못했습니다.'; return $false }
  Write-Ok "백엔드 빌드 완료: $($jar.Name)"

  Write-Host ''
  Write-Host '  - 프런트엔드 의존성 설치: npm install'
  $frontendDir = Join-Path $Root 'frontend'
  Push-Location $frontendDir
  $rc = 1
  try { & npm install --no-audit --no-fund --loglevel=error | Out-Host; $rc = $LASTEXITCODE } catch { Write-Host $_ }
  Pop-Location
  if ($rc -ne 0) { Write-Fail 'npm install에 실패했습니다. 위 오류를 확인하세요.'; return $false }
  Write-Ok '프런트엔드 의존성 준비 완료'

  Write-Host ''
  Write-Host '  - 실행'
  # 백엔드는 backend 폴더에서 실행해야 ..\.env를 읽는다.
  # 로그 파일에 한글이 깨지지 않게 java 출력 인코딩을 UTF-8로 정한다.
  Start-Background 'backend' $backendDir "java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar `"$($jar.FullName)`""
  Start-Background 'frontend' $frontendDir 'npm run dev'
  Write-Note "백엔드와 프런트엔드를 백그라운드에서 시작했습니다. 로그: $LogDir"

  if (-not (Wait-Port $BackendPort 'backend')) {
    Write-Fail "백엔드가 포트 ${BackendPort}을 열지 못했습니다. 아래 로그를 확인하세요."
    Show-LogTail 'backend' '백엔드'
    return $false
  }
  Write-Ok "백엔드 실행 중: http://localhost:$BackendPort"
  if (-not (Wait-Port $FrontendPort 'frontend')) {
    Write-Fail "프런트엔드가 포트 ${FrontendPort}을 열지 못했습니다. 아래 로그를 확인하세요."
    Show-LogTail 'frontend' '프런트엔드'
    return $false
  }
  Write-Ok "프런트엔드 실행 중: $FrontendUrl"
  if ($script:Interactive) { Start-Process $FrontendUrl }
  Write-Host ''
  if ($script:Interactive) { Write-Host "  브라우저에서 $FrontendUrl 주소를 열었습니다." }
  Write-Host '  로그는 4번(run.bat 4)으로 보고, 끝낼 때는 3번(run.bat 3)을 고르세요.'
  return $true
}

# ------------------------------------------------------------
# 3. 종료. 2번으로 띄운 프로세스를 하위 프로세스까지 끝내고, 남은 java/node가 포트를 잡고 있으면 끝낸다.

function Stop-Role([string]$Role, [string]$Name) {
  $procs = Get-RoleProcess $Role
  if ($procs.Count -eq 0) { Write-Note "${Name}: 2번으로 실행한 프로세스가 없습니다."; return }
  foreach ($p in $procs) { & taskkill.exe /PID $p.ProcessId /T /F 2>&1 | Out-Null }
  Write-Ok "$Name 프로세스를 종료했습니다."
}

function Clear-Port([int]$Port, [string]$Name) {
  for ($try = 0; $try -lt 5; $try++) {
    $owner = Get-PortOwner $Port
    if ($null -eq $owner) { Write-Ok "$Name 포트 $Port 비어 있음"; return $true }
    $proc = Get-ProcName $owner
    if ($proc -notin @('java.exe', 'node.exe')) {
      Write-Warn "$Name 포트 $Port 사용 중: $proc (PID $owner). notion-cli가 아닌 것 같아 종료하지 않았습니다."
      return $false
    }
    & taskkill.exe /PID $owner /T /F 2>&1 | Out-Null
    Write-Note "$Name 포트 ${Port}을 쓰던 $proc (PID $owner) 프로세스를 종료했습니다."
    Start-Sleep -Seconds 1
  }
  Write-Fail "$Name 포트 ${Port}을 반납하지 못했습니다. PID $owner 프로세스를 직접 종료하세요."
  return $false
}

function Invoke-Stop([string]$Title = '[3] 실행 종료') {
  Write-Host ''
  Write-Host $Title
  Write-Host ''
  Stop-Role 'backend' '백엔드'
  Stop-Role 'frontend' '프런트엔드'
  Start-Sleep -Seconds 1
  $a = Clear-Port $BackendPort '백엔드'
  $b = Clear-Port $FrontendPort '프런트엔드'
  return ($a -and $b)
}

# ------------------------------------------------------------

function Invoke-Action([string]$Choice) {
  switch ($Choice) {
    '1' { return (Invoke-Check) }
    '2' { return (Invoke-Start) }
    '3' { return (Invoke-Stop) }
    '4' { Show-LogTail 'backend' '백엔드' 30; Show-LogTail 'frontend' '프런트엔드' 30; return $true }
    default { Write-Host "  알 수 없는 선택입니다: $Choice"; return $false }
  }
}

function Show-Menu {
  $script:Interactive = $true
  while ($true) {
    Clear-Host
    Write-Host ''
    Write-Host '  notion-cli 실행기'
    Write-Host '  ------------------------------------------'
    if ($null -ne (Get-PortOwner $BackendPort)) { Write-Host "  백엔드    : 실행 중  http://localhost:$BackendPort" -ForegroundColor Green }
    else { Write-Host '  백엔드    : 중지됨' }
    if ($null -ne (Get-PortOwner $FrontendPort)) { Write-Host "  프런트엔드: 실행 중  $FrontendUrl" -ForegroundColor Green }
    else { Write-Host '  프런트엔드: 중지됨' }
    Write-Host '  ------------------------------------------'
    Write-Host '  1. 환경설정 점검'
    Write-Host '  2. 백엔드, 프런트엔드 빌드 후 실행'
    Write-Host '  3. 백엔드, 프런트엔드 종료 (포트 반납)'
    Write-Host '  4. 최근 로그 보기'
    Write-Host '  0. 나가기'
    Write-Host ''
    $choice = (Read-Host '  번호를 고르세요').Trim()
    if ($choice -eq '0') { return }
    Invoke-Action $choice | Out-Null
    Write-Host ''
    Read-Host '  Enter를 누르면 메뉴로 돌아갑니다' | Out-Null
  }
}

# 테스트에서 함수만 불러 쓸 수 있게, 점(.)으로 불러오면 실행하지 않는다.
if ($MyInvocation.InvocationName -eq '.') { return }

# Gradle과 같은 JDK를 쓰도록 JAVA_HOME이 있으면 PATH 앞에 둔다.
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
  $env:PATH = "$(Join-Path $env:JAVA_HOME 'bin');$env:PATH"
}

if ($Action) {
  if (Invoke-Action $Action) { exit 0 } else { exit 1 }
}
# 키보드 입력을 받을 수 없는 곳(다른 프로그램 안)에서는 메뉴가 입력을 기다리며 멈추므로 사용법만 보여 준다.
if ([Console]::IsInputRedirected) {
  Write-Host '메뉴는 키보드 입력이 필요합니다. 번호를 인자로 주세요: run.bat 1 | 2 | 3 | 4'
  exit 2
}
Show-Menu

param(
    [string]$BrowserPath = "",
    [int]$CdpPort = 9222,
    [int]$FrontendPort = 4173,
    [string]$BackendBaseUrl = "http://127.0.0.1:8080"
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($BrowserPath)) {
    $candidates = @(
        "$env:LOCALAPPDATA\ms-playwright\chromium-1217\chrome-win64\chrome.exe",
        "$env:LOCALAPPDATA\ms-playwright\chromium-1187\chrome-win\chrome.exe",
        "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        "C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        "C:\Program Files\Google\Chrome\Application\chrome.exe",
        "C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"
    )
    $BrowserPath = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
}

if ([string]::IsNullOrWhiteSpace($BrowserPath) -or -not (Test-Path $BrowserPath)) {
    throw "No Edge or Chrome executable found. Pass -BrowserPath explicitly."
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$frontendDir = Resolve-Path (Join-Path $scriptDir "..")
$repoLocalDir = Resolve-Path (Join-Path $frontendDir "..\.local") -ErrorAction SilentlyContinue
if ($null -eq $repoLocalDir) {
    New-Item -ItemType Directory -Path (Join-Path $frontendDir "..\.local") | Out-Null
    $repoLocalDir = Resolve-Path (Join-Path $frontendDir "..\.local")
}
$profileDir = Join-Path $repoLocalDir "playwright-cdp-profile-$CdpPort"
New-Item -ItemType Directory -Force -Path $profileDir | Out-Null

$arguments = @(
    "--remote-debugging-port=$CdpPort",
    "--remote-allow-origins=*",
    "--user-data-dir=$profileDir",
    "--headless=new",
    "--disable-gpu",
    "--disable-background-networking",
    "--disable-crash-reporter",
    "--no-first-run",
    "--no-default-browser-check",
    "--disable-default-apps",
    "about:blank"
)

Write-Host "Starting browser for CDP smoke test: $BrowserPath"
$browserProcess = Start-Process -FilePath $BrowserPath -ArgumentList $arguments -PassThru

try {
    $env:E2E_CDP_ENDPOINT = "http://127.0.0.1:$CdpPort"
    $env:E2E_FRONTEND_PORT = "$FrontendPort"
    $env:E2E_BACKEND_BASE_URL = $BackendBaseUrl
    Push-Location $frontendDir
    node .\scripts\e2e-cdp-smoke.mjs
    if ($LASTEXITCODE -ne 0) {
        throw "CDP smoke test failed with exit code $LASTEXITCODE"
    }
}
finally {
    Pop-Location
    if (-not $browserProcess.HasExited) {
        Write-Warning "Browser process $($browserProcess.Id) is still running. The Node script normally closes it through CDP; close the test browser window manually if it remains open."
    }
}

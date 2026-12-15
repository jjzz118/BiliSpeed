param(
    [string]$Changelog = "性能优化与体验改进",
    [string]$DownloadBaseUrl = "https://github.com/jjzz118/BiliSpeed/releases/download"
)

$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "E:\Android Studio\jbr"
$env:ANDROID_HOME = "E:\Android Studio Date\Sdk"
$env:GRADLE_USER_HOME = "E:\Android Studio Date\Gradle"

$projectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectDir

$gradleBat = "E:\Android Studio Date\Gradle\wrapper\dists\gradle-9.9.1-bin\abslneqcpnpttav41b584krh9\gradle-9.9.1\bin\gradle.bat"

Write-Host "==> Running unit tests and building signed Release APK..." -ForegroundColor Cyan
& $gradleBat testDebugUnitTest assembleRelease --no-daemon --console=plain
if ($LASTEXITCODE -ne 0) {
    throw "Gradle build failed with exit code $LASTEXITCODE"
}

$gradleFile = Get-Content (Join-Path $projectDir "app\build.gradle.kts") -Raw
$versionCode = [int]([regex]::Match($gradleFile, 'versionCode\s*=\s*(\d+)').Groups[1].Value)
$versionName = [regex]::Match($gradleFile, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value

$outDir = Join-Path $projectDir "releases"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$apkSrc = Join-Path $projectDir "app\build\outputs\apk\release\app-release.apk"
$apkName = "BiliSpeed-v$versionName-release.apk"
$apkDst = Join-Path $outDir $apkName
Copy-Item $apkSrc $apkDst -Force

$manifestObj = [ordered]@{
    versionCode = $versionCode
    versionName = $versionName
    apkUrl      = "$DownloadBaseUrl/v$versionName/$apkName"
    changelog   = $Changelog
    publishedAt = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
}
$manifestPath = Join-Path $outDir "version.json"
$manifestObj | ConvertTo-Json -Depth 4 | Set-Content -Path $manifestPath -Encoding UTF8

Write-Host ""
Write-Host "Build complete!" -ForegroundColor Green
Write-Host "  Release APK : $apkDst"
Write-Host "  Version JSON: $manifestPath"

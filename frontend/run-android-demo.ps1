param(
    [string]$DeviceId,
    [switch]$Build
)

$ErrorActionPreference = 'Stop'
$sdk = $env:ANDROID_HOME
if (!$sdk) {
    $properties = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'android/local.properties')
    $sdkEntry = $properties | Where-Object { $_ -like 'sdk.dir=*' } | Select-Object -First 1
    if (!$sdkEntry) { throw 'Set ANDROID_HOME or sdk.dir in android/local.properties.' }
    $sdk = $sdkEntry.Substring(8).Replace('\\', '\')
}
$adb = Join-Path $sdk 'platform-tools/adb.exe'
if (!$DeviceId) {
    $connected = @(& $adb devices | ForEach-Object {
        if ($_ -match '^(S+)s+device$') { $Matches[1] }
    })
    if ($connected.Count -ne 1) {
        throw 'Connect one authorized Android device or pass -DeviceId from adb devices.'
    }
    $DeviceId = $connected[0]
}

& $adb -s $DeviceId reverse tcp:8080 tcp:8080
if ($LASTEXITCODE -ne 0) { throw 'ADB port forwarding failed.' }

if (!$Build) {
    & $adb -s $DeviceId shell am start -n com.example.frontend/.MainActivity
    exit $LASTEXITCODE
}

$state = Join-Path $PSScriptRoot '.dart_tool/android-build-local'
$env:GRADLE_USER_HOME = Join-Path $state 'gradle'
$env:TEMP = Join-Path $state 'temp'
$env:TMP = $env:TEMP
New-Item -ItemType Directory -Force -Path $env:GRADLE_USER_HOME, $env:TEMP | Out-Null
$env:JAVA_TOOL_OPTIONS = ($env:JAVA_TOOL_OPTIONS + ' "-Djava.io.tmpdir=' + $env:TEMP + '"').Trim()

Push-Location -LiteralPath $PSScriptRoot
try {
    flutter run -d $DeviceId -t lib/main_user.dart --dart-define=API_BASE_URL=http://127.0.0.1:8080/api/v1
    exit $LASTEXITCODE
} finally {
    Pop-Location
}

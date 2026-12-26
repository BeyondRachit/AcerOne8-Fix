param(
    [string]$JavaHome,
    [string]$AndroidSdk,
    [string]$BuildToolsVersion,
    [string]$Platform,
    [string]$KeyStore,
    [string]$KeyAlias = 'hostelwifi',
    [string]$StorePass = 'localbuild',
    [string]$Out,
    [switch]$BuildOnly,
    [switch]$Install
)

$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = (Resolve-Path (Join-Path $here '../..')).Path
$src = Join-Path $here 'src'
$work = Join-Path $here 'build'

function Resolve-Java {
    foreach ($candidate in @($JavaHome, $env:JAVA_HOME, "$env:ProgramFiles\Android\Android Studio\jbr", "${env:ProgramFiles(x86)}\Android\Android Studio\jbr")) {
        if ($candidate -and (Test-Path (Join-Path $candidate 'bin\javac.exe'))) { return $candidate }
    }
    $cmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path (Split-Path $cmd.Source -Parent) -Parent) }
    throw 'Java JDK not found. Set -JavaHome or JAVA_HOME to a JDK (Android Studio JBR works).'
}

function Resolve-Sdk {
    foreach ($candidate in @($AndroidSdk, $env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, (Join-Path $env:LOCALAPPDATA 'Android\Sdk'))) {
        if ($candidate -and (Test-Path (Join-Path $candidate 'platforms'))) { return $candidate }
    }
    throw 'Android SDK not found. Set -AndroidSdk, ANDROID_HOME or ANDROID_SDK_ROOT.'
}

function Latest-Version($root, $prefix) {
    $names = @(Get-ChildItem $root -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -like "$prefix*" } |
        ForEach-Object { $_.Name } | Sort-Object)
    if (-not $names) { throw "No $prefix folders found in $root" }
    return [string]$names[-1]
}

$env:JAVA_HOME = Resolve-Java
$sdk = Resolve-Sdk
$tools = if ($BuildToolsVersion) { $BuildToolsVersion } else { Latest-Version (Join-Path $sdk 'build-tools') '' }
if ($Platform) {
    $plat = $Platform
} else {
    $manifest = Get-Content (Join-Path $src 'AndroidManifest.xml') -Raw
    $target = if ($manifest -match 'targetSdkVersion="(\d+)"') { 'android-' + $Matches[1] } else { '' }
    $available = @(Get-ChildItem (Join-Path $sdk 'platforms') -Directory | ForEach-Object { $_.Name })
    if ($target -and $available -contains $target) { $plat = $target }
    else { $plat = Latest-Version (Join-Path $sdk 'platforms') 'android-' }
}
$androidJar = Join-Path $sdk "platforms\$plat\android.jar"
$env:Path = "$env:JAVA_HOME\bin;$sdk\build-tools\$tools;$env:Path"

if (-not (Test-Path $androidJar)) { throw "Missing $androidJar" }
foreach ($tool in @('javac.exe', 'jar.exe', 'd8.bat', 'aapt.exe', 'zipalign.exe', 'apksigner.bat')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "Missing Android build tool: $tool" }
}

if (-not $KeyStore) { $KeyStore = Join-Path $work 'debug-release.jks' }
if (-not (Test-Path $KeyStore)) {
    New-Item -Force -ItemType Directory (Split-Path $KeyStore -Parent) | Out-Null
    keytool -genkeypair -alias $KeyAlias -keystore $KeyStore -storepass $StorePass -keypass $StorePass `
        -keyalg RSA -validity 10000 -dname 'CN=Hostel WiFi'
    if ($LASTEXITCODE) { throw 'keytool failed' }
}
if (-not $Out) { $Out = Join-Path $repo 'releases\HostelWiFi-v1.0.0.apk' }
New-Item -Force -ItemType Directory $work | Out-Null
New-Item -Force -ItemType Directory (Split-Path $Out -Parent) | Out-Null

javac -encoding UTF-8 --release 8 -cp $androidJar -d $work\classes (Join-Path $src 'Main.java')
if ($LASTEXITCODE) { throw 'Compilation failed' }
jar cf $work\app.jar -C $work\classes .
Push-Location $work
try {
    d8.bat --min-api 28 --lib $androidJar app.jar
    if ($LASTEXITCODE) { throw 'Dexing failed' }
    aapt.exe package -f -S (Join-Path $src 'res') -M (Join-Path $src 'AndroidManifest.xml') `
        -I $androidJar -F unsigned.apk
    if ($LASTEXITCODE) { throw 'Resource packaging failed' }
    aapt.exe add unsigned.apk classes.dex
    if ($LASTEXITCODE) { throw 'Adding classes.dex failed' }
    zipalign.exe -f 4 unsigned.apk aligned.apk
    if ($LASTEXITCODE) { throw 'zipalign failed' }
    apksigner.bat sign --ks $KeyStore --ks-pass "pass:$StorePass" --key-pass "pass:$StorePass" `
        --out $Out aligned.apk
    if ($LASTEXITCODE) { throw 'Signing failed' }
    apksigner.bat verify $Out
    if ($LASTEXITCODE) { throw 'APK verification failed' }
} finally {
    Pop-Location
}

Write-Host "Built $Out"
if ($Install -or (-not $BuildOnly -and -not $env:BUILD_ONLY)) {
    if (Get-Command adb.exe -ErrorAction SilentlyContinue) {
        adb install -r $Out
    } else {
        Write-Warning 'adb not found. Install the APK manually on your Android device.'
    }
}

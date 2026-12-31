$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$sdk="$env:USERPROFILE\AppData\Local\Android\Sdk"
if($env:ANDROID_HOME){$sdk=$env:ANDROID_HOME}
$bt="$sdk\build-tools\36.0.0"
$jar="$sdk\platforms\android-36\android.jar"
function CheckResult {if($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"}}
$dir="build-"+[guid]::NewGuid().ToString('N').Substring(0,8)
New-Item -ItemType Directory -Path "$dir\classes" -Force|Out-Null
javac -encoding UTF-8 --release 11 -cp $jar -d "$dir\classes" *.java
CheckResult
jar cf "$dir\code.jar" -C "$dir\classes" .
CheckResult
& "$bt\d8.bat" --min-api 30 --lib $jar --output $dir "$dir\code.jar"
CheckResult
& "$bt\aapt2.exe" compile --dir res -o "$dir\res.zip"
CheckResult
& "$bt\aapt2.exe" link "$dir\res.zip" -I $jar --manifest AndroidManifest.xml -o "$dir\raw.apk"
CheckResult
jar uf "$dir\raw.apk" -C $dir classes.dex
CheckResult
& "$bt\zipalign.exe" -f 4 "$dir\raw.apk" "$dir\aligned.apk"
CheckResult
$keys=Join-Path $PSScriptRoot '.private'

New-Item -ItemType Directory -Force -Path $keys|Out-Null
$store=Join-Path $keys 'victor.p12'
$secret=Join-Path $keys 'protected.txt'
if(!(Test-Path $secret)){
 if(Test-Path $store){throw 'Missing DPAPI secret'}
 $bytes=New-Object byte[] 32
 [Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
 ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force | ConvertFrom-SecureString | Set-Content $secret
}
$env:VDPASS=[Net.NetworkCredential]::new('',(Get-Content $secret|ConvertTo-SecureString)).Password
try{
 if(!(Test-Path $store)){keytool -genkeypair -keystore $store -storepass:env VDPASS -keypass:env VDPASS -alias victor -dname "CN=Victor Days Beta" -keyalg RSA -validity 3650 -noprompt;CheckResult}
 & "$bt\apksigner.bat" sign --ks $store --ks-pass env:VDPASS --out VictorDays-5.9.1-Imperial.apk "$dir\aligned.apk"
 CheckResult
 & "$bt\apksigner.bat" verify --verbose VictorDays-5.9.1-Imperial.apk
 CheckResult
}finally{Remove-Item Env:VDPASS}

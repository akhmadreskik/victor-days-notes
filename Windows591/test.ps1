Set-Location $PSScriptRoot
$ErrorActionPreference='Stop'
$env:Path="C:\Program Files\Android\Android Studio\jbr\bin;$env:Path"
$dir=(Get-ChildItem ../Android591/build-* -Directory|Sort-Object LastWriteTime -Descending|Select-Object -First 1).FullName
$sdk=if($env:ANDROID_HOME){$env:ANDROID_HOME}else{"$env:USERPROFILE\AppData\Local\Android\Sdk"}
$cp="$dir\classes;$sdk\platforms\android-36\android.jar;test"
javac -encoding UTF-8 -cp $cp -d test test/Interop.java
if($LASTEXITCODE){throw 'javac'}
java -cp $cp id.victordays.paper.Interop
if($LASTEXITCODE){throw 'java'}
$dest="test/windows-"+[guid]::NewGuid().ToString("N")+".vdb"
dotnet out/Imperial.dll test $dest
$code=$LASTEXITCODE
if(Test-Path $dest){java -cp $cp id.victordays.paper.Interop $dest;if($LASTEXITCODE){throw 'interop'}}else{throw 'export failed'}
if($code){throw 'WPF check'}

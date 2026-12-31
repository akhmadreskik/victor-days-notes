# PowerShell 7, Windows Desktop Runtime 8 x64
$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
New-Item -Force -ItemType Directory out | Out-Null
Add-Type -Path "$PSHOME/Microsoft.CodeAnalysis.dll"
Add-Type -Path "$PSHOME/Microsoft.CodeAnalysis.CSharp.dll"
$refs=[Collections.Generic.List[Microsoft.CodeAnalysis.MetadataReference]]::new()
foreach($name in "Microsoft.NETCore.App","Microsoft.WindowsDesktop.App"){
 $folder=Get-ChildItem "$env:ProgramFiles/dotnet/shared/$name" -Directory -Filter '8.0.*'|Sort-Object {[version]$_.Name} -Descending|Select-Object -First 1
 if(!$folder){throw "Missing $name 8"}
 foreach($dll in Get-ChildItem $folder.FullName -Filter *.dll){
  try{[void][Reflection.AssemblyName]::GetAssemblyName($dll.FullName)}catch{continue}
  $refs.Add([Microsoft.CodeAnalysis.MetadataReference]::CreateFromFile($dll.FullName))
 }
}
$trees=[Collections.Generic.List[Microsoft.CodeAnalysis.SyntaxTree]]::new()
foreach($file in Get-ChildItem -Filter '*.cs'|Where-Object Name -ne 'Start.cs'){
 $trees.Add([Microsoft.CodeAnalysis.CSharp.CSharpSyntaxTree]::ParseText([IO.File]::ReadAllText($file.FullName),$null,$file.Name))
}
$art=[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/latveria.png"))
$trees.Add([Microsoft.CodeAnalysis.CSharp.CSharpSyntaxTree]::ParseText(('partial class Desk { const string CastleData="'+$art+'"; }')))
$opt=[Microsoft.CodeAnalysis.CSharp.CSharpCompilationOptions]::new([Microsoft.CodeAnalysis.OutputKind]::WindowsApplication)
$c=[Microsoft.CodeAnalysis.CSharp.CSharpCompilation]::Create("Imperial",$trees,$refs,$opt.WithOptimizationLevel([Microsoft.CodeAnalysis.OptimizationLevel]::Release))
$stream=[IO.MemoryStream]::new()
$result=$c.Emit($stream)
if(!$result.Success){$result.Diagnostics|ForEach-Object {$_.ToString()};throw "Compilation failed"}
[IO.File]::WriteAllBytes("$PSScriptRoot/out\Imperial.dll",$stream.ToArray())
'{"runtimeOptions":{"tfm":"net8.0","framework":{"name":"Microsoft.WindowsDesktop.App","version":"8.0.0"}}}'|Set-Content out\Imperial.runtimeconfig.json -Encoding ascii
$compiler="$env:WINDIR/Microsoft.NET/Framework64/v4.0.30319/csc.exe"
& $compiler /nologo /out:installer\Brand.exe installer\Brand.cs
if($LASTEXITCODE){throw "Brand compiler"}
& ./installer\Brand.exe
if($LASTEXITCODE){throw "Icon build"}
& $compiler /nologo /win32icon:out\VictorDays.ico /target:winexe /platform:x64 /out:out\VictorDays.exe Start.cs
if($LASTEXITCODE){throw "Launcher failed"}
Write-Output "BUILD OK"
& $compiler /nologo /codepage:65001 /platform:x64 /win32icon:out\VictorDays.ico /target:winexe /out:VictorDays-5.9.1-Setup.exe /resource:out\VictorDays.exe,VictorDays.exe /resource:out\Imperial.dll,Imperial.dll /resource:out\Imperial.runtimeconfig.json,Imperial.runtimeconfig.json /resource:out\VictorDays.ico,VictorDays.ico installer\Setup.cs
if($LASTEXITCODE){throw "Setup build"}

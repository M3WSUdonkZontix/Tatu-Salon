param(
 [string]$JdkHome=$env:JAVA_HOME,
 [string]$PostgresHome='C:\Program Files\PostgreSQL\18',
 [string]$Destination=(Join-Path $PSScriptRoot '..\target\windows-release'),
 [switch]$SkipTests
)
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$source=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if(-not $JdkHome -or -not (Test-Path -LiteralPath (Join-Path $JdkHome 'bin\jpackage.exe'))){throw 'Укажите JDK 21 через JAVA_HOME или -JdkHome.'}
if(-not (Test-Path -LiteralPath (Join-Path $PostgresHome 'bin\initdb.exe'))){throw 'Укажите каталог PostgreSQL 18 через -PostgresHome.'}
$destinationPath=[IO.Path]::GetFullPath($Destination)
if(Test-Path -LiteralPath (Join-Path $destinationPath 'TattooSalon')){throw 'Сборка в каталоге назначения уже существует. Укажите новый -Destination.'}
$env:JAVA_HOME=$JdkHome
$maven=(Get-Command mvn.cmd -ErrorAction Stop).Source
$mavenArguments=@('--batch-mode','--no-transfer-progress','-f',(Join-Path $source 'pom.xml'))
if($SkipTests){$mavenArguments+=@('package','-DskipTests')}else{$mavenArguments+='verify'}
& $maven @mavenArguments
if($LASTEXITCODE -ne 0){throw 'Maven завершился с ошибкой.'}
$build=Join-Path $source ('target\windows-build-'+(Get-Date -Format 'yyyyMMdd-HHmmss'))
if(Test-Path -LiteralPath $build){throw 'Рабочий каталог уже существует.'}
$inputPath=Join-Path $build 'input';$runtime=Join-Path $build 'runtime'
foreach($part in @('','lib','fx','server','licenses','postgres')){New-Item -ItemType Directory -Path (Join-Path $inputPath $part) -Force | Out-Null}
Copy-Item -LiteralPath (Join-Path $source 'tattoo-client\target\tattoo-client-1.0.0.jar') -Destination $inputPath
Get-ChildItem -LiteralPath (Join-Path $source 'tattoo-client\target\lib') -Filter 'jackson-*.jar' | Copy-Item -Destination (Join-Path $inputPath 'lib')
Get-ChildItem -LiteralPath (Join-Path $source 'tattoo-client\target\lib') -Filter 'javafx-*-win.jar' | Copy-Item -Destination (Join-Path $inputPath 'fx')
Copy-Item -LiteralPath (Join-Path $source 'tattoo-server\target\tattoo-server-1.0.0.jar') -Destination (Join-Path $inputPath 'server')
foreach($part in @('bin','lib','share')){Copy-Item -LiteralPath (Join-Path $PostgresHome $part) -Destination (Join-Path $inputPath ('postgres\'+$part)) -Recurse -Force}
Get-ChildItem -LiteralPath $PostgresHome -Filter '*license*.txt' | Copy-Item -Destination (Join-Path $inputPath 'licenses')
$modules='java.base,java.desktop,java.logging,java.net.http,java.xml,java.scripting,java.sql,java.naming,java.management,java.security.jgss,java.instrument,java.compiler,java.prefs,java.rmi,java.management.rmi,java.security.sasl,jdk.unsupported,jdk.crypto.ec,jdk.zipfs,jdk.management,jdk.charsets,jdk.jsobject,jdk.xml.dom'
& (Join-Path $JdkHome 'bin\jlink.exe') --add-modules $modules --output $runtime --strip-debug --no-header-files --no-man-pages --compress=2
if($LASTEXITCODE -ne 0){throw 'jlink завершился с ошибкой.'}
New-Item -ItemType Directory -Path $destinationPath -Force | Out-Null
& (Join-Path $JdkHome 'bin\jpackage.exe') --type app-image --name TattooSalon --app-version 1.0.0 --vendor 'Anna Losevskaya ISP31' --input $inputPath --main-jar tattoo-client-1.0.0.jar --main-class com.tattoosalon.client.Launcher --runtime-image $runtime --dest $destinationPath --java-options '--module-path=$APPDIR\fx' --java-options '--add-modules=javafx.controls,javafx.web' --java-options '-Dfile.encoding=UTF-8' --java-options '-Dsalon.local.bootstrap=true' --java-options '-Dsalon.bundle=$APPDIR'
if($LASTEXITCODE -ne 0){throw 'jpackage завершился с ошибкой.'}
Write-Output "Готово: $(Join-Path $destinationPath 'TattooSalon\TattooSalon.exe')"

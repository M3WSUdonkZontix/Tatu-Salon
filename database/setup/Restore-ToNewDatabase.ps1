param(
 [Parameter(Mandatory=$true)][string]$DumpFile,
 [Parameter(Mandatory=$true)][ValidatePattern('^[a-z][a-z0-9_]{2,50}$')][string]$DatabaseName,
 [string]$DataDirectory=(Join-Path $env:LOCALAPPDATA 'TattooSalonAnna_ISP31'),
 [string]$AppDirectory=(Join-Path $PSScriptRoot '..\..\application\release\windows-1.0.0\TattooSalon')
)
. (Join-Path $PSScriptRoot 'Local-Instance.ps1')
$instance=Get-SalonInstance $DataDirectory $AppDirectory
$dumpPath=(Resolve-Path -LiteralPath $DumpFile).Path
$exists=Invoke-SalonPg $instance 'psql.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-X','-A','-t','-d','postgres','-c',"SELECT COUNT(*) FROM pg_database WHERE datname='$DatabaseName'")
if(($exists -join '').Trim() -ne '0'){throw 'Такая БД уже существует. Перезапись и удаление не выполняются.'}
# Only known NOLOGIN training roles, inside this application's own cluster.
$roles="DO `$`$ BEGIN IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_reader') THEN CREATE ROLE anna_practice_reader NOLOGIN; END IF; IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_editor') THEN CREATE ROLE anna_practice_editor NOLOGIN; END IF; IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anna_practice_manager') THEN CREATE ROLE anna_practice_manager NOLOGIN; END IF; END `$`$;"
Invoke-SalonPg $instance 'psql.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-X','-v','ON_ERROR_STOP=1','-d','postgres','-c',$roles)
Invoke-SalonPg $instance 'psql.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-X','-v','ON_ERROR_STOP=1','-d','postgres','-c','GRANT anna_practice_reader TO anna_practice_editor; GRANT anna_practice_editor TO anna_practice_manager;')
Invoke-SalonPg $instance 'psql.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-X','-v','ON_ERROR_STOP=1','-d','postgres','-c',"CREATE DATABASE $DatabaseName OWNER salon_app")
$evidence=Join-Path $instance.Data ('restore-checks\'+$DatabaseName)
New-Item -ItemType Directory -Path $evidence -Force | Out-Null
$list=Invoke-SalonPg $instance 'pg_restore.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-l',$dumpPath)
$list=$list | ForEach-Object {if($_ -match ';\s+\d+\s+\d+\s+SCHEMA\s+-\s+public\s'){'; '+$_}else{$_}}
$listFile=Join-Path $evidence 'restore.list'
[IO.File]::WriteAllLines($listFile,[string[]]$list,[Text.UTF8Encoding]::new($false))
Invoke-SalonPg $instance 'pg_restore.exe' 'salon_owner' $instance.Values['ownerPassword'] @('--no-owner','--role=salon_app','--exit-on-error','-L',$listFile,'-d',$DatabaseName,$dumpPath)
Invoke-SalonPg $instance 'psql.exe' 'salon_owner' $instance.Values['ownerPassword'] @('-X','-d',$DatabaseName,'-c',"SELECT schemaname,tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename")
Write-Output "Копия восстановлена в отдельную БД $DatabaseName. Основная tattoo_salon не изменена."

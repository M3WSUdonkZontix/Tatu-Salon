param(
 [string]$DataDirectory=(Join-Path $env:LOCALAPPDATA 'TattooSalonAnna_ISP31'),
 [string]$AppDirectory=(Join-Path $PSScriptRoot '..\..\application\release\windows-1.0.0\TattooSalon'),
 [string]$OutputDirectory
)
. (Join-Path $PSScriptRoot 'Local-Instance.ps1')
$instance=Get-SalonInstance $DataDirectory $AppDirectory
if(-not $OutputDirectory){$OutputDirectory=Join-Path $instance.Data ('backups\'+(Get-Date -Format 'yyyyMMdd-HHmmss'))}
$destination=[IO.Path]::GetFullPath($OutputDirectory)
if(Test-Path -LiteralPath $destination){throw 'Каталог результата уже существует. Выберите новый каталог.'}
New-Item -ItemType Directory -Path $destination | Out-Null
Invoke-SalonPg $instance 'pg_dump.exe' 'salon_app' $instance.Values['dbPassword'] @('-d','tattoo_salon','-Fc','--schema=public','--exclude-table-data=public.login_sessions','-f',(Join-Path $destination 'salon.dump'))
Invoke-SalonPg $instance 'pg_dumpall.exe' 'salon_owner' $instance.Values['ownerPassword'] @('--database=postgres','--globals-only','--no-role-passwords','-f',(Join-Path $destination 'globals.sql'))
Invoke-SalonPg $instance 'pg_dump.exe' 'salon_app' $instance.Values['dbPassword'] @('-d','tattoo_salon','--schema-only','--schema=public','--no-owner','-f',(Join-Path $destination 'schema_with_acl.sql'))
Get-FileHash -LiteralPath (Join-Path $destination 'salon.dump'),(Join-Path $destination 'globals.sql'),(Join-Path $destination 'schema_with_acl.sql') -Algorithm SHA256 |
 Select-Object @{n='File';e={Split-Path $_.Path -Leaf}},Hash | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $destination 'SHA256.json') -Encoding UTF8
Write-Output "Резервная копия создана: $destination"
Write-Output 'Подтверждение восстановления выполняется отдельно, в новую БД.'

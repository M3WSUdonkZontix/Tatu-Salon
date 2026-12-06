Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
function Get-SalonInstance {
    param([string]$DataDirectory,[string]$AppDirectory)
    $dataPath=[IO.Path]::GetFullPath($DataDirectory)
    $appPath=[IO.Path]::GetFullPath($AppDirectory)
    $configPath=Join-Path $dataPath 'instance.properties'
    if(-not (Test-Path -LiteralPath $configPath -PathType Leaf)){throw 'Сначала выполните первый запуск TattooSalon.exe.'}
    $values=@{}
    foreach($line in [IO.File]::ReadAllLines($configPath)){
        if($line.StartsWith('#') -or -not $line.Contains('=')){continue}
        $parts=$line.Split(@('='),2);$values[$parts[0].Trim()]=$parts[1].Trim()
    }
    foreach($key in @('dbPort','dbPassword','ownerPassword')){if(-not $values.ContainsKey($key)){throw "В конфигурации отсутствует $key"}}
    $bin=Join-Path $appPath 'app\postgres\bin'
    if(-not (Test-Path -LiteralPath (Join-Path $bin 'pg_dump.exe'))){throw 'Не найдены утилиты PostgreSQL в указанном комплекте.'}
    [pscustomobject]@{Data=$dataPath;App=$appPath;Bin=$bin;Values=$values}
}
function Invoke-SalonPg {
    param($Instance,[string]$Tool,[string]$User,[string]$Password,[string[]]$Arguments)
    $previousPassword=$env:PGPASSWORD;$previousEncoding=$env:PGCLIENTENCODING
    try {
        $env:PGPASSWORD=$Password;$env:PGCLIENTENCODING='UTF8'
        & (Join-Path $Instance.Bin $Tool) -h 127.0.0.1 -p $Instance.Values['dbPort'] -U $User @Arguments
        if($LASTEXITCODE -ne 0){throw "$Tool завершился с кодом $LASTEXITCODE. Проверьте, что приложение запущено."}
    } finally {$env:PGPASSWORD=$previousPassword;$env:PGCLIENTENCODING=$previousEncoding}
}

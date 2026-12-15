# Loads .env and runs the smart-attendance jar detached from any console.
$ErrorActionPreference = "Stop"
Set-Location "D:\Java\smart-attendance"

Get-Content ".env" | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#')) {
        $i = $line.IndexOf('=')
        if ($i -gt 0) {
            $k = $line.Substring(0, $i).Trim()
            $v = $line.Substring($i + 1).Trim()
            [Environment]::SetEnvironmentVariable($k, $v, 'Process')
        }
    }
}

$java = "C:\Program Files\Java\jdk-21\bin\java.exe"
$jar = "D:\Java\smart-attendance\target\smart-attendance-0.0.1-SNAPSHOT.jar"
$log = "D:\Java\smart-attendance\app.log"
$err = "D:\Java\smart-attendance\app-err.log"

Start-Process -FilePath $java -ArgumentList "-jar", $jar `
    -RedirectStandardOutput $log -RedirectStandardError $err `
    -WindowStyle Hidden

$src = Get-Item "v:\Portfolio Manager\backend\src\main\java\com\finpilot\config\CorsConfig.java"
$cls = Get-Item "v:\Portfolio Manager\backend\target\classes\com\finpilot\config\CorsConfig.class" -ErrorAction SilentlyContinue

Write-Host "Source .java  : $($src.LastWriteTime)  ($($src.Length) bytes)"
if ($cls) {
    Write-Host "Compiled .class: $($cls.LastWriteTime)  ($($cls.Length) bytes)"
    if ($src.LastWriteTime -gt $cls.LastWriteTime) {
        Write-Host "STALE: .java is NEWER than .class - backend is running OLD code"
    } else {
        Write-Host "OK: .class is newer than .java - compiled from current source"
    }
} else {
    Write-Host "Compiled .class: NOT FOUND"
}

Write-Host ""
Write-Host "Content of relevant line in .java:"
Get-Content "v:\Portfolio Manager\backend\src\main\java\com\finpilot\config\CorsConfig.java" | Select-String "allowedHeaders"

Write-Host ""
Write-Host "--- Direct test to :8080 WITH Origin header (bypasses proxy) ---"
$jar = "$env:TEMP\fp_direct.txt"
Remove-Item $jar -ErrorAction SilentlyContinue
curl.exe --silent --cookie $jar --cookie-jar $jar "http://localhost:8080/api/v1/health" | Out-Null
$xsrfLine = (Get-Content $jar -ErrorAction SilentlyContinue | Select-String "XSRF-TOKEN" | Select-Object -First 1).Line
$xsrf = if ($xsrfLine) { ($xsrfLine -split "`t")[-1].Trim() } else { "" }

$r = curl.exe --silent --cookie $jar --cookie-jar $jar `
    -X POST -H "Content-Type: application/json" `
    -H "X-XSRF-TOKEN: $xsrf" `
    -H "Origin: http://localhost:3000" `
    -d "@v:\Portfolio Manager\test_register.json" `
    -w " HTTP=%{http_code}" `
    "http://localhost:8080/api/v1/auth/register"
Write-Host "POST :8080/auth/register with Origin: $r"

$r2 = curl.exe --silent --cookie $jar --cookie-jar $jar `
    -X POST -H "X-XSRF-TOKEN: $xsrf" `
    -H "Origin: http://localhost:3000" `
    -w " HTTP=%{http_code}" `
    "http://localhost:8080/api/v1/auth/refresh"
Write-Host "POST :8080/auth/refresh with Origin: $r2"

Remove-Item $jar -ErrorAction SilentlyContinue

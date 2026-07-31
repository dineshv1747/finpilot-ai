# Test via proxy port 3000 WITH Origin header (simulates exact browser request)
$base = "http://localhost:3000/api/v1"
$jar  = "$env:TEMP\fp_cors2.txt"
if (Test-Path $jar) { Remove-Item $jar -Force }

Write-Host "=== Health via proxy ==="
curl.exe -si --cookie $jar --cookie-jar $jar "$base/health"

$xsrfLine = (Get-Content $jar -ErrorAction SilentlyContinue | Select-String "XSRF-TOKEN" | Select-Object -First 1).Line
$xsrf = if ($xsrfLine) { ($xsrfLine -split "`t")[-1].Trim() } else { "" }
Write-Host ""
Write-Host "=== POST /auth/register via proxy with Origin header (simulates browser) ==="
$r = curl.exe -si --cookie $jar --cookie-jar $jar `
    -X POST -H "Content-Type: application/json" `
    -H "X-XSRF-TOKEN: $xsrf" `
    -H "Origin: http://localhost:3000" `
    -d "@v:\Portfolio Manager\test_register.json" `
    -w "`nHTTP_CODE:%{http_code}" `
    "$base/auth/register"
Write-Host $r

Write-Host ""
Write-Host "=== POST /auth/refresh via proxy with Origin header ==="
$r2 = curl.exe -si --cookie $jar --cookie-jar $jar `
    -X POST -H "X-XSRF-TOKEN: $xsrf" `
    -H "Origin: http://localhost:3000" `
    -w "`nHTTP_CODE:%{http_code}" `
    "$base/auth/refresh"
Write-Host $r2

Remove-Item $jar -ErrorAction SilentlyContinue

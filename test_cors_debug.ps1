# Test via proxy port 3000, verbose headers to identify exact rejector
$base = "http://localhost:3000/api/v1"
$jar  = "$env:TEMP\fp_cors.txt"
if (Test-Path $jar) { Remove-Item $jar -Force }

Write-Host "=== 1. Health via proxy ==="
curl.exe -si --cookie $jar --cookie-jar $jar "$base/health"

Write-Host ""
Write-Host "=== 2. OPTIONS preflight for /auth/register ==="
curl.exe -si --cookie $jar --cookie-jar $jar `
    -X OPTIONS `
    -H "Origin: http://localhost:3000" `
    -H "Access-Control-Request-Method: POST" `
    -H "Access-Control-Request-Headers: content-type,x-xsrf-token" `
    "$base/auth/register"

Write-Host ""
Write-Host "=== 3. POST /auth/register via proxy (verbose headers) ==="
$xsrfLine = (Get-Content $jar -ErrorAction SilentlyContinue | Select-String "XSRF-TOKEN" | Select-Object -First 1).Line
$xsrf = if ($xsrfLine) { ($xsrfLine -split "`t")[-1].Trim() } else { "" }
Write-Host "XSRF-TOKEN: $xsrf"
curl.exe -si --cookie $jar --cookie-jar $jar `
    -X POST -H "Content-Type: application/json" `
    -H "X-XSRF-TOKEN: $xsrf" `
    -H "Origin: http://localhost:3000" `
    -d "@v:\Portfolio Manager\test_register.json" `
    "$base/auth/register"

Remove-Item $jar -ErrorAction SilentlyContinue

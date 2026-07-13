# test_chat.ps1
$baseUrl = "http://localhost:8080/api/v1"

# 1. Register a test user
Write-Host "1. Registering user..."
$email = "testchat_$(Get-Random)@example.com"
$regBody = @{
    email = $email
    password = "password123"
    fullName = "Test User"
} | ConvertTo-Json

$regRes = Invoke-WebRequest -Method Post -Uri "$baseUrl/auth/register" -Body $regBody -ContentType "application/json" -SessionVariable session -UseBasicParsing
Write-Host "Register Response Status: $($regRes.StatusCode)"

# 2. Get health to ensure cookies are populated
$healthRes = Invoke-WebRequest -Method Get -Uri "$baseUrl/health" -WebSession $session -UseBasicParsing

# Extract CSRF token
$csrfToken = $null
$cookies = $session.Cookies.GetCookies($baseUrl)
foreach ($cookie in $cookies) {
    if ($cookie.Name -eq "XSRF-TOKEN") {
        $csrfToken = $cookie.Value
    }
}

if (-not $csrfToken) {
    # Try alternate domain resolution
    $session.Cookies.Values | ForEach-Object {
        if ($_.Name -eq "XSRF-TOKEN") {
            $csrfToken = $_.Value
        }
    }
}

Write-Host "CSRF Token found: $csrfToken"

# 3. Post a chat message
Write-Host "3. Posting chat message..."
$chatBody = @{
    message = 'Hello! Please add an expense of $10.50 for Groceries today with description milk.'
} | ConvertTo-Json

$headers = @{
    "X-XSRF-TOKEN" = $csrfToken
}

$startTime = Get-Date
$chatRes = Invoke-WebRequest -Method Post -Uri "$baseUrl/chat" -Body $chatBody -ContentType "application/json" -Headers $headers -WebSession $session -UseBasicParsing
$endTime = Get-Date
Write-Host "Chat Response in $(($endTime - $startTime).TotalSeconds) seconds:"
Write-Host $chatRes.Content

# 3b. Post an invalid chat message (zero amount)
Write-Host "3b. Posting invalid chat message ($0 amount)..."
$invalidChatBody = @{
    message = 'Hello! Please add an expense of $0 for Groceries today with description milk.'
} | ConvertTo-Json

$invalidChatRes = Invoke-WebRequest -Method Post -Uri "$baseUrl/chat" -Body $invalidChatBody -ContentType "application/json" -Headers $headers -WebSession $session -UseBasicParsing
Write-Host "Invalid Chat Response:"
Write-Host $invalidChatRes.Content

# 4. Get chat history
Write-Host "4. Getting chat history..."
$historyRes = Invoke-WebRequest -Method Get -Uri "$baseUrl/chat" -WebSession $session -UseBasicParsing
Write-Host $historyRes.Content

# 5. Clear chat history
Write-Host "5. Clearing chat history..."
$clearRes = Invoke-WebRequest -Method Delete -Uri "$baseUrl/chat" -Headers $headers -WebSession $session -UseBasicParsing
Write-Host "Clear Response Status: $($clearRes.StatusCode)"

# 6. Fetch history again
$historyRes2 = Invoke-WebRequest -Method Get -Uri "$baseUrl/chat" -WebSession $session -UseBasicParsing
Write-Host "History Response (after clearing):"
Write-Host $historyRes2.Content

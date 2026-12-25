param(
    [string]$BaseUrl = "https://loopleadgerbackend-production.up.railway.app",
    [switch]$PreviewOnly
)

$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd("/")
$dataPath = Join-Path $PSScriptRoot "rural-demo-data.json"
$sampleData = Get-Content -Path $dataPath -Raw -Encoding UTF8 | ConvertFrom-Json

if ($PreviewOnly) {
    Write-Output "Preview only: 5 expenses, 5 goals, 5 listings, 5 work requests, 5 offers and 5 chat messages."
    Write-Output "No login or API request was made."
    return
}

function Get-ApiSession {
    param([Parameter(Mandatory = $true)][string]$AccountLabel)

    $email = Read-Host "$AccountLabel account email"
    $securePassword = Read-Host "$AccountLabel account password" -AsSecureString
    $plainPassword = (New-Object System.Net.NetworkCredential("", $securePassword)).Password

    try {
        $loginBody = @{
            email = $email
            password = $plainPassword
        } | ConvertTo-Json

        $auth = Invoke-RestMethod `
            -Method Post `
            -Uri "$BaseUrl/api/auth/login" `
            -ContentType "application/json; charset=utf-8" `
            -Body $loginBody
    }
    finally {
        $plainPassword = $null
        $loginBody = $null
        Remove-Variable securePassword -ErrorAction SilentlyContinue
    }

    return [PSCustomObject]@{
        Email = $email
        UserId = $auth.user.id
        Headers = @{ Authorization = "Bearer $($auth.token)" }
    }
}

function Invoke-ApiJson {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][hashtable]$Headers,
        [object]$Body
    )

    $request = @{
        Method = $Method
        Uri = "$BaseUrl$Path"
        Headers = $Headers
    }

    if ($null -ne $Body) {
        $request.ContentType = "application/json; charset=utf-8"
        $request.Body = ConvertTo-Json -InputObject $Body -Depth 8
    }

    return Invoke-RestMethod @request
}

Write-Output "Sign in to the account that will own the demo data."
$ownerSession = Get-ApiSession -AccountLabel "Owner"
Write-Output "Sign in to a different existing account to create worker offers."
$workerSession = Get-ApiSession -AccountLabel "Worker"

if ($ownerSession.UserId -eq $workerSession.UserId) {
    throw "Owner and worker must be different accounts. No demo records were uploaded."
}

$created = @{
    expenses = @()
    goals = @()
    listings = @()
    workRequests = @()
    offers = @()
    messages = @()
}

foreach ($expense in $sampleData.expenses) {
    $created.expenses += Invoke-ApiJson -Method Post -Path "/api/finance/expenses" `
        -Headers $ownerSession.Headers -Body $expense
}

foreach ($goal in $sampleData.goals) {
    $payload = @{
        title = $goal.title
        targetAmount = $goal.targetAmount
        targetDate = (Get-Date).Date.AddDays([int]$goal.targetDateDaysFromToday).ToString("yyyy-MM-dd")
        description = $goal.description
    }
    $created.goals += Invoke-ApiJson -Method Post -Path "/api/finance/goals" `
        -Headers $ownerSession.Headers -Body $payload
}

foreach ($listing in $sampleData.listings) {
    $created.listings += Invoke-ApiJson -Method Post -Path "/api/listings" `
        -Headers $ownerSession.Headers -Body $listing
}

foreach ($workRequest in $sampleData.workRequests) {
    $payload = @{
        title = $workRequest.title
        description = $workRequest.description
        category = $workRequest.category
        location = $workRequest.location
        workDate = (Get-Date).Date.AddDays([int]$workRequest.workDateDaysFromToday).ToString("yyyy-MM-dd")
        workersNeeded = $workRequest.workersNeeded
        expectedPayPerWorker = $workRequest.expectedPayPerWorker
    }
    $created.workRequests += Invoke-ApiJson -Method Post -Path "/api/work-requests" `
        -Headers $ownerSession.Headers -Body $payload
}

foreach ($offerData in $sampleData.offers) {
    $requestId = $created.workRequests[[int]$offerData.workRequestIndex].id
    $offer = Invoke-ApiJson -Method Post -Path "/api/work-requests/$requestId/offers" `
        -Headers $workerSession.Headers -Body @{ proposedAmount = $offerData.proposedAmount }
    $created.offers += $offer
}

foreach ($messageData in $sampleData.messages) {
    $offerId = $created.offers[[int]$messageData.offerIndex].id
    $created.messages += Invoke-ApiJson -Method Post -Path "/api/work-offers/$offerId/messages" `
        -Headers $ownerSession.Headers -Body @{ message = $messageData.message }
}

Write-Output "Upload completed."
Write-Output ("Created: {0} expenses, {1} goals, {2} listings, {3} work requests, {4} offers, {5} chat messages." -f `
    $created.expenses.Count, $created.goals.Count, $created.listings.Count, `
    $created.workRequests.Count, $created.offers.Count, $created.messages.Count)
Write-Output ("Work request IDs: {0}" -f (($created.workRequests | ForEach-Object { $_.id }) -join ", "))
Write-Output ("Offer IDs: {0}" -f (($created.offers | ForEach-Object { $_.id }) -join ", "))

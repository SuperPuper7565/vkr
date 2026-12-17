$ErrorActionPreference = 'Stop'
$port = if ($env:API_PORT) { $env:API_PORT } else { '8080' }
$password = if ($env:DEMO_PASSWORD) { $env:DEMO_PASSWORD } else { 'demo-week' }
$base = "http://127.0.0.1:$port/api/specialists"

function Test-DraftResponse($owner, $week, $mode, $expected, $login = 'yuri') {
    $headers = @{ 'X-Draft-Request' = '1' }
    if ($login) {
        $token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${login}:$password"))
        $headers.Authorization = "Basic $token"
    }
    $uri = "$base/$owner/drafts?week=$week&mode=$mode"
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Method Post -Uri $uri -Headers $headers -TimeoutSec 10
        $status = [int]$response.StatusCode
    } catch {
        if (-not $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
    }
    if ($status -ne $expected) { throw "$uri returned $status, expected $expected" }
    Write-Host "HTTP $status [$login] $uri"
    if ($expected -eq 201) {
        $result = $response.Content | ConvertFrom-Json
        if ($result.id -lt 1 -or $result.week -ne $week -or $result.mode -ne $mode) {
            throw 'Unexpected draft header'
        }
        return $result
    }
}

$week = '2027-01-11'
Test-DraftResponse 1 $week FREE 401 ''
Test-DraftResponse 1 $week FREE 401 '1'
Test-DraftResponse 2 $week FREE 403
Test-DraftResponse 1 $week FREE 403 'alexey'
Test-DraftResponse 1 '2027-01-12' ASSIGN 400
$other = Test-DraftResponse 2 $week FREE 201 'alexey'
if (@($other.entries).Count -ne 0) { throw 'Specialist 2 has no free slots' }
$free = Test-DraftResponse 1 $week FREE 201
$draft = Test-DraftResponse 1 $week ASSIGN 201
if (($free.entries.slot.id -join ',') -ne '101,102,104' -or
    @($free.entries | Where-Object { $null -ne $_.clientId }).Count -ne 0) {
    throw 'Unexpected FREE entries'
}
$pairs = $draft.entries | ForEach-Object { "$($_.slot.id)=$($_.clientId)" }
if (($pairs -join ',') -ne '101=12,102=11,104=13') { throw "Unexpected assignments: $pairs" }
if ($free.id -eq $draft.id) { throw 'Duplicate draft id' }
Write-Host "PASS: FREE #$($free.id), ASSIGN #$($draft.id) $pairs"

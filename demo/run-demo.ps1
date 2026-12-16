# Same scenario as run-demo.sh, for Windows PowerShell 5.1 or PowerShell 7, without extra tools.
#   1. FA-2026-0042 matches its order and is posted in Sage X3.
#   2. FI-2026-0107 is 4 % above the order price: disputed, the buyer is e-mailed, accepts, posted.
param(
  [string]$Gateway = "http://localhost:8080",
  [string]$Keycloak = "http://localhost:8180",
  [int]$TimeoutSeconds = 90
)
$ErrorActionPreference = "Stop"
$demo = Split-Path -Parent $MyInvocation.MyCommand.Path

function Step($text) { Write-Host ""; Write-Host "== $text" -ForegroundColor Cyan }

function Get-Token($user) {
  $body = @{ client_id = "invoice-hub-cli"; grant_type = "password"; username = $user; password = "demo" }
  (Invoke-RestMethod -Method Post -Uri "$Keycloak/realms/invoice-hub/protocol/openid-connect/token" -Body $body).access_token
}

function Send-Invoice($file, $token) {
  $xml = [System.IO.File]::ReadAllBytes((Join-Path $demo "invoices\$file"))
  $headers = @{ Authorization = "Bearer $token" }
  (Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/invoices" -Headers $headers -ContentType "application/xml" -Body $xml).id
}

function Wait-For($description, $token, $path, [scriptblock]$condition) {
  $headers = @{ Authorization = "Bearer $token" }
  for ($i = 0; $i -lt $TimeoutSeconds; $i++) {
    try {
      $answer = Invoke-RestMethod -Uri "$Gateway$path" -Headers $headers
      if (& $condition $answer) { Write-Host "   $description"; return $answer }
    } catch { }
    Start-Sleep -Seconds 1
  }
  throw "$description did not happen within $TimeoutSeconds s"
}

Step "Tokens for the accounts payable clerk and the buyer ACH02"
$apClerk = Get-Token "ap.clerk"
$buyer = Get-Token "buyer.ach02"

Step "1. FA-2026-0042, Cartonnages du Centre SA, order CF26000123"
$first = Send-Invoice "FA-2026-0042.xml" $apClerk
Write-Host "   accepted by invoice-intake, id $first"
$null = Wait-For "matched against the order and the receipt" $apClerk "/api/v1/matches/$first" { param($a) $a.status -in @("MATCHED", "POSTED") }
$posting = Wait-For "posted in Sage X3" $apClerk "/api/v1/postings/$first" { param($a) $a.status -eq "POSTED" }
Write-Host "   Sage X3 document: $($posting.x3DocumentNumber)"

Step "2. FI-2026-0107, Imprimerie Demo SARL, order CF26000124, price 12.90 instead of 12.40"
$second = Send-Invoice "FI-2026-0107.xml" $apClerk
Write-Host "   accepted by invoice-intake, id $second"
$match = Wait-For "disputed: price above the 2 % tolerance" $buyer "/api/v1/matches/$second" { param($a) $a.status -eq "DISPUTED" }
foreach ($d in $match.discrepancies) {
  Write-Host "   - line $($d.lineNumber): $($d.kind), $($d.actual) vs $($d.expected) (+$($d.variancePercent) %)"
}
$null = Wait-For "buyer ACH02 e-mailed" $apClerk "/api/v1/notifications?invoiceId=$second" { param($a) @($a | Where-Object { $_.status -eq "SENT" }).Count -gt 0 }

Step "The buyer accepts the new price"
$decision = @{ decision = "ACCEPT"; comment = "Hausse du prix du film negociee en novembre" } | ConvertTo-Json
$null = Invoke-RestMethod -Method Post -Uri "$Gateway/api/v1/matches/$second/decision" -Headers @{ Authorization = "Bearer $buyer" } -ContentType "application/json" -Body $decision
$posting = Wait-For "posted in Sage X3 after the decision" $apClerk "/api/v1/postings/$second" { param($a) $a.status -eq "POSTED" }
Write-Host "   Sage X3 document: $($posting.x3DocumentNumber)"

Step "Done. E-mails: http://localhost:8025, traces: http://localhost:16686"

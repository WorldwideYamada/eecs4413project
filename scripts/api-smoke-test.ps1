# Tabletop Vault API smoke tests (curl / Invoke-RestMethod)
# Prerequisite: backend running at http://localhost:8080
# Usage:  .\scripts\api-smoke-test.ps1

$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"
$pass = 0
$fail = 0

function Assert-True($condition, $name) {
  if ($condition) {
    Write-Host "PASS  $name" -ForegroundColor Green
    $script:pass++
  } else {
    Write-Host "FAIL  $name" -ForegroundColor Red
    $script:fail++
  }
}

function Invoke-Json {
  param(
    [string]$Method,
    [string]$Url,
    [hashtable]$Headers = @{},
    $Body = $null
  )
  $params = @{
    Method = $Method
    Uri = $Url
    Headers = $Headers
  }
  if ($null -ne $Body) {
    $params.ContentType = "application/json"
    $params.Body = ($Body | ConvertTo-Json -Depth 8 -Compress)
  }
  return Invoke-RestMethod @params
}

Write-Host "=== Tabletop Vault API smoke tests ===" -ForegroundColor Cyan
Write-Host "Base URL: $base`n"

try {
  $items = Invoke-Json -Method GET -Url "$base/api/catalog/items"
  Assert-True ($items.Count -gt 0) "GET /api/catalog/items returns products"
} catch {
  Write-Host "FAIL  Backend not reachable at $base — start it with: cd backend; .\mvnw.cmd spring-boot:run" -ForegroundColor Red
  exit 1
}

$filtered = Invoke-Json -Method GET -Url "$base/api/catalog/items?genre=Strategy&players=4&sort=price_asc"
Assert-True ($filtered.Count -ge 1) "GET catalog filter genre=Strategy players=4"

$detail = Invoke-Json -Method GET -Url "$base/api/catalog/items/bg001"
Assert-True ($detail.name -eq "Catan") "GET /api/catalog/items/bg001"

$meta = Invoke-Json -Method GET -Url "$base/api/catalog/meta"
Assert-True ($meta.genres.Count -gt 0) "GET /api/catalog/meta"

# Guest cart via raw response for X-Guest-Key header
$cartResp = Invoke-WebRequest -Method GET -Uri "$base/api/cart" -UseBasicParsing
$guestKey = $cartResp.Headers["X-Guest-Key"]
Assert-True (-not [string]::IsNullOrWhiteSpace($guestKey)) "GET /api/cart returns X-Guest-Key"

$addHeaders = @{ "X-Guest-Key" = "$guestKey" }
$cart = Invoke-Json -Method POST -Url "$base/api/cart/items" -Headers $addHeaders -Body @{ itemId = "bg001"; quantity = 1 }
Assert-True ($cart.items.Count -ge 1) "POST /api/cart/items (guest)"

$login = Invoke-Json -Method POST -Url "$base/api/auth/login" -Headers $addHeaders -Body @{ username = "alice"; password = "password" }
$token = $login.token
Assert-True (-not [string]::IsNullOrWhiteSpace($token)) "POST /api/auth/login (alice)"

$auth = @{ Authorization = "Bearer $token" }
$me = Invoke-Json -Method GET -Url "$base/api/auth/me" -Headers $auth
Assert-True ($me.username -eq "alice") "GET /api/auth/me"

# Ensure cart has an item for checkout
Invoke-Json -Method POST -Url "$base/api/cart/items" -Headers $auth -Body @{ itemId = "bg001"; quantity = 1 } | Out-Null

$pay = Invoke-Json -Method POST -Url "$base/api/payment/authorize" -Body @{
  cardNumber = "4111111111111111"
  cardExpiry = "12/28"
  cardCvv = "123"
  amount = 59.99
}
Assert-True ($null -ne $pay.approved) "POST /api/payment/authorize"

# Checkout may fail on every 3rd payment internally; retry a few times
$checkoutOk = $false
for ($i = 1; $i -le 5; $i++) {
  try {
    Invoke-Json -Method POST -Url "$base/api/cart/items" -Headers $auth -Body @{ itemId = "bg001"; quantity = 1 } | Out-Null
    $order = Invoke-Json -Method POST -Url "$base/api/orders/checkout" -Headers $auth -Body @{ useSavedInfo = $true }
    if ($order.id) { $checkoutOk = $true; break }
  } catch {
    # payment denied or empty cart — retry
  }
}
Assert-True $checkoutOk "POST /api/orders/checkout (with retry for mock payment)"

$orders = Invoke-Json -Method GET -Url "$base/api/orders/mine" -Headers $auth
Assert-True ($orders.Count -ge 1) "GET /api/orders/mine"

$adminLogin = Invoke-Json -Method POST -Url "$base/api/auth/login" -Body @{ username = "admin"; password = "admin123" }
$adminToken = $adminLogin.token
$adminAuth = @{ Authorization = "Bearer $adminToken" }

$sales = Invoke-Json -Method GET -Url "$base/api/admin/sales" -Headers $adminAuth
Assert-True ($sales.Count -ge 0) "GET /api/admin/sales"

$inv = Invoke-Json -Method GET -Url "$base/api/admin/inventory" -Headers $adminAuth
Assert-True ($inv.Count -gt 0) "GET /api/admin/inventory"

$users = Invoke-Json -Method GET -Url "$base/api/admin/users" -Headers $adminAuth
Assert-True ($users.Count -ge 2) "GET /api/admin/users"

Write-Host "`nResult: $pass passed, $fail failed" -ForegroundColor $(if ($fail -eq 0) { "Green" } else { "Red" })
if ($fail -gt 0) { exit 1 }

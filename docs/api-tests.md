# Tabletop Vault — Backend API Tests

Handout requirement: backend test cases via **Postman**, **curl**, or browser.

## Prerequisites

Use either local backend or the Docker stack. Both expose the API at `http://localhost:8080`.

Local:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Docker (from the project root that contains `docker-compose.yml`):

```powershell
docker compose up --build
```

Base URL: `http://localhost:8080`  
Docker UI: `http://localhost:8088` (same API through the Nginx `/api` proxy)

## Demo accounts

| Username | Password   | Role     |
|----------|------------|----------|
| `alice`  | `password` | Customer |
| `admin`  | `admin123` | Admin    |

## Option A — Postman

1. Open Postman → **Import**
2. Choose `docs/postman/TabletopVault.postman_collection.json`
3. Run folders in order:
   - **1. Catalog**
   - **2. Cart (guest)** (saves `X-Guest-Key`)
   - **3. Auth** (saves customer + admin tokens)
   - **4. Checkout + Payment**
   - **5. Admin**
   - **6. Chat** (public help desk)

Collection variables: `baseUrl`, `token`, `adminToken`, `guestKey`, `itemId`, `customerId`.

## Option B — PowerShell smoke script

With the backend running:

```powershell
cd scripts
.\api-smoke-test.ps1
```

Expected: all checks print `PASS`.

## Option C — curl examples

### Catalog

```bash
curl -s http://localhost:8080/api/catalog/items
curl -s "http://localhost:8080/api/catalog/items?genre=Strategy&players=4&sort=price_asc"
curl -s http://localhost:8080/api/catalog/items/bg001
curl -s http://localhost:8080/api/catalog/meta
```

### Guest cart

```bash
curl -s -D - http://localhost:8080/api/cart
# copy X-Guest-Key from response headers, then:
curl -s -X POST http://localhost:8080/api/cart/items \
  -H "Content-Type: application/json" \
  -H "X-Guest-Key: YOUR_GUEST_KEY" \
  -d "{\"itemId\":\"bg001\",\"quantity\":1}"
```

### Auth

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"alice\",\"password\":\"password\"}"
# use returned token as Bearer for:
curl -s http://localhost:8080/api/auth/me -H "Authorization: Bearer YOUR_TOKEN"
```

### Payment + checkout

```bash
curl -s -X POST http://localhost:8080/api/payment/authorize \
  -H "Content-Type: application/json" \
  -d "{\"cardNumber\":\"4111111111111111\",\"cardExpiry\":\"12/28\",\"cardCvv\":\"123\",\"amount\":59.99}"

curl -s -X POST http://localhost:8080/api/orders/checkout \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"useSavedInfo\":true}"
```

Note: mock payment **denies every 3rd** authorize attempt with  
`Credit Card Authorization Failed.`

### Chat (public)

```bash
curl -s http://localhost:8080/api/chat/suggestions
curl -s -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d "{\"message\":\"What's the cheapest game?\"}"
```

The help widget on the catalog page uses these endpoints. Replies come from the live catalog or known store rules (price, stock, checkout). Guests can call chat without a token.

### Admin

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"admin123\"}"

curl -s "http://localhost:8080/api/admin/sales?customerId=2&itemId=bg001" \
  -H "Authorization: Bearer ADMIN_TOKEN"

curl -s http://localhost:8080/api/admin/inventory \
  -H "Authorization: Bearer ADMIN_TOKEN"

curl -s http://localhost:8080/api/admin/users \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

## Coverage checklist (for the report)

| Area | Endpoints exercised |
|------|---------------------|
| Catalog | list, filter, search, detail, meta |
| Cart | get, add, update qty, remove |
| Auth | login, profile get/update, logout |
| Payment | mock authorize REST service |
| Orders | checkout, purchase history |
| Admin | sales (+ filters), users, inventory |
| Chat | suggestions, ask a catalog/checkout question |

## Expected results

- `200` on successful reads/writes
- `401` without token on protected routes
- `402` / payment failure message when mock payment denies
- `400` when cart qty exceeds inventory

# Tabletop Vault — Design Report

**Course:** EECS 4413 — Building E-Commerce Systems  
**Term:** Winter 2026  
**Project:** Online Niche E-Store  
**Store concept:** Board-game specialty shop (genres, player counts, publishers)  
**Repository:** https://github.com/WorldwideYamada/eecs4413project  

| Document | Version | Date |
|----------|---------|------|
| Design Report | 1.1 | December 2026 |

> **Team:** Fill in legal names / student numbers before submission.  
> Git history currently shows commits under Bradley Mai (`WorldwideYamada`). Add all members below.

| Name | Student number | Role focus |
|------|----------------|------------|
| Bradley Mai | _TBD_ | Full-stack / integration |
| _Member 2_ | _TBD_ | _Frontend / docs / testing_ |
| _Member 3_ | _TBD_ | _Backend / DB / deploy_ |
| _Member 4_ | _TBD_ | _Report / QA_ |

---

## 1. Introduction and goals

This report describes the architecture, data model, APIs, design patterns, testing, and deployment of **Tabletop Vault**, a multi-tier online store for board games, card games, and party games.

The system satisfies the course handout’s required customer and administrator use cases:

- Customer registration, sign-in / sign-out, profile (personal info, card, shipping/billing), and purchase history  
- Catalog browsing with product images, filter (type, publisher, genre, player count), keyword search, and sort (name / price / players)  
- Product detail with description, publisher, price, play time, and **quantity remaining**  
- Shopping cart (add / update / remove) with live totals; guest carts via `X-Guest-Key`  
- Checkout with inventory checks, saved or temporary shipping/billing, **mock payment** (deny every 3rd attempt), order summary, stock decrement, cart clear  
- Admin sales (filter by customer / product / date), inventory CRUD, and customer account editing  

Non-functional goals include a clear front/back separation (React SPA ↔ Spring Boot REST), an explicit **DAO** layer, containerized deployment via Docker Compose, and documented API tests (Postman + curl). Extra UI features in the current build: help chat on the catalog page, dark-mode toggle, and admin inventory price display.

---

## 2. Store concept and domain

**Niche:** tabletop games. Each catalog `Item` carries:

- Standard e-store fields: name, description, category (product type), brand (publisher), price, quantity, image  
- Domain fields: `genre`, `minPlayers`, `maxPlayers`, `playTimeMinutes`, optional `model` (edition/year)

This niche makes filters demo-friendly without complex inventory variants (sizes, SKUs, foil conditions). Runtime seed data (`DataSeeder`) includes titles such as strategy, family, party, and cooperative games with local JPG cover art under `frontend/public/images` so the UI works offline. `database/seed.sql` is a SQL reference of the same catalog; the running app seeds from Java, which also refreshes image URLs to the JPG files.

Demo accounts (seeded):

| Username | Password | Role |
|----------|----------|------|
| `alice` | `password` | Customer |
| `admin` | `admin123` | Admin |

---

## 3. Technology stack

| Layer | Choice | Rationale |
|-------|--------|-----------|
| Frontend | React 19 + Vite + React Router | SPA “view” layer; fast local DX |
| Backend | Java 17 + Spring Boot 4.2 | Course-aligned; MVC + Security + JPA |
| Persistence | Spring Data JPA + DAO interfaces | Handout DAO requirement; portable SQL |
| Local DB | H2 (in-memory, PostgreSQL mode) | Zero-setup development |
| Deploy DB | PostgreSQL 16 | Production-like Docker profile |
| Auth | Bearer tokens + BCrypt | Stateless REST; Spring Security filter |
| Reverse proxy | Nginx (frontend container) | Single origin; `/api` → backend |
| Packaging | Docker Compose | Handout deployment marks; reproducible demo |
| API tests | Postman collection + PowerShell curl script | Documented main-flow and smoke tests |

---

## 4. System architecture

### 4.1 Multi-tier overview

```mermaid
flowchart LR
  Browser["Browser<br/>React SPA"]
  Nginx["Nginx :8088<br/>static + /api proxy"]
  API["Spring Boot :8080<br/>Controllers / Services / DAOs"]
  DB[("PostgreSQL / H2")]

  Browser -->|HTTP JSON| Nginx
  Nginx -->|/api/*| API
  API --> DB
```

**Local development** typically runs Vite (`:5173`/`:5174`) talking directly to Spring Boot (`:8080`) with CORS.  
**Docker demo** serves the production React build from Nginx on **http://localhost:8088**, proxying `/api` to the backend container so the browser uses one origin.

### 4.2 MVC and layered backend

The handout expects MVC with a Web API. We map it as:

| Classic MVC | Our mapping |
|-------------|-------------|
| **View** | React pages/components (catalog, cart, checkout, admin, profile) |
| **Controller** | Spring `@RestController` classes under `/api/...` |
| **Model** | JPA entities + DTOs returned as JSON |
| **Business logic** | `@Service` classes (not controllers) |
| **Data access** | `*Dao` interfaces (Spring Data repositories) |

```mermaid
flowchart TB
  subgraph Frontend
    Pages["Pages / Components"]
    Ctx["AuthContext + api client"]
    Pages --> Ctx
  end

  subgraph Backend
    Ctrl["Controllers"]
    Svc["Services"]
    Dao["DAOs"]
    Ent["Entities"]
    Ctrl --> Svc --> Dao --> Ent
  end

  Ctx -->|REST JSON| Ctrl
  Ent --> DB[(Database)]
```

Frontend routing (`App.jsx`) mirrors use cases: `/`, `/items/:id`, `/cart`, `/checkout`, `/login`, `/register`, `/profile`, `/admin`.

Backend packages:

```
com.eestore
├── controller   # HTTP adapters
├── service      # use-case orchestration
├── dao          # persistence contracts
├── model        # JPA entities
├── dto          # request/response records
├── security     # token store + auth filter
└── config       # security, seeding, profiles
```

This separation keeps controllers thin, makes payment swappable, and makes the DAO pattern visible for marking.

---

## 5. Database design

### 5.1 Logical schema

Reference DDL lives in `database/schema.sql`. Local H2 uses JPA `ddl-auto=update`; Docker Postgres uses the same entity model via profile `application-docker.properties`.

```mermaid
erDiagram
  ADDRESS ||--o| APP_USER : shipping
  ADDRESS ||--o| APP_USER : billing
  APP_USER ||--o| CART : owns
  APP_USER ||--o{ PURCHASE_ORDER : places
  CART ||--o{ CART_ITEM : contains
  ITEM ||--o{ CART_ITEM : referenced
  PURCHASE_ORDER ||--o{ ORDER_ITEM : lines
  ITEM ||--o{ ORDER_ITEM : snapshot

  ADDRESS {
    bigint id PK
    string street
    string city
    string province
    string country
    string zip
    string phone
  }

  APP_USER {
    bigint id PK
    string username UK
    string password_hash
    string first_name
    string last_name
    string email
    string role
    string card_number
    string card_expiry
    string card_cvv
  }

  ITEM {
    string item_id PK
    string name
    string description
    string category
    string brand
    string genre
    int min_players
    int max_players
    int play_time_minutes
    decimal price
    int quantity
    string image_url
  }

  CART {
    bigint id PK
    bigint user_id UK
    string guest_key UK
  }

  CART_ITEM {
    bigint id PK
    bigint cart_id FK
    string item_id FK
    int quantity
  }

  PURCHASE_ORDER {
    bigint id PK
    bigint customer_id FK
    timestamp order_date
    string status
    decimal total_amount
    string payment_ref
  }

  ORDER_ITEM {
    bigint id PK
    bigint order_id FK
    string item_id
    string item_name
    decimal unit_price
    int quantity
  }
```

### 5.2 Design decisions

1. **Cart ownership:** a cart belongs to either a registered `user_id` **or** a `guest_key`, not both. Guests keep shopping before login; checkout requires authentication.  
2. **Order line snapshots:** `order_item` stores `item_name` and `unit_price` at purchase time so history remains correct if catalog prices change later.  
3. **Shipping on the order:** checkout copies shipping fields onto `purchase_order` so fulfillment data is frozen with the sale.  
4. **Addresses:** shipping/billing are separate `address` rows linked from `app_user` (editable on Profile and by Admin).  
5. **Roles:** `CUSTOMER` vs `ADMIN` as a string enum on the user; admin APIs require `ROLE_ADMIN`.

---

## 6. Backend design

### 6.1 Controllers (REST API surface)

| Area | Base path | Key operations |
|------|-----------|----------------|
| Catalog | `/api/catalog` | List/filter/search/sort items; item detail; filter metadata |
| Auth | `/api/auth` | Register, login, logout, get/update profile |
| Cart | `/api/cart` | Get cart; add/update/delete line items |
| Orders | `/api/orders` | Checkout; list my orders |
| Payment | `/api/payment` | `POST /authorize` mock gateway |
| Admin | `/api/admin` | Sales filters; users list/update; inventory CRUD |
| Chat | `/api/chat` | Public help desk: `GET /suggestions`, `POST` a question |

Public endpoints: catalog GET, auth register/login, cart, payment authorize, and chat.  
Authenticated: profile, checkout, order history.  
Admin-only: `/api/admin/**`.

### 6.2 Services (use cases)

- **`CatalogService`** — applies filters (category, brand, genre, players, keyword) and sorting.  
- **`IdentityService`** — register/login with BCrypt; profile updates including addresses/card.  
- **`CartService`** — guest or user cart resolution; merge semantics on identity; quantity validation against stock where appropriate.  
- **`PaymentService`** — isolated mock payment web service (see §8).  
- **`OrderService`** — transactional checkout: stock check → payment → persist order → decrement inventory → clear cart.  
- **`AdminService`** — sales queries, user edits, inventory create/update.  
- **`ChatService`** — catalog/help answers for the store widget; replies use live catalog data or known checkout/account rules.

### 6.3 DAO pattern

Each aggregate has a dedicated DAO interface extending `JpaRepository`, for example `ItemDao`, `UserDao`, `CartDao`, `OrderDao`. Custom JPQL on `ItemDao.search(...)` implements catalog filtering. Services depend on DAOs rather than embedding SQL in controllers — this is the course’s **DAO / data access layer** requirement made explicit.

### 6.4 Domain class sketch

```mermaid
classDiagram
  class User {
    Long id
    String username
    Role role
    Address shipping
    Address billing
  }
  class Item {
    String itemId
    String genre
    int minPlayers
    int maxPlayers
    BigDecimal price
    int quantity
  }
  class Cart {
    User user
    String guestKey
    List~CartItem~ items
  }
  class PurchaseOrder {
    User customer
    Instant orderDate
    BigDecimal totalAmount
    String paymentRef
    List~OrderItem~ items
  }
  User "1" --> "0..1" Address : shipping/billing
  User "1" --> "0..1" Cart
  Cart "1" --> "*" CartItem
  CartItem --> Item
  User "1" --> "*" PurchaseOrder
  PurchaseOrder "1" --> "*" OrderItem
```

---

## 7. Frontend design

### 7.1 Structure

| Path | Responsibility |
|------|----------------|
| `pages/CatalogPage.jsx` | Search, filters, sort, product grid |
| `pages/ProductPage.jsx` | Detail + add to cart |
| `pages/CartPage.jsx` | Line edit/remove, totals |
| `pages/CheckoutPage.jsx` | Saved vs temporary info; place order; refresh profile after success |
| `pages/ProfilePage.jsx` | Personal, card, addresses, order history; reload on open |
| `pages/AdminPage.jsx` | Sales filters, inventory (qty + price), user edit |
| `components/Layout.jsx` | Nav, dark-mode toggle (`localStorage` key `estore_theme`) |
| `components/ChatWidget.jsx` | Help chat on the catalog page (`/api/chat`) |
| `context/AuthContext.jsx` | Session user + login/logout |
| `api/client.js` | `fetch` wrapper: Bearer token + guest key |

### 7.2 Client–server contract

The SPA never talks to the database. All state changes go through JSON REST. The API client:

1. Attaches `Authorization: Bearer <token>` when logged in  
2. Persists and sends `X-Guest-Key` for anonymous carts  
3. Surfaces backend error messages (e.g. payment denied, insufficient stock)

This keeps the **View** replaceable (browser, Postman, or another client) against the same controllers.

---

## 8. Critical flow — checkout and payment

```mermaid
sequenceDiagram
  actor U as Customer
  participant UI as React Checkout
  participant OC as OrderController
  participant OS as OrderService
  participant Pay as PaymentService
  participant DAO as OrderDao / ItemDao

  U->>UI: Confirm checkout
  UI->>OC: POST /api/orders/checkout
  OC->>OS: checkout(user, request)
  OS->>OS: Validate cart + inventory
  OS->>Pay: process(card, amount)
  alt attempt % 3 == 0
    Pay-->>OS: approved=false
    OS-->>UI: 402 Payment Required
  else approved
    Pay-->>OS: paymentRef
    OS->>DAO: save order, decrement stock, clear cart
    OS-->>UI: OrderSummary JSON
  end
```

**Mock payment rule:** `PaymentService` increments an atomic counter and **denies every 3rd** authorize request with message `"Credit Card Authorization Failed."` Successful payments return a `PAY-…` reference stored on the order. The endpoint is also exposed as `POST /api/payment/authorize` so it can be tested as a standalone **payment REST service** (handout bonus-friendly).

Checkout also rejects empty carts and quantities above available inventory before charging.

---

## 9. Security design

| Concern | Approach |
|---------|----------|
| Authentication | Opaque bearer tokens in `TokenStore`; `TokenAuthFilter` loads `AuthUser` |
| Passwords | BCrypt via `PasswordEncoder` |
| Authorization | Spring Security method/HTTP rules; `/api/admin/**` requires `ADMIN` |
| CSRF | Disabled for stateless JWT-style API (SPA uses Authorization header) |
| CORS | Configurable origin patterns for local Vite ports |
| Guest carts | Random guest key header; not privileged beyond cart access |
| Card data | Stored for demo profile/checkout only — **not** PCI-compliant; acceptable for course mock |

Production hardening (HTTPS termination, real JWT signing, vaulted secrets) is out of scope but noted as future work.

---

## 10. Design patterns

### 10.1 Patterns used (four+)

1. **MVC (Model–View–Controller)** — React views; Spring controllers; entity/DTO models.  
2. **DAO (Data Access Object)** — `ItemDao`, `UserDao`, `CartDao`, `OrderDao` isolate persistence.  
3. **Service / Façade** — `OrderService` orchestrates cart, payment, inventory, and order persistence behind one checkout API.  
4. **DTO / Data Transfer Object** — `Dtos` records prevent leaking JPA entities and lazy-loading issues over JSON.  
5. **Front Controller / Filter Chain** — Spring Security + `TokenAuthFilter` as a cross-cutting auth gate.  
6. **Dependency Injection** — Spring constructor injection for testability and loose coupling.  
7. **Repository** (Spring Data) — concrete realization of DAO with query methods / JPQL.

### 10.2 Patterns considered but not used

1. **Full microservices split** (separate deployable payment/catalog services) — payment is a separate *service class and REST endpoint* inside one Spring Boot process; Compose already separates UI/API/DB. Further service splits would complicate marking and ops without changing required behaviour.  
2. **Observer / event bus for inventory alerts** — low-stock UI badges are computed from quantity fields; a pub/sub inventory event bus was unnecessary for the handout scope.  
3. **CQRS** — read/write models would over-engineer a course store with modest query needs.

---

## 11. Testing strategy

### 11.1 Backend API tests (required)

Documented in `docs/api-tests.md`:

| Artifact | Purpose |
|----------|---------|
| `docs/postman/TabletopVault.postman_collection.json` | Importable main-flow collection (catalog → cart → auth → checkout/payment → admin) |
| `scripts/api-smoke-test.ps1` | Automated curl smoke checks (14+ assertions) |

Covered scenarios include listing/filtering catalog, guest cart headers, login token issuance, payment authorize, checkout, and admin sales/inventory access.

### 11.2 Manual UI testing checklist

- Register new user; update profile addresses  
- Browse with genre + player filters; open product; verify stock  
- Guest add-to-cart → login → checkout with saved card  
- After checkout, open Profile and confirm the new order is listed  
- Force payment failure (3rd attempt) and retry  
- Catalog Help chat: ask “What's the cheapest game?”  
- Dark-mode toggle in the top bar  
- Admin: filter sales by customer/date; edit user; adjust inventory; view price

### 11.3 Unit scaffolding

Spring Boot tests include the context load test (`EstoreBackendApplicationTests`) and `ChatServiceTest`, which checks that help answers stay on catalog facts and known store rules. Primary evidence for the handout is the **Postman/curl** suite.

---

## 12. Deployment

### 12.1 Docker Compose topology

Services in `docker-compose.yml`:

| Service | Role | Port |
|---------|------|------|
| `db` | Postgres 16 + volume `pgdata` | internal |
| `backend` | Spring Boot (`SPRING_PROFILES_ACTIVE=docker`) | host `8080` |
| `frontend` | Nginx + built React | host `8088` |

```bash
docker compose up --build
# UI:  http://localhost:8088
# API: http://localhost:8080
```

See `docs/deployment.md` for prerequisites (Docker Desktop, WSL 2 on Windows), stop commands, and TA demo notes.

### 12.2 Local (non-Docker) run

```powershell
# Terminal 1
cd backend; .\mvnw.cmd spring-boot:run

# Terminal 2
cd frontend; npm install; npm run dev
```

---

## 13. Features vs requirements

| Requirement | Status |
|-------------|--------|
| Register / sign in / sign out | Done |
| Profile + purchase history + editable addresses/card | Done |
| Catalog with images, filter, search, sort | Done |
| Product detail + quantity remaining | Done |
| Cart add/edit/remove + live total | Done |
| Checkout inventory check + login gate + mock payment | Done |
| Admin sales / inventory / user management | Done (incl. sales filters + edit user UI) |
| MVC + Web API + DAO | Done |
| Backend tests (Postman/curl) | Done |
| Deployment (Docker Compose) | Done |
| Design report | This document |

### Extras already implemented

- Dedicated **payment REST** endpoint with deterministic deny rule  
- **Guest cart** persistence via `X-Guest-Key`  
- Board-game-specific filters (genre, player count)  
- Dockerized **Postgres** (not only H2) for realistic deployment  
- Documented smoke script for one-command API verification  
- Catalog **help chat** (`/api/chat`) with starter questions  
- **Dark mode** toggle stored in the browser  
- Admin inventory table shows **price** as well as quantity

Optional future extras (not required): wish list, reviews/ratings, sales charts, PDF invoices, email confirmations.

---

## 14. Challenges and lessons learned

1. **Image URLs in seed data** — external Unsplash links broke offline; switched to local assets under the frontend. The current build serves JPG covers (`/images/catan.jpg`, etc.).
2. **Postgres vs H2 query quirks** — catalog search originally risked `LOWER(bytea)` binding issues on Postgres; the DAO now expects pre-lowercased parameters from the service layer.  
3. **Docker on Windows** — Docker Desktop required an up-to-date WSL 2 kernel (`wsl --update`) before the engine would start; documented for graders.  
4. **Port conflicts** — local `spring-boot:run` and Compose both want `:8080`; stop the local server before `docker compose up`.  
5. **GitHub ZIP layout** — Download ZIP unpacks as `eecs4413project-main/eecs4413project-main`. Compose must run in the inner folder that contains `docker-compose.yml`.  
6. **Scope control** — niche (board games) improved demos without expanding inventory complexity (avoided clothing size matrices, card variants, etc.).  
7. **Admin completeness** — early builds listed sales/users without filters/edit forms; finishing those UIs closed a clear marking gap once APIs already existed.

---

## 15. Team contributions

> Replace placeholders with accurate individual work before handing in.

| Member | Contributions |
|--------|----------------|
| Bradley Mai | Project scaffolding; Spring Boot API; React SPA; Docker Compose; API test docs; design report draft |
| _Member 2_ | _e.g. UI polish, seed content, manual test matrix_ |
| _Member 3_ | _e.g. schema review, Postman scenarios, deployment verification_ |
| _Member 4_ | _e.g. report diagrams, meeting notes, demo script_ |

### Meeting log (summary)

| Date | Focus | Outcomes |
|------|-------|----------|
| Late Nov 2026 | Stack + niche | React + Spring Boot; board-game store |
| Nov 26–28 | MVP build | Auth, catalog, cart, checkout, admin shell |
| Nov 28 | Gap close | Admin filters/edit; profile addresses; Postman; Docker |
| Nov 28 | Report | Design document assembled |
| Dec 2026 | Polish + extras | JPG covers, help chat, dark mode, admin price, purchase-history refresh, docs 1.1 |

_(Attach full meeting minutes if the course requires them.)_

---

## 16. Project plan (retrospective)

| Phase | Planned | Actual |
|-------|---------|--------|
| 1. Schema + seed + auth | Early | Completed |
| 2. Catalog + cart + checkout | Mid | Completed |
| 3. Admin + profile polish | Mid–late | Completed |
| 4. API tests | Late | Completed |
| 5. Docker deploy | Late | Completed |
| 6. Design report | Final | Completed (this doc, updated for the December build) |

---

## 17. AI acknowledgement

Generative AI tools (including Cursor agents) were used to accelerate scaffolding of Spring/React boilerplate, Dockerfiles, API test scripts, and drafting of this design report. Team members reviewed, ran, and adapted all generated artifacts. Architecture decisions (board-game niche, DAO layering, mock payment rule, Compose topology) were directed by the team against the EECS 4413 handout. No third-party commercial store codebase was copied wholesale.

---

## 18. How to evaluate (TA checklist)

1. From the folder that contains `docker-compose.yml`: `docker compose up --build` → open http://localhost:8088  
2. Login as `alice` / `password` — browse, filter by genre/players, checkout (retry if every 3rd payment fails), then confirm Profile purchase history  
3. Catalog Help chat — “What's the cheapest game?” should answer from the live catalog  
4. Login as `admin` / `admin123` — sales filters, inventory edit (qty and price column), user edit  
5. Import `docs/postman/TabletopVault.postman_collection.json` or run `scripts/api-smoke-test.ps1` against `:8080`  
6. Review this document + `database/schema.sql` + layered packages under `backend/src/main/java/com/eestore`

---

## Appendix A — Key API examples

```bash
# Catalog filter
curl -s "http://localhost:8080/api/catalog/items?genre=Strategy&players=4&sort=price_asc"

# Login
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"alice\",\"password\":\"password\"}"

# Mock payment
curl -s -X POST http://localhost:8080/api/payment/authorize \
  -H "Content-Type: application/json" \
  -d "{\"cardNumber\":\"4111111111111111\",\"cardExpiry\":\"12/30\",\"cardCvv\":\"123\",\"amount\":49.99}"

# Help chat
curl -s -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d "{\"message\":\"What's the cheapest game?\"}"
```

## Appendix B — Repository map

```
eecs4413project/
├── backend/                 # Spring Boot API
├── frontend/                # React SPA
├── database/                # schema.sql + seed reference
├── docs/
│   ├── design-report.md     # this document
│   ├── api-tests.md
│   ├── deployment.md
│   └── postman/
├── scripts/api-smoke-test.ps1
├── docker-compose.yml
└── README.md
```

## Appendix C — Printing note

This Markdown report is sized for approximately **10–15 pages** when exported to PDF (e.g. VS Code / Typora / Pandoc with default margins, diagrams rendered). Suggested export:

```powershell
# Example if pandoc is installed
pandoc docs/design-report.md -o docs/design-report.pdf --from markdown --resource-path=docs
```

Alternatively, open the file in a Markdown previewer and **Print → Save as PDF**.

---

*End of Design Report — Tabletop Vault / EECS 4413*

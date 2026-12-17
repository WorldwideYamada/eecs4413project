# Tabletop Vault — EECS 4413 E-Store

Board-game online store for EECS 4413 Winter 2026.

- **Frontend:** React (Vite) at `frontend/`
- **Backend:** Spring Boot REST API at `backend/`
- **Database:** H2 in-memory for local dev; SQL reference in `database/`

## Source code and SQL scripts

**Repository:** https://github.com/WorldwideYamada/eecs4413project

**SQL scripts** (in this repo):

- `database/schema.sql`
- `database/seed.sql`

### How to download the source code

Clone with Git:

```bash
git clone https://github.com/WorldwideYamada/eecs4413project.git
cd eecs4413project
```

Or open the repository link above → green **Code** button → **Download ZIP**.

If you submitted a package on eClass instead of (or in addition to) GitHub, write: **submitted on eClass**.

## Quick start

### 1. Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

API: http://localhost:8080

### 2. Frontend

```powershell
cd frontend
npm install
npm run dev
```

App: http://localhost:5173

## Demo accounts

| Username | Password   | Role     |
|----------|------------|----------|
| `alice`  | `password` | Customer |
| `admin`  | `admin123` | Admin    |

## Store features

- Catalog of board / card / party games with images
- Filter by **genre**, **player count**, type, and publisher
- Search + sort by name / price / players
- Product detail shows players, play time, genre, stock
- Cart, checkout, mock payment (denies every 3rd request)
- Admin inventory / sales / users

## Docker deployment

Requires [Docker Desktop](https://www.docker.com/products/docker-desktop/).

```powershell
docker compose up --build
```

Then open **http://localhost:8088** (UI + API via nginx).  
Details: [docs/deployment.md](docs/deployment.md)

## Design report

See **[docs/design-report.md](docs/design-report.md)** (architecture, DB schema, diagrams, APIs, patterns, deployment, testing). Export to PDF for hand-in after filling team names / contributions.

## Backend API tests

See **[docs/api-tests.md](docs/api-tests.md)** for Postman + curl documentation.

```powershell
# With backend running on :8080
.\scripts\api-smoke-test.ps1
```

Import Postman collection: `docs/postman/TabletopVault.postman_collection.json`

## Architecture notes

- MVC + Web API: React ↔ Spring controllers ↔ services ↔ DAOs
- DAO pattern: `ItemDao`, `UserDao`, `CartDao`, `OrderDao`
- Payment REST endpoint: `POST /api/payment/authorize`

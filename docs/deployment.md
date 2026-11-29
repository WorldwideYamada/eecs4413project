# Deployment — Docker Compose

The app runs as three containers:

| Service    | Image / build        | Role                                      |
|------------|----------------------|-------------------------------------------|
| `db`       | Postgres 16          | Persistent database                       |
| `backend`  | Spring Boot jar      | REST API (`SPRING_PROFILES_ACTIVE=docker`)|
| `frontend` | Nginx + React build  | UI on port **8088**, proxies `/api`       |

## Prerequisites

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed and running
- WSL 2 up to date (`wsl --update` if Docker shows “WSL needs updating”)
- From the project root (`eecs4413project`)
- Host port **8080** free (stop local `mvnw spring-boot:run` if needed); UI uses **8088**

## Start

```bash
docker compose up --build
```

First build can take several minutes (Maven + npm).

## Open the app

- Store UI: http://localhost:8088  
- API (optional): http://localhost:8080  

Demo logins: `alice` / `password`, `admin` / `admin123`

## Stop

```bash
docker compose down
```

Remove database volume as well:

```bash
docker compose down -v
```

## How it satisfies the handout

- Multi-tier deploy: front end, back end, and database
- Runnable on other machines with Docker (TA / instructor)
- Nginx reverse-proxies `/api` so the browser uses one public origin

## Cloud alternative (optional)

You can also push the same images to a cloud host (Render, Railway, AWS, etc.) and point a public URL at the frontend. Compose remains the reproducible local/demo path.

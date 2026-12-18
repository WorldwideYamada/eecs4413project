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
- From the project root (the folder that contains `docker-compose.yml`)
- Host port **8080** free (stop local `mvnw spring-boot:run` if needed); UI uses **8088**

## Get the code

Clone:

```bash
git clone https://github.com/WorldwideYamada/eecs4413project.git
cd eecs4413project
```

Or download the GitHub ZIP. Unzipping creates a nested folder:

```text
eecs4413project-main/
  eecs4413project-main/     ← docker-compose.yml is here
    docker-compose.yml
    backend/
    frontend/
```

`cd` into the **inner** folder before running Compose. If you stay in the outer folder, Docker reports `no configuration file provided: not found`.

## Start

```bash
docker compose up --build
```

First build can take several minutes (Maven + npm). Leave the terminal open while you use the site.

## Open the app

- Store UI: http://localhost:8088  
- API (optional): http://localhost:8080  

`8088:80` in `docker-compose.yml` maps Nginx port 80 in the frontend container to port **8088** on your machine. The API container is mapped as `8080:8080`.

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

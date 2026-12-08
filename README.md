# MiniShop 3-Tier

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.2.5](https://img.shields.io/badge/Spring%20Boot-3.2.5-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-build-C71A36?logo=apachemaven&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0%2B-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-build%20%7C%20test%20%7C%20deploy-2088FF?logo=githubactions&logoColor=white)
![AWS](https://img.shields.io/badge/AWS-EC2%20deploy-232F3E?logo=amazonaws&logoColor=white)

A small Java/Spring Boot and MySQL e-commerce practice application with separate frontend and backend containers. GitHub Actions builds and tests the project, publishes both container images to GitHub Container Registry (GHCR), and deploys to EC2 when changes are pushed to `main`.

## Project Overview

MiniShop provides a product catalog, category filtering and search, a browser-session shopping cart, and a demo-only checkout. Products are stored in MySQL. The frontend is plain HTML, CSS, and JavaScript served by Nginx; Nginx forwards `/api/` requests to the Spring Boot backend. Maven also packages the frontend into the backend jar for local, non-container development.

> **Scope:** Checkout is only a UI demonstration. The app does not persist orders, process payments, or provide production-grade authentication or inventory management.

### Technology Stack

| Area | Technologies | Current state |
|---|---|---|
| Frontend | HTML, CSS, JavaScript, Nginx | `frontend/index.html`; served from a separate container, with `/api/` reverse-proxied to backend |
| Backend | Java 17, Spring Boot 3.2.5, Spring Web, Spring Data JPA | Implemented under `backend/` |
| Database | MySQL, MySQL Connector/J | Configured through environment variables; Hibernate updates the schema |
| Containerization | Docker, Docker Compose | Separate frontend/backend images and a MySQL service |
| Cloud | AWS EC2 | Direct SSH-based deployment; EC2 and its secrets must be provisioned by you |
| CI/CD | GitHub Actions, GHCR | Three sequential jobs: build → test/publish images → deploy |

## Architecture

With Docker Compose, the browser reaches the Nginx frontend on host port `80` at [http://localhost](http://localhost). Nginx serves the page and proxies API requests to the backend on the private Compose network. MySQL is not published to a host port.

```text
┌────────────────────┐  http://localhost
│ User's browser     │─────────────────────────────────────┐
└────────────────────┘                                     ▼
                                               ┌────────────────────────┐
                                               │ Nginx frontend :80     │
                                               │ host port :80          │
                                               │ / serves HTML/CSS/JS   │
                                               │ /api/* reverse proxy   │
                                               └────────────┬───────────┘
                                                            │ Compose network
                                           /api/*            ▼
                                               ┌────────────────────────┐
                                               │ Spring Boot backend    │
                                               │ container port :8080   │
                                               └────────────┬───────────┘
                                                            │ JDBC :3306
                                                            ▼
                                               ┌────────────────────────┐
                                               │ MySQL 8.0              │
                                               │ container port :3306   │
                                               │ named volume: mysql_data│
                                               └────────────────────────┘

Local Maven mode (without Compose):
Browser :8080 ──▶ Spring Boot serves both the static frontend and /api ──▶ MySQL :3306
```

The deployment workflow connects to EC2 over SSH. For a production-style setup, put a TLS-enabled ALB or reverse proxy in front of the frontend and keep the database on a private network. Do not expose MySQL to users.

## Directory Structure

This tree reflects the project files currently present. AWS infrastructure is not provisioned by this repository.

```text
minishop-3tier/
├── README.md
├── .dockerignore
├── .env.example
├── .gitignore
├── docker-compose.yml
├── .github/
│   └── workflows/
│       └── ci-cd.yml
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/
│           │   └── com/shop/app/
│           │       ├── Product.java
│           │       ├── ProductController.java
│           │       ├── ProductDataInitializer.java
│           │       ├── ProductRepository.java
│           │       └── ShopApplication.java
│           └── resources/
│               └── application.properties
└── frontend/
    ├── Dockerfile
    ├── index.html
    └── nginx.conf
```

## Prerequisites

For local development:

- **JDK 17** (confirm with `java -version`)
- **Apache Maven 3.6.3 or later** (Maven 3.8+ recommended; confirm with `mvn -version`)
- **MySQL 8.0 or later**, running and reachable by the backend
- A browser; VS Code is optional

For container and EC2 deployment:

- Docker Engine/Desktop with the `docker compose` plugin
- An Ubuntu EC2 instance with Docker Engine and the Docker Compose plugin installed
- SSH access to the EC2 instance, and a GitHub repository with Actions enabled

For local Maven runs, the backend defaults to MySQL at `localhost:3306`, database `shopdb`, and user `root`; its configured fallback password is development-only. For Compose, copy `.env.example` to `.env`: Compose uses a dedicated `minishop` database user and passes the same `DB_PASS` to MySQL and the backend. The MySQL root password is only used to initialize the database container. Change all sample values before use beyond a local practice machine.

## Environment Variables and GitHub Secrets

### Application environment

Spring Boot reads the following application settings from `backend/src/main/resources/application.properties`.

| Variable / setting | Purpose | Example or current default |
|---|---|---|
| `DB_HOST` | MySQL hostname or reachable endpoint | `localhost` for local Maven; `mysql` in Compose |
| `DB_NAME` | Database name | `shopdb` |
| `DB_USER` | MySQL username | `root` for local Maven defaults; `minishop` from `.env.example` in Compose |
| `DB_PASS` | MySQL application password | Set in your untracked `.env`; local properties also define a development-only fallback |
| `SERVER_PORT` | Optional Spring Boot port override supported by Spring's environment binding | `8080` (configured as `server.port`) |
| `MYSQL_ROOT_PASSWORD` | MySQL container initialization password; not used by the app | Set in your untracked `.env` |
| Frontend host port | Host port mapped to the Nginx frontend; fixed by the current Compose mapping | `80` (`80:80`) |
| `BACKEND_IMAGE` / `FRONTEND_IMAGE` | Optional image-name overrides for Compose | `minishop-backend:local` / `minishop-frontend:local` |

Start with `Copy-Item .env.example .env` in PowerShell, then edit `.env` and replace both sample passwords. `.env` is excluded by `.gitignore` and `.dockerignore`. Never commit real passwords, access keys, SSH private keys, or private database endpoints.

### GitHub Actions secrets

The workflow uses the built-in `GITHUB_TOKEN` to publish images. Add the following repository secrets before pushing to `main`; the EC2 machine also needs Docker Compose and a configured `.env` file.

| Secret | Description | Example value (placeholder only) |
|---|---|---|
| `EC2_HOST` | EC2 public DNS name or IP | `<ec2-public-dns-or-ip>` |
| `EC2_USER` | SSH user configured on the instance | `ubuntu` |
| `EC2_SSH_KEY` | Private SSH key contents for that user | Store the private key in Actions Secrets; never in this file |
| `GHCR_USERNAME` | GitHub username that owns the read token | `<github-username>` |
| `GHCR_READ_TOKEN` | Personal access token with `read:packages` and access to both images | Store the token in Actions Secrets; never in this file |

Packages may be private by default. Keep the EC2 `.env` database passwords on the instance; they are not sent from GitHub Actions. Restrict SSH access to a trusted runner IP or use a self-hosted runner; do not open port 22 to the entire internet.

## Deployment and DevOps Practice Stages

### Stage 1: Local Build and Run

1. Start MySQL and ensure the configured user can connect to `shopdb` (or create it).
2. From a terminal at the project root, run:

```powershell
cd .\backend
mvn clean package
java -jar .\target\minishop.jar
```

The first Maven build downloads dependencies. The application starts on port `8080`; open [http://localhost:8080](http://localhost:8080). If using non-default database settings, set environment variables before starting. Example in PowerShell:

```powershell
$env:DB_HOST = "localhost"
$env:DB_NAME = "shopdb"
$env:DB_USER = "root"
$env:DB_PASS = "<your-local-mysql-password>"
java -jar .\target\minishop.jar
```

On the first startup with an empty product table, the application inserts five sample products. Later startups leave existing product data unchanged.

### Stage 2: Build the container images

Both Dockerfiles are present. Build context is the project root because the backend Maven build also packages the frontend, and the frontend image copies its Nginx configuration from there.

```powershell
docker build -f backend/Dockerfile -t minishop-backend:local .
docker build -f frontend/Dockerfile -t minishop-frontend:local .
```

The Compose stack below is the recommended way to run the containers together. The backend is not published directly to the host; the browser reaches it through Nginx at `/api/`.

### Stage 3: Run the application and MySQL with Docker Compose

From the project root, copy and edit the local environment file, then start the services:

```powershell
Copy-Item .env.example .env
# Edit .env and replace the sample password values before continuing.
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

Open [http://localhost](http://localhost). Verify the backend through the Nginx proxy:

```powershell
curl.exe http://localhost/api/products/health
curl.exe http://localhost/api/products
```

Stop the stack while preserving the database volume:

```powershell
docker compose down
```

The Compose file waits for MySQL's health check before starting the backend. Database data persists in the named `mysql_data` volume. `docker compose down -v` also deletes that data; use it only when you intend to reset the database.

### Stage 4: GitHub Actions and direct EC2 deployment

The workflow at `.github/workflows/ci-cd.yml` runs on pushes to `main`. Its three jobs are chained with `needs`:

1. **Build:** package the Java application with tests skipped.
2. **Test:** run Maven tests, then build and push the backend and frontend Docker images to GHCR. Each image gets a `latest` tag and a commit-SHA tag. There are currently no test classes in the project, so add tests as you expand the app.
3. **Deploy:** only after tests and image publication succeed, copy `docker-compose.yml` to EC2, pull the exact commit-SHA images, and restart the Compose stack over SSH.

Before the first push to `main`:

1. Install Docker Engine and Docker Compose on EC2. Make sure the SSH user can run `docker` and `docker compose`.
2. Create `/opt/minishop` on EC2 and make it writable by the SSH deployment user.
3. Create `/opt/minishop/.env` on EC2 with the database settings below. Keep this file on the server; the workflow does not upload database passwords.

```dotenv
DB_NAME=shopdb
DB_USER=minishop
DB_PASS=<a-strong-database-password>
MYSQL_ROOT_PASSWORD=<a-different-strong-root-password>
```

4. Add the five secrets from the table above in **GitHub repository → Settings → Secrets and variables → Actions**. `GHCR_READ_TOKEN` must be a personal access token with `read:packages` and access to the images published by the workflow.
5. Configure the EC2 security group: allow web traffic on port `80` (or use a TLS reverse proxy), and restrict SSH port `22` to trusted source addresses. Do not expose MySQL port `3306` publicly.

After deployment, open `http://<ec2-public-ip>/`. The frontend container proxies `/api/` to the backend. The workflow does not create EC2 resources, configure TLS, or provision RDS; those remain infrastructure setup tasks.

## API Endpoints and Health Check

The UI is served from `/`. In Compose, Nginx routes `/api/products` to the backend service on port `80` at `http://localhost`. For local Maven runs, Spring Boot serves both the UI and API directly on port `8080`.

| Method | Endpoint | Purpose | Example |
|---|---|---|---|
| `GET` | `/api/products` | List all products | `curl.exe http://localhost/api/products` |
| `POST` | `/api/products` | Create a product | See request below |
| `GET` | `/api/products/health` | Basic backend availability check | `curl.exe http://localhost/api/products/health` |

Create a product with curl:

```powershell
curl.exe -X POST http://localhost/api/products `
  -H "Content-Type: application/json" `
  -d '{"name":"Canvas Tote Bag","price":499,"category":"Accessories","description":"A handy everyday carry bag."}'
```

Expected health response:

```text
Backend is UP & Running!
```

This is an application endpoint, not a full readiness check: it does not verify database connectivity or container health. The product API uses wildcard CORS for practice; restrict allowed origins before exposing the service publicly.


# IdeaBridge — Production Deployment Guide

IdeaBridge is a monolithic Java 21 / Spring Boot 3.4.5 application that serves both its REST APIs (`/api/**`) and its HTML/CSS/Vanilla JavaScript frontend (`backend/src/main/resources/static/`) from a single container backed by MySQL 8.x.

## 1. Required Production Environment Variables

| Variable | Required | Default | Production Value / Notes |
| :--- | :---: | :--- | :--- |
| `PORT` | Auto-set by host | `8080` | Injected automatically by Railway / Render (`server.port=${PORT:8080}`) |
| `DB_HOST` | Yes | `localhost` | Cloud MySQL hostname (e.g., Railway `mysql.railway.internal` or external MySQL host) |
| `DB_PORT` | Yes | `3306` | Cloud MySQL port |
| `DB_NAME` | Yes | `ideabridge_db` | Target MySQL database name (e.g., `railway` or `ideabridge_db`) |
| `DB_USERNAME` | Yes | `ideabridge_user` | Dedicated MySQL user with privileges on `DB_NAME` |
| `DB_PASSWORD` | Yes | *(none)* | Secret MySQL password (set only in cloud secret/env settings; never commit) |
| `DB_USE_SSL` | Recommended | `false` | Set `true` for external TLS-required MySQL providers (Render + external MySQL); `false` or `true` as supported on Railway private network |
| `SESSION_COOKIE_SECURE` | Yes (HTTPS) | `false` | **Must be `true` in production HTTPS** so `JSESSIONID` is marked `Secure` |
| `FRONTEND_URL` | Optional | `http://localhost:5173` | Set to your public HTTPS URL (e.g., `https://ideabridge.up.railway.app`) |
| `JPA_SHOW_SQL` | Optional | `false` | Keep `false` in production to avoid verbose SQL logging |
| `SESSION_TIMEOUT` | Optional | `30m` | HTTP session idle timeout |

## 2. Database Migrations (`V001`–`V004`)

Hibernate schema generation is intentionally disabled (`spring.jpa.hibernate.ddl-auto=none`) and Flyway is not used. Before opening the app to users on a fresh cloud MySQL instance, apply the existing SQL scripts in strict order:

1. `database/migrations/V001__create_users_table.sql`
2. `database/migrations/V002__create_ideas_table.sql`
3. `database/migrations/V003__create_evaluations_table.sql`
4. `database/migrations/V004__platform_moderation.sql`

## 3. Health Check

- **Endpoint:** `GET /api/health`
- **Expected HTTP 200 JSON:** `{"status":"UP","application":"IdeaBridge"}`

## 4. Recommended Platform: Railway (Java/Docker + Built-In MySQL)

1. Push your repository to GitHub (after reviewing changes).
2. Create a new Railway project and add a **MySQL** service.
3. Apply `V001`–`V004` against the Railway MySQL database using Railway's MySQL connection string.
4. Add a new service from your GitHub repository and set **Root Directory** to `backend`.
5. Railway automatically detects `backend/Dockerfile` and `backend/railway.toml`.
6. Map the environment variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` referencing Railway MySQL variables, plus `SESSION_COOKIE_SECURE=true` and `FRONTEND_URL`).
7. Generate a public domain in Railway Networking and verify `GET https://<your-domain>/api/health`.

## 5. Alternative Platform: Render (Docker) + External MySQL

1. Provision a MySQL 8.x database on an external provider (e.g., Aiven for MySQL or TiDB Cloud) and apply `V001`–`V004`.
2. In Render, create a new **Web Service** (or Blueprint using `render.yaml`) connected to your GitHub repo with Root Directory `backend` and Dockerfile `./Dockerfile`.
3. Configure `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `DB_USE_SSL=true`, `SESSION_COOKIE_SECURE=true`, and `FRONTEND_URL`.
4. Deploy and verify `GET https://<your-service>.onrender.com/api/health`.

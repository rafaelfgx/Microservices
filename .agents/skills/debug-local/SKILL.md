---
name: debug-local
description: Run the system locally, authenticate, call APIs, and inspect infrastructure. Use when running or debugging outside tests.
---

# Debug Local

## Start

Full and Dev modes: `readme.md` → Run (Dev starts infrastructure, `parent`, `starter`, authservice, configurationservice, notificationservice).

- Infrastructure only: `docker compose -f .docker/docker-compose.yaml up --detach --remove-orphans`
- One service: `mvn -f <service> spring-boot:run` (after installing `parent` and `starter`)

## Authenticate

```http
POST http://localhost:8010/auth
Content-Type: application/json

{ "login": "admin", "password": "P@$$w0rd" }
```

Send `Authorization: Bearer <accessToken>`. Users: `admin` (`admin` role) and `user`, both `P@$$w0rd`. Service tokens: client credentials at `http://localhost:8005/realms/default/protocol/openid-connect/token` with client id and secret `<service>`.

## Call

- Direct: `http://localhost:<port>`; Kong: `http://localhost:8000/<service>`; Swagger UI: `/`

## Inspect

Admin UIs and credentials: `readme.md` → Tools. Also: Kong Admin API `http://localhost:8001`, MongoDB `localhost:27017` (admin / password), Redis `localhost:6379` (password), Kafka `localhost:9092`.

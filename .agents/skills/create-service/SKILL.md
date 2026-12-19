---
name: create-service
description: Scaffold a new microservice (pom, Application, application.yml, tests, Docker Compose, Kong, Keycloak client, CI, docs). Use when adding a service module.
---

# Create Service

1. Copy `pom.xml` from an existing service and change the `artifactId` (the root `lombok.config` applies to every module).
2. Create `com.company.<service>.Application` with `@SpringBootApplication`, preceded by `@ConfigurationPropertiesScan` only when the service declares `@ConfigurationProperties`.
3. Create `src/main/resources/application.yml`:

    ```yaml
    spring:
        config:
            import: classpath:starter.yml
    ---
    server:
        port: <port>
    spring:
        application:
            name: <service>
    ```

4. Copy `src/test/java/com/company/<service>/shared/` from an existing service.
5. Register the service in:
    - `.docker/docker-compose.yaml`: `*service`, `*build` and `*environment` anchors, `NAME`, `PORT`, ports `"<port + 1000>:<port>"`.
    - `.docker/kong.yml`: `url: http://<service>:<port>`, route `/<service>`.
    - `.docker/keycloak.json`: client `<service>` with secret `<service>` and a service account with the `system` role.
    - `.github/workflows/build.yaml`: `modules` matrix.
    - `AGENTS.md` modules table and `readme.md` service section.

## Rules

- Names end with `service`; the port is the next free one, incrementing by 5.
- Each dependency on another service needs `spring.http.serviceclient.<service>.base-url` in `application.yml`, plus `SPRING_HTTP_SERVICECLIENT_<SERVICE>_BASE_URL` and `depends_on` in Docker Compose.

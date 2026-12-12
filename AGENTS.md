# AGENTS.md

Event-driven microservices in Java and Spring Boot: independent Maven modules (no aggregator POM), MongoDB, Kafka with a transactional outbox, Redis, Keycloak, and Kong.

## Rules

Mandatory for all work, in `.agents/rules/`:

- [Role](.agents/rules/role.md)
- [Principles](.agents/rules/principles.md)
- [Structure](.agents/rules/structure.md)
- [Code Style](.agents/rules/code-style.md)
- [Dependencies](.agents/rules/dependencies.md)
- [Dependency Injection](.agents/rules/dependency-injection.md)
- [Testability](.agents/rules/testability.md)
- [Performance](.agents/rules/performance.md)
- [Anti Patterns](.agents/rules/anti-patterns.md)
- [API Design](.agents/rules/api-design.md)
- [Security](.agents/rules/security.md)
- [Java](.agents/rules/java.md)
- [Output](.agents/rules/output.md)

## Skills

In `.agents/skills/`:

- [create-service](.agents/skills/create-service/SKILL.md) — Scaffold a new service
- [add-feature](.agents/skills/add-feature/SKILL.md) — Add a persistence feature
- [add-endpoint](.agents/skills/add-endpoint/SKILL.md) — Add a REST endpoint
- [add-kafka-flow](.agents/skills/add-kafka-flow/SKILL.md) — Publish or consume events and send emails
- [write-tests](.agents/skills/write-tests/SKILL.md) — Write tests with 100% coverage
- [use-starter](.agents/skills/use-starter/SKILL.md) — Use or extend the starter
- [debug-local](.agents/skills/debug-local/SKILL.md) — Run, authenticate, call, and inspect locally

## Modules

| Module               | Port | Purpose                                                                                 |
| -------------------- | ---- | --------------------------------------------------------------------------------------- |
| parent               | —    | Parent POM: versions, shared dependencies, plugins, JaCoCo                              |
| starter              | —    | Shared auto-configuration used by all services                                          |
| authservice          | 8010 | Keycloak facade: authentication and user management                                     |
| configurationservice | 8015 | Configuration CRUD, published to a Redis stream read by the starter                     |
| notificationservice  | 8020 | Sends emails from Mustache templates                                                    |
| customerservice      | 8025 | Customer CRUD with OTP verification; manages users in authservice                       |
| productservice       | 8030 | Product CRUD                                                                            |
| orderservice         | 8035 | Orders                                                                                  |
| paymentservice       | 8040 | Payments                                                                                |

In Docker each service is exposed on port + 1000 and through Kong at `http://localhost:8000/<service>`.

## Kafka Topics

| Topic               | Producer                     | Consumer             |
| ------------------- | ---------------------------- | -------------------- |
| orders.created      | orderservice                 | paymentservice       |
| payments.approved   | paymentservice               | orderservice         |
| payments.canceled   | paymentservice               | orderservice         |
| configurations      | configurationservice         | configurationservice |
| notifications.email | authservice, customerservice | notificationservice  |

## Build and Test

`parent` and `starter` MUST be installed before building a service, and `starter` reinstalled after any change. Every task ends by running `clean verify` on each changed service. Tests need Docker (Testcontainers).

```bash
mvn -f parent clean install
mvn -f starter clean install
mvn -f <service> clean verify
```

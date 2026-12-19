---
name: use-starter
description: Consume or extend shared starter capabilities, including clients for other services. Use before implementing any cross-cutting concern.
---

# Use Starter

Check `starter/src/main/java/com/company/starter/` first and never reimplement what exists: mediator, outbox, notification, otp, clients, resilience, exception, validators, logging, configuration, cryptography, filters.

`otp` and `outbox` (with `notification`, which writes to the outbox) are opt-in: enable them only in the services that use them with `otp.enabled: true` and `outbox.enabled: true` in `application.yml`. Each class of these features carries `@ConditionalOnProperty("<feature>.enabled")`, and their Mongo indexes are created by their initializers, not by `@CompoundIndex`, so disabled services get no collections.

## Add a Client for a Service

1. `clients/<service>/<Service>Client`: `@ClientRegistrationId("default")` `@HttpExchange` interface returning `ResponseEntity`.
2. `clients/<service>/<Service>Ambassador`: `@ConditionalOnProperty("spring.http.serviceclient.<service>.base-url") @ImportHttpServices(group = "<service>", types = <Service>Client.class) @DefaultConcurrencyLimit @DefaultRetryable @RequiredArgsConstructor @Component`, delegating to the client.
3. Contracts in `clients/<service>/dtos/`.
4. Mock `<Service>Client` as a `@Primary` bean in each consumer's `SpringBootTestConfiguration`.

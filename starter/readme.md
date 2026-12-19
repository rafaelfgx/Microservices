# Starter

Shared Spring Boot auto-configuration for all services: security, error handling, validation, mediator, service clients, resilience, logging, OpenAPI, observability, and MongoDB, Redis, and Kafka defaults. Outbox, notifications, and OTP are opt-in.

## Getting Started

Install `parent` and `starter`, and reinstall the starter after every change:

```bash
mvn -f parent clean install
mvn -f starter clean install
```

Use `parent` as the service's parent and `starter` as a dependency:

```xml
<parent>
    <groupId>com.company</groupId>
    <artifactId>parent</artifactId>
    <version>1.0.0</version>
    <relativePath/>
</parent>
<dependencies>
    <dependency>
        <groupId>com.company</groupId>
        <artifactId>starter</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

Import `starter.yml` and set the application name:

```yaml
spring:
    config:
        import: classpath:starter.yml
---
spring:
    application:
        name: <service>
```

`spring.application.name` is used as the MongoDB database, Kafka client id and consumer group, Redis key prefix, OpenAPI title, OAuth2 client credentials, and metric tag.

Defaults target the local infrastructure in `.docker/docker-compose.yaml` and can be overridden with the standard Spring environment variables.

## Capabilities

| Capability | Package | Activation |
| --- | --- | --- |
| Cryptography | `cryptography` | `cryptography.password` |
| Dynamic configuration | `configuration` | Always |
| Errors | `exception` | Always |
| Logging | `logging` | `@CustomLog` |
| Mediator | `mediator` | Always |
| Notifications | `notification` | `outbox.enabled: true` |
| OTP | `otp` | `otp.enabled: true` |
| Outbox | `outbox` | `outbox.enabled: true` |
| Request context | `filters` | Always |
| Resilience | `resilience` | Annotations |
| Security | `configurations` | Always |
| Service clients | `clients` | `spring.http.serviceclient.<group>.base-url` |
| Validation | `validators` | Always |

Disabled opt-in capabilities create no beans and no collections.

## Cryptography

`CryptographyService` provides AES-GCM encryption with a per-value salt. Supply `cryptography.password` through an environment variable or secret.

```java
final var salt = cryptographyService.salt();
final var encrypted = cryptographyService.encrypt(value, salt);
final var decrypted = cryptographyService.decrypt(encrypted, salt);
```

## Dynamic Configuration

`ConfigurationService` reads runtime configuration from the Redis stream `configurations` and updates without restart.

```java
final var value = configurationService.getInteger("<id>").orElse(10);
```

## Errors

`GlobalExceptionHandler` returns RFC 9457 `ProblemDetail` responses and logs only `5xx`:

| Exception | Status |
| --- | --- |
| `ApplicationException` | Status of the `ApplicationError` |
| Validation exceptions | `400` |
| `AccessDeniedException` | `403` |
| `DuplicateKeyException` | `409` |
| `HttpClientErrorException` | Original status and body |
| `HttpServerErrorException`, `ResourceAccessException` | `502` |
| Other exceptions | `500` |

Declare service errors as an enum implementing `ApplicationError`:

```java
@Getter
@RequiredArgsConstructor
public enum Error implements ApplicationError {
    NOT_FOUND(HttpStatus.NOT_FOUND, "Not found");

    private final HttpStatus status;
    private final String message;
}
```

```java
throw Error.NOT_FOUND.exception();
```

## Logging

`@CustomLog` injects a structured logger, configured in the root `lombok.config`:

```java
log.at().info().marker("<marker>").message("<message>").attribute("<key>", value).log();
```

## Mediator

Decouples controllers from use cases. Each use case is a bean implementing one of the handler interfaces:

| Interface | Signature | Mediator Call |
| --- | --- | --- |
| `Handler` | `void handle()` | `mediator.handle(Handler.class)` |
| `RequestHandler<Request>` | `void handle(Request)` | `mediator.handleRequest(Handler.class, request)` |
| `ResponseHandler<Response>` | `Response handle()` | `mediator.handleResponse(Handler.class)` |
| `RequestResponseHandler<Request, Response>` | `Response handle(Request)` | `mediator.handle(Handler.class, request)` |

- Requests are records, validated before dispatch; a violation returns `400`.
- Handlers are resolved by their target class, so `@Transactional` proxies are supported.
- `IdRequest(UUID id)` covers operations that take only an id.

```java
@RequiredArgsConstructor
@Component
public class GetExampleHandler implements RequestResponseHandler<IdRequest, ResponseEntity<ExampleResponse>> {
    private final ExampleRepository repository;

    @Override
    public ResponseEntity<ExampleResponse> handle(final IdRequest request) {
        return ResponseEntity.of(repository.findById(request.id(), ExampleResponse.class));
    }
}
```

```java
@GetMapping("{id}")
public ResponseEntity<ExampleResponse> get(@PathVariable final UUID id) {
    return mediator.handle(GetExampleHandler.class, new IdRequest(id));
}
```

## Notifications

`NotificationService` publishes email events through the outbox to `notifications.email`, consumed by notificationservice. It requires `outbox.enabled: true` and an active transaction.

```java
notificationService.otp(new OtpEmailRequest(recipient, otp));
```

- Each message is an `EmailEvent(template, recipient, variables)`.
- Templates are Mustache files in notificationservice (`templates/<template>.html`), and the `<title>` is the subject.
- To add an email, add a method to `NotificationService` that saves a new `EmailEvent`, then add the template.

## OTP

Generates and validates one-time passwords, stored as hashes with expiration and limited attempts.

```java
final var otp = otpService.generate(new GenerateOtpRequest(type, key));
otpService.validate(new ValidateOtpRequest(type, key, code));
```

Annotate validating handlers with `@Transactional(noRollbackFor = ApplicationException.class)` so consumed attempts are not rolled back.

## Outbox

Publishes Kafka messages in the same MongoDB transaction as the data change. A scheduler sends pending messages, deletes sent ones, and retries failures up to `outbox.attempts`.

```java
@Transactional
public void handle(final ExampleRequest request) {
    final var entity = repository.save(mapper.toEntity(request));
    outboxService.save("<topic>", entity.getId().toString(), mapper.toEvent(entity));
}
```

## Resilience

| Annotation | Behavior |
| --- | --- |
| `@DefaultRetryable` | Retries transient failures with exponential backoff and jitter |
| `@DefaultConcurrencyLimit` | Limits concurrent calls |

## Security

Every service is an OAuth2 resource server validating Keycloak JWTs.

- Public paths: `/`, `/actuator/health/**`, `/v3/api-docs/**`, `/swagger-ui/**`, `/public/**`.
- Other paths require the realm role `admin` or `system`.
- Additional rules are declared in a `Customizer<AuthorizationManagerRequestMatcherRegistry>` bean, applied before the default rule.
- `SubjectFilter` adds `subject.id` and `subject.name` to the MDC.

## Service Clients

Services call each other through `@HttpExchange` interfaces authenticated with client credentials. A client is enabled by its group base URL:

```yaml
spring:
    http:
        serviceclient:
            <group>:
                base-url: http://localhost:<port>
```

To add a client, create in `clients/<service>/`:

- `<Service>Client`: `@HttpExchange` interface with `@ClientRegistrationId("default")`.
- `<Service>Ambassador`: component that delegates to the client with resilience.
- `dtos/`: contracts.

```java
@ConditionalOnProperty("spring.http.serviceclient.<service>.base-url")
@ImportHttpServices(group = "<service>", types = <Service>Client.class)
@DefaultConcurrencyLimit
@DefaultRetryable
@RequiredArgsConstructor
@Component
public class <Service>Ambassador {
    private final <Service>Client client;
}
```

## Validation

Bean Validation runs on requests, MongoDB saves, Kafka payloads annotated with `@Valid`, and outbox events. Custom constraints:

| Annotation | Rule |
| --- | --- |
| `@Password` | At least 10 characters with uppercase, lowercase, digit, and symbol |
| `@Username` | Must not contain `@` |

## Properties

| Property | Default | Description |
| --- | --- | --- |
| `cryptography.password` | — | Enables `CryptographyService` |
| `otp.attempts` | `3` | Validation attempts per code |
| `otp.enabled` | `false` | Enables OTP |
| `otp.expiration` | `5m` | Code lifetime |
| `otp.length` | `6` | Number of digits |
| `outbox.attempts` | `10` | Maximum send attempts per message |
| `outbox.delay` | `5s` | Interval between scheduler runs |
| `outbox.enabled` | `false` | Enables outbox and notifications |
| `outbox.limit` | `1000` | Messages claimed per run |
| `outbox.lock` | `30s` | Claim lock and send timeout |
| `resilience.concurrency.limit` | `100` | Maximum concurrent calls |
| `resilience.retry.delay` | `250` | Initial backoff in milliseconds |
| `resilience.retry.jitter` | `100` | Random jitter in milliseconds |
| `resilience.retry.max-delay` | `2500` | Maximum backoff in milliseconds |
| `resilience.retry.max-retries` | `2` | Retries after the first call |
| `resilience.retry.multiplier` | `2` | Backoff multiplier |

## Extending

Add a capability only when more than one service needs it:

- Keep it in its own package.
- Make it opt-in with `@ConditionalOnProperty("<feature>.enabled")` and defaults in `starter.yml`.
- Expose settings as validated `@ConfigurationProperties` records.
- Keep 100% coverage and run `clean verify` on every affected service.

# Microservices

### The pinnacle of microservices architecture!

<br/>

![](https://repository-images.githubusercontent.com/984733323/b5fcfe7d-223f-4b80-83c8-2c745737c0f5)

## Ebooks

<table>
    <tr>
        <td>
            <a href="https://hotmart.com/product/microservices/X102617285D">
                <img src="https://github.com/rafaelfgx/rafaelfgx/blob/main/images/microservices-en.png" />
            </a>
        </td>
        <td>
            <a href="https://hotmart.com/pt-br/marketplace/produtos/microservices/A102616752Q">
                <img src="https://github.com/rafaelfgx/rafaelfgx/blob/main/images/microservices-pt.png" />
            </a>
        </td>
    </tr>
</table>

## Architecture, Design and Principles

- [Screaming Architecture](https://blog.cleancoder.com/uncle-bob/2011/09/30/Screaming-Architecture.html)
- [Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Event-Driven Architecture](https://martinfowler.com/articles/201701-event-driven.html)
- [Clean Code](https://www.oreilly.com/library/view/clean-code-a/9780136083238)
- [Domain-Driven Design](https://martinfowler.com/bliki/DomainDrivenDesign.html)
- [SOLID Principles](https://blog.cleancoder.com/uncle-bob/2020/10/18/Solid-Relevance.html)
- [Test Pyramid](https://martinfowler.com/bliki/TestPyramid.html)

## Patterns

| Pattern | Implementation | Example |
|---|---|---|
| [Ambassador](https://java-design-patterns.com/patterns/ambassador) | Wraps a remote HTTP client with retry and concurrency limit | [AuthAmbassador](starter/src/main/java/com/company/starter/clients/auth/AuthAmbassador.java) |
| [Anti-Corruption Layer](https://java-design-patterns.com/patterns/anti-corruption-layer) | Isolates the Keycloak model and translates it into the service's own model | [KeycloakService](authservice/src/main/java/com/company/authservice/keycloak/KeycloakService.java) |
| [API Gateway](https://java-design-patterns.com/patterns/microservices-api-gateway) | Routes external requests to each service through Kong | [kong.yml](.docker/kong.yml) |
| [Bulkhead](https://java-design-patterns.com/patterns/microservices-bulkhead) | Isolates calls to a dependency with a concurrency limit so it cannot exhaust resources | [DefaultConcurrencyLimit](starter/src/main/java/com/company/starter/resilience/DefaultConcurrencyLimit.java) |
| [Caching](https://java-design-patterns.com/patterns/caching) | Keeps data in memory, refreshed when changes are published, to avoid repeated lookups | [ConfigurationService](starter/src/main/java/com/company/starter/configuration/ConfigurationService.java) |
| [Command](https://java-design-patterns.com/patterns/command) | Represents each operation as a request object executed by a dedicated handler | [CreateProductHandler](productservice/src/main/java/com/company/productservice/product/handlers/CreateProductHandler.java) |
| [Command Query Responsibility Segregation (CQRS)](https://java-design-patterns.com/patterns/command-query-responsibility-segregation) | Separates write and read handlers, with read handlers returning projections | [configurationservice.configuration.handlers](configurationservice/src/main/java/com/company/configurationservice/configuration/handlers/) |
| [Converter](https://java-design-patterns.com/patterns/converter) | Converts requests to domain objects and domain objects to events with MapStruct | [OrderMapper](orderservice/src/main/java/com/company/orderservice/order/OrderMapper.java) |
| [Data Transfer Object (DTO)](https://java-design-patterns.com/patterns/data-transfer-object) | Carries data between services as validated and normalized records | [SaveUserRequest](starter/src/main/java/com/company/starter/clients/auth/dtos/SaveUserRequest.java) |
| [Dependency Injection](https://java-design-patterns.com/patterns/dependency-injection) | Injects dependencies through constructors with `@RequiredArgsConstructor` | [OutboxService](starter/src/main/java/com/company/starter/outbox/OutboxService.java) |
| [Domain Model](https://java-design-patterns.com/patterns/domain-model) | Keeps business rules and state transitions inside entities | [Order](orderservice/src/main/java/com/company/orderservice/order/domains/Order.java) |
| [Dynamic Proxy](https://java-design-patterns.com/patterns/dynamic-proxy) | Generates the HTTP client at runtime from an `@HttpExchange` interface | [AuthClient](starter/src/main/java/com/company/starter/clients/auth/AuthClient.java) |
| [Event-Driven Architecture](https://java-design-patterns.com/patterns/event-driven-architecture) | Integrates services through Kafka events | [EmailEventHandler](notificationservice/src/main/java/com/company/notificationservice/email/EmailEventHandler.java) |
| [Execute Around](https://java-design-patterns.com/patterns/execute-around) | Opens and closes the MDC context around the request with try-with-resources | [SubjectFilter](starter/src/main/java/com/company/starter/filters/SubjectFilter.java) |
| [Facade](https://java-design-patterns.com/patterns/facade) | Hides the outbox and event creation behind a simple interface | [NotificationService](starter/src/main/java/com/company/starter/notification/NotificationService.java) |
| [Factory](https://java-design-patterns.com/patterns/factory) | Creates loggers without exposing their implementation | [ApplicationLoggerFactory](starter/src/main/java/com/company/starter/logging/ApplicationLoggerFactory.java) |
| [Feature Toggle](https://java-design-patterns.com/patterns/feature-toggle) | Enables and disables outbox and OTP through properties | [starter.yml](starter/src/main/resources/starter.yml) |
| [Fluent Interface](https://java-design-patterns.com/patterns/fluent-interface) | Chains method calls to build log entries | [ApplicationLogger](starter/src/main/java/com/company/starter/logging/ApplicationLogger.java) |
| [Health Check](https://java-design-patterns.com/patterns/health-check) | Exposes the service health through `/actuator/health` | [starter.yml](starter/src/main/resources/starter.yml) |
| [Idempotent Consumer](https://java-design-patterns.com/patterns/microservices-idempotent-consumer) | Ignores already processed events with an existence check before saving | [OrderCreatedEventHandler](paymentservice/src/main/java/com/company/paymentservice/payment/handlers/OrderCreatedEventHandler.java) |
| [Immutable](https://java-design-patterns.com/patterns/immutable) | Replaces unmodifiable collections atomically instead of mutating them | [ConfigurationService](starter/src/main/java/com/company/starter/configuration/ConfigurationService.java) |
| [Intercepting Filter](https://java-design-patterns.com/patterns/intercepting-filter) | Intercepts each request to extract the authenticated user before it reaches the controller | [SubjectFilter](starter/src/main/java/com/company/starter/filters/SubjectFilter.java) |
| [Layered Architecture](https://java-design-patterns.com/patterns/layered-architecture) | Organizes the flow into controller, handler and repository layers | [configurationservice.configuration](configurationservice/src/main/java/com/company/configurationservice/configuration/) |
| [Lockable Object](https://java-design-patterns.com/patterns/lockable-object) | Claims records with `lockId` and `lockExpiration` so only one instance processes them | [OutboxSchedulerRepository](starter/src/main/java/com/company/starter/outbox/OutboxSchedulerRepository.java) |
| [Log Aggregation](https://java-design-patterns.com/patterns/microservices-log-aggregation) | Ships container logs to Elasticsearch through Filebeat | [filebeat.yml](.docker/filebeat.yml) |
| [Mediator](https://java-design-patterns.com/patterns/mediator) | Dispatches requests from controllers to handlers through a single entry point | [Mediator](starter/src/main/java/com/company/starter/mediator/Mediator.java) |
| [Messaging](https://java-design-patterns.com/patterns/microservices-messaging) | Consumes events asynchronously from Kafka topics | [PaymentApprovedEventHandler](orderservice/src/main/java/com/company/orderservice/order/handlers/PaymentApprovedEventHandler.java) |
| [Model-View-Controller (MVC)](https://java-design-patterns.com/patterns/model-view-controller) | Exposes REST endpoints through Spring MVC controllers | [OrderController](orderservice/src/main/java/com/company/orderservice/order/OrderController.java) |
| [Observer](https://java-design-patterns.com/patterns/observer) | Reacts to retry events published by Spring | [RetryLogger](starter/src/main/java/com/company/starter/resilience/RetryLogger.java) |
| [Polling Publisher-Subscriber](https://java-design-patterns.com/patterns/polling-publisher) | Polls the outbox periodically and publishes pending events to Kafka | [OutboxScheduler](starter/src/main/java/com/company/starter/outbox/OutboxScheduler.java) |
| [Proxy](https://java-design-patterns.com/patterns/proxy) | Wraps beans in AOP proxies that add retry and concurrency limit | [starter.resilience](starter/src/main/java/com/company/starter/resilience/) |
| [Publish-Subscribe](https://java-design-patterns.com/patterns/publish-subscribe) | Subscribes to messages published on a Redis stream | [starter.configuration](starter/src/main/java/com/company/starter/configuration/) |
| [Registry](https://java-design-patterns.com/patterns/registry) | Registers handlers in a map keyed by class | [Mediator](starter/src/main/java/com/company/starter/mediator/Mediator.java) |
| [Repository](https://java-design-patterns.com/patterns/repository) | Abstracts MongoDB access behind an interface with derived queries | [OrderRepository](orderservice/src/main/java/com/company/orderservice/order/OrderRepository.java) |
| [Retry](https://java-design-patterns.com/patterns/retry) | Retries transient errors with exponential backoff and jitter | [DefaultRetryable](starter/src/main/java/com/company/starter/resilience/DefaultRetryable.java) |
| [Saga](https://java-design-patterns.com/patterns/saga) | Coordinates a distributed transaction through event choreography, with compensation on failure | [orderservice.order.handlers](orderservice/src/main/java/com/company/orderservice/order/handlers/) |
| [Separated Interface](https://java-design-patterns.com/patterns/separated-interface) | Separates the public interface from its package-private implementation | [starter.logging](starter/src/main/java/com/company/starter/logging/) |
| [Step Builder](https://java-design-patterns.com/patterns/step-builder) | Enforces the call order level → marker → message → log through step interfaces | [ApplicationLogger](starter/src/main/java/com/company/starter/logging/ApplicationLogger.java) |
| [Template Method](https://java-design-patterns.com/patterns/template-method) | Overrides the `handleExceptionInternal` hook of the base exception flow | [GlobalExceptionHandler](starter/src/main/java/com/company/starter/exception/GlobalExceptionHandler.java) |
| [Template View](https://java-design-patterns.com/patterns/templateview) | Renders email HTML from Mustache templates | [otp.html](notificationservice/src/main/resources/templates/otp.html) |
| [Thread-Specific Storage](https://java-design-patterns.com/patterns/thread-specific-storage) | Stores request data in the thread's MDC | [SubjectFilter](starter/src/main/java/com/company/starter/filters/SubjectFilter.java) |
| [Throttling](https://java-design-patterns.com/patterns/throttling) | Blocks calls that exceed the configured concurrency limit | [DefaultConcurrencyLimit](starter/src/main/java/com/company/starter/resilience/DefaultConcurrencyLimit.java) |
| [Transactional Outbox](https://java-design-patterns.com/patterns/transactional-outbox) | Saves events in the same transaction as entity changes for later publishing | [CreateOrderHandler](orderservice/src/main/java/com/company/orderservice/order/handlers/CreateOrderHandler.java) |
| [Value Object](https://java-design-patterns.com/patterns/value-object) | Represents values without identity as immutable records | [KeycloakCredential](authservice/src/main/java/com/company/authservice/keycloak/KeycloakCredential.java) |

## Technologies and Tools

- [Java](https://www.oracle.com/java)
- [Spring Boot](https://spring.io/projects/spring-boot)
- [Kong](https://konghq.com)
- [Keycloak](https://www.keycloak.org)
- [OAuth2](https://oauth.net/2)
- [JWT](https://jwt.io)
- [Kafka](https://kafka.apache.org)
- [MongoDB](https://www.mongodb.com)
- [Redis](https://redis.io)
- [Elastic](https://www.elastic.co)
- [Swagger](https://swagger.io)
- [Testcontainers](https://testcontainers.com)
- [Docker](https://www.docker.com)
- [Kubernetes](https://kubernetes.io)

## Run

- **Full** (Run all infrastructure, dependencies, and services)

    `docker compose -f .docker/docker-compose.yaml --profile full up --detach --build --remove-orphans`

- **Dev** (Run only required infrastructure, dependencies, and services)

    - **Windows:** `run.ps1`

    - **Linux:** `bash run.sh` or (`chmod +x run.sh` and `./run.sh`)

## Tools

- **Kong:** `http://localhost:8002`

- **Keycloak:** `http://localhost:8005` **Username:** `admin` **Password:** `password`

- **Kafka:** `http://localhost:9000`

- **Mongo:** `http://localhost:27018`

- **Redis:** `http://localhost:6380`

- **Mailpit:** `http://localhost:1026` **SMTP:** `localhost:1025` **Username:** `admin` **Password:** `password`

- **Logs:** `http://localhost:5601/app/management/data/index_management/data_streams`

- **APM:** `http://localhost:5601/app/apm/services`

## Flow

```mermaid
sequenceDiagram
    autonumber

    participant C as Client
    participant AUTH as Auth Service
    participant CUST as Customer Service
    participant PROD as Product Service
    participant ORD as Order Service
    participant PAY as Payment Service
    participant BUS as Kafka

    %% Authentication
    C->>AUTH: POST /auth
    AUTH-->>C: 200 OK (JWT)

    %% Customer Registration
    C->>CUST: POST /customers
    CUST-->>C: 201 Created (Customer)

    %% Product Registration
    C->>PROD: POST /products
    PROD-->>C: 201 Created (Product)

    %% Order Creation
    C->>ORD: POST /orders
    ORD-->>C: 201 Created (Order)

    ORD->>BUS: Publish OrderCreated
    BUS-->>PAY: Consume OrderCreated
    Note right of PAY: Create payment

    rect rgba(46,204,113,0.15)
        Note over C,ORD: Payment Approval Flow

        C->>PAY: PATCH /payments/{id}/approve
        PAY-->>C: 204 No Content

        PAY->>BUS: Publish PaymentApproved
        BUS-->>ORD: Consume PaymentApproved

        Note right of ORD: Complete order
    end

    rect rgba(231,76,60,0.15)
        Note over C,ORD: Payment Cancellation Flow

        C->>PAY: PATCH /payments/{id}/cancel
        PAY-->>C: 204 No Content

        PAY->>BUS: Publish PaymentCanceled
        BUS-->>ORD: Consume PaymentCanceled

        Note right of ORD: Cancel order
    end
```

## Services

### AuthService

**Localhost:** `http://localhost:8010`

**Docker:** `http://localhost:9010`

**Kong:** `http://localhost:8000/authservice`

| Method                                              | Endpoint                  | Description             | Access                          |
|:---------------------------------------------------:|---------------------------|-------------------------|---------------------------------|
| ![POST](https://img.shields.io/badge/POST-blue)     | /auth                     | Auth - Auth             | Public                          |
| ![POST](https://img.shields.io/badge/POST-blue)     | /auth/passwordless/otp    | Auth - Passwordless     | Public                          |
| ![POST](https://img.shields.io/badge/POST-blue)     | /auth/passwordless        | Auth - Passwordless     | Public                          |
| ![POST](https://img.shields.io/badge/POST-blue)     | /auth/refresh             | Auth - Refresh          | Public                          |
| ![GET](https://img.shields.io/badge/GET-green)      | /auth                     | Auth - Get              | Authenticated                   |
| ![POST](https://img.shields.io/badge/POST-blue)     | /auth/logout              | Auth - Logout           | Authenticated                   |
| ![POST](https://img.shields.io/badge/POST-blue)     | /users                    | Users - Save            | Roles: admin, authservice:users |
| ![GET](https://img.shields.io/badge/GET-green)      | /users/{id}               | Users - Get             | Roles: admin, authservice:users |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/{id}/verify        | Users - Verify          | Roles: admin, authservice:users |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/{id}/email         | Users - Update Email    | Roles: admin, authservice:users |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/{id}/enable        | Users - Enable          | Roles: admin, authservice:users |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/{id}/disable       | Users - Disable         | Roles: admin, authservice:users |
| ![POST](https://img.shields.io/badge/POST-blue)     | /users/{id}/logout        | Users - Logout          | Roles: admin, authservice:users |
| ![DELETE](https://img.shields.io/badge/DELETE-red)  | /users/{id}               | Users - Delete          | Roles: admin, authservice:users |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/update/password    | Users - Update Password | Authenticated                   |
| ![POST](https://img.shields.io/badge/POST-blue)     | /users/reset/password/otp | Users - Reset Password  | Public                          |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /users/reset/password     | Users - Reset Password  | Public                          |

### ConfigurationService

**Localhost:** `http://localhost:8015`

**Docker:** `http://localhost:9015`

**Kong:** `http://localhost:8000/configurationservice`

| Method                                              | Endpoint                           | Description                    | Access               |
|:---------------------------------------------------:|------------------------------------|--------------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)      | /configurations                    | Configurations - List          | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /configurations/{id}               | Configurations - Get           | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /configurations/groups             | Configurations - List Groups   | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /configurations/groups/{group}     | Configurations - List By Group | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)     | /configurations                    | Configurations - Create        | Roles: admin, system |
| ![PUT](https://img.shields.io/badge/PUT-orange)     | /configurations/{id}               | Configurations - Update        | Roles: admin, system |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /configurations/{id}/value/{value} | Configurations - Update Value  | Roles: admin, system |
| ![DELETE](https://img.shields.io/badge/DELETE-red)  | /configurations/{id}               | Configurations - Delete        | Roles: admin, system |

### NotificationService

**Localhost:** `http://localhost:8020`

**Docker:** `http://localhost:9020`

**Kong:** `http://localhost:8000/notificationservice`

| Topic               | Description   |
|---------------------|---------------|
| notifications.email | Emails - Send |

### CustomerService

**Localhost:** `http://localhost:8025`

**Docker:** `http://localhost:9025`

**Kong:** `http://localhost:8000/customerservice`

| Method                                              | Endpoint                   | Description              | Access               |
|:---------------------------------------------------:|----------------------------|--------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)      | /customers                 | Customers - List         | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /customers/{id}            | Customers - Get          | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)     | /customers                 | Customers - Create       | Public               |
| ![PUT](https://img.shields.io/badge/PUT-orange)     | /customers/{id}            | Customers - Update       | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)     | /customers/{id}/email/otp  | Customers - Update Email | Roles: admin, system |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /customers/{id}/email      | Customers - Update Email | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)     | /customers/{id}/verify/otp | Customers - Verify       | Public               |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /customers/{id}/verify     | Customers - Verify       | Public               |
| ![DELETE](https://img.shields.io/badge/DELETE-red)  | /customers/{id}            | Customers - Delete       | Roles: admin, system |

### ProductService

**Localhost:** `http://localhost:8030`

**Docker:** `http://localhost:9030`

**Kong:** `http://localhost:8000/productservice`

| Method                                             | Endpoint       | Description       | Access               |
|:--------------------------------------------------:|----------------|-------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)     | /products      | Products - List   | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /products/{id} | Products - Get    | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)    | /products      | Products - Create | Roles: admin, system |
| ![PUT](https://img.shields.io/badge/PUT-orange)    | /products/{id} | Products - Update | Roles: admin, system |
| ![DELETE](https://img.shields.io/badge/DELETE-red) | /products/{id} | Products - Delete | Roles: admin, system |

### OrderService

**Localhost:** `http://localhost:8035`

**Docker:** `http://localhost:9035`

**Kong:** `http://localhost:8000/orderservice`

| Method                                          | Endpoint                       | Description               | Access               |
|:-----------------------------------------------:|--------------------------------|---------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)  | /orders                        | Orders - List             | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)  | /orders/{id}                   | Orders - Get              | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)  | /orders/customers/{customerId} | Orders - List By Customer | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue) | /orders                        | Orders - Create           | Roles: admin, system |

### PaymentService

**Localhost:** `http://localhost:8040`

**Docker:** `http://localhost:9040`

**Kong:** `http://localhost:8000/paymentservice`

| Method                                              | Endpoint                    | Description               | Access               |
|:---------------------------------------------------:|-----------------------------|---------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)      | /payments                   | Payments - List           | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /payments/{id}              | Payments - Get            | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /payments/orders/{orderId}  | Payments - Get By Order   | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)      | /payments/statuses/{status} | Payments - List By Status | Roles: admin, system |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /payments/{id}/approve      | Payments - Approve        | Roles: admin, system |
| ![PATCH](https://img.shields.io/badge/PATCH-purple) | /payments/{id}/cancel       | Payments - Cancel         | Roles: admin, system |

### All

| Method                                         | Endpoint                       | Description          | Access               |
|:----------------------------------------------:|--------------------------------|----------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green) | /actuator/health               | Actuator - Health    | Public               |
| ![GET](https://img.shields.io/badge/GET-green) | /actuator/health/liveness      | Actuator - Liveness  | Public               |
| ![GET](https://img.shields.io/badge/GET-green) | /actuator/health/readiness     | Actuator - Readiness | Public               |
| ![GET](https://img.shields.io/badge/GET-green) | /actuator/metrics              | Actuator - Metrics   | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green) | /actuator/metrics/{metricName} | Actuator - Metric    | Roles: admin, system |

### Outbox

| Method                                             | Endpoint                    | Description               | Access               |
|:--------------------------------------------------:|-----------------------------|---------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox                     | Outbox - List             | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/{id}                | Outbox - Get              | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/topics/{topic}      | Outbox - List By Topic    | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/keys/{key}          | Outbox - List By Key      | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/attempts/{attempts} | Outbox - List By Attempts | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)    | /outbox                     | Outbox - Create           | Roles: admin, system |
| ![DELETE](https://img.shields.io/badge/DELETE-red) | /outbox/{id}                | Outbox - Delete           | Roles: admin, system |

## Examples

### UUID V7 (Java 26+)

```java
UUID.ofEpochMillis(System.currentTimeMillis());
```

### Cache

```java
@RequiredArgsConstructor
@Service
public class ProductCacheService {
    private static final String ITEM_CACHE = "product";
    private static final String LIST_CACHE = "product-list";
    private final ProductRepository repository;

    @Cacheable(cacheNames = LIST_CACHE, sync = true)
    public List<Product> get() {
        return repository.findAll();
    }

    @Cacheable(cacheNames = ITEM_CACHE, key = "#id", sync = true)
    public Optional<Product> get(final UUID id) {
        return repository.findById(id);
    }

    @Caching(
        put = @CachePut(cacheNames = ITEM_CACHE, key = "#result.id"),
        evict = @CacheEvict(cacheNames = LIST_CACHE, allEntries = true)
    )
    public Product save(final Product product) {
        return repository.save(product);
    }

    @Caching(evict = {
        @CacheEvict(cacheNames = ITEM_CACHE, key = "#id"),
        @CacheEvict(cacheNames = LIST_CACHE, allEntries = true)
    })
    public void delete(final UUID id) {
        repository.deleteById(id);
    }

    @Caching(evict = {
        @CacheEvict(cacheNames = ITEM_CACHE, allEntries = true),
        @CacheEvict(cacheNames = LIST_CACHE, allEntries = true)
    })
    public void delete() {
        repository.deleteAll();
    }
}
```

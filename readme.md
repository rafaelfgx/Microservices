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
- [SOLID Principles](https://www.baeldung.com/solid-principles)
- [Separation of Concerns](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Common Closure Principle](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Common Reuse Principle](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Test Pyramid](https://martinfowler.com/articles/practical-test-pyramid.html)

## Patterns

- [Ambassador Pattern](https://www.geeksforgeeks.org/system-design/ambassador-pattern-in-distributed-systems)
- [Circuit Breaker Pattern](https://www.geeksforgeeks.org/circuit-breaker-vs-retry-pattern)
- [Mediator Pattern](https://refactoring.guru/design-patterns/mediator)
- [Outbox Pattern](https://www.geeksforgeeks.org/outbox-pattern-for-reliable-messaging-system-design)
- [Result Pattern](https://www.codingexplorations.com/blog/mastering-the-result-pattern-in-software-development)
- [Retry Pattern](https://www.geeksforgeeks.org/circuit-breaker-vs-retry-pattern)
- [Strategy Pattern](https://refactoring.guru/design-patterns/strategy)

## Technologies and Tools

- [Java](https://www.oracle.com/java)
- [Spring Boot](https://spring.io/projects/spring-boot)
- [Kong](https://konghq.com)
- [Keycloak](https://www.keycloak.org)
- [OAuth2](https://oauth.net/2)
- [JWT](https://jwt.io)
- [Kafka](https://kafka.apache.org)
- [MongoDB](https://www.mongodb.com)
- [Debezium](https://debezium.io)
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

| Method                                             | Endpoint                       | Description               | Access               |
|:--------------------------------------------------:|--------------------------------|---------------------------|----------------------|
| ![GET](https://img.shields.io/badge/GET-green)     | /actuator/health               | Actuator - Health         | Public               |
| ![GET](https://img.shields.io/badge/GET-green)     | /actuator/health/liveness      | Actuator - Liveness       | Public               |
| ![GET](https://img.shields.io/badge/GET-green)     | /actuator/health/readiness     | Actuator - Readiness      | Public               |
| ![GET](https://img.shields.io/badge/GET-green)     | /actuator/metrics              | Actuator - Metrics        | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /actuator/metrics/{metricName} | Actuator - Metric         | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox                        | Outbox - List             | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/{id}                   | Outbox - Get              | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/topics/{topic}         | Outbox - List By Topic    | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/keys/{key}             | Outbox - List By Key      | Roles: admin, system |
| ![GET](https://img.shields.io/badge/GET-green)     | /outbox/attempts/{attempts}    | Outbox - List By Attempts | Roles: admin, system |
| ![POST](https://img.shields.io/badge/POST-blue)    | /outbox                        | Outbox - Create           | Roles: admin, system |
| ![DELETE](https://img.shields.io/badge/DELETE-red) | /outbox/{id}                   | Outbox - Delete           | Roles: admin, system |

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

---
name: write-tests
description: Write unit and integration tests with Testcontainers reaching 100% JaCoCo coverage. Use when adding or changing production code.
---

# Write Tests

1. `<Feature>IntegrationTest`: `@AutoConfigureMockMvc(addFilters = false) @Import(SpringBootTestConfiguration.class) @SpringBootTest` with `MockMvcTester` and `MongoTemplate`.
2. `<Feature>RepositoryTest`: `@Import(MongoTestConfiguration.class) @DataMongoTest`.
3. Mapper, handler, listener, and service tests: plain classes with `Mockito.mock()` fields and the subject built through its constructor.
4. Reset state in `@BeforeEach` (`mongo.getCollectionNames().forEach(collection -> mongo.remove(new Query(), collection))`, which keeps the indexes, `Mockito.clearInvocations(...)`).

## Rules

- Containers: `MongoDBContainer("mongo").withReplicaSet()`, `KafkaContainer("apache/kafka-native")`, `GenericContainer<>("redis")` with `@ServiceConnection(name = "redis")`.
- `SpringBootTestConfiguration` mocks `ClientRegistrationRepository` and cross-service clients (see `use-starter`).
- authservice tests security with a real Keycloak container and the abstract `IntegrationTest`.
- Use AssertJ (`Assertions.assertThat`) and Mockito.
- `Application` and `*Configuration` are excluded from coverage; add exclusions only through the `jacoco.excludes` property.

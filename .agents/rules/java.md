# Java

- You must use the Java and Spring Boot versions from `parent/pom.xml` and their modern features (records, sealed interfaces, pattern matching, unnamed variables, `Stream.toList()`, `List.getFirst()`)
- You must use records for requests, responses, events, properties, and external representations
- You must use Lombok: `@RequiredArgsConstructor`, `@Getter`, `@Builder`, `@With`, `@EqualsAndHashCode(of = "id")`, `@NoArgsConstructor(access = AccessLevel.PRIVATE)`
- You must use Optional for absent values and `ResponseEntity.of(optional)` to map absence to `404`
- You must not use null for collections
- You must use package-private visibility for types used only in their package and for tests; components and cross-package types are public
- You must use Jackson 3 (`tools.jackson`, `JsonMapper`)
- You must log with `@CustomLog`: `log.at().info().marker("Marker").message("Message").log()`

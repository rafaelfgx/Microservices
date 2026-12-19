---
name: add-feature
description: Add a persistence feature package (domain, repository, mapper, handlers, requests, responses, controller). Use when a service needs a new resource.
---

# Add Feature

1. Create the domain in `domains/`:
    - `@NoArgsConstructor(access = AccessLevel.PRIVATE) @AllArgsConstructor @Builder @EqualsAndHashCode(of = "id") @Getter @Document("<plural>")`.
    - `@Id @NotNull @Builder.Default private UUID id = UUID.randomUUID();` and Bean Validation on fields.
2. Create `<Feature>Repository extends MongoRepository<<Feature>, UUID>` with `<T> Optional<T> findById(UUID id, Class<T> type)` and, for filtered lists, a `default Page<<Feature>Response> findBy(final List<Feature>Request request)` (e.g. `ListProductRequest`) using `Example` with a `CONTAINING`, ignore-case `ExampleMatcher`.
3. Create `<Feature>Mapper` with `@Mapper` (the Spring component model is set globally in `parent/pom.xml`) and `to<Target>` methods.
4. Add each endpoint (see `add-endpoint`) and the tests (see `write-tests`).

## Rules

- Handlers are `@RequiredArgsConstructor @Component` and annotated `@Transactional` only when they write more than once (mandatory for outbox writes, OTP generation and notifications); a single save or delete needs none.
- Constants shared by a feature's handlers go in a public enum in `domains/` (e.g. `OtpType`).

# Dependency Injection

- You must use constructor injection through `@RequiredArgsConstructor` and `private final` fields; write an explicit constructor only when it does more than assign fields
- You must not use field injection outside tests
- You must inject concrete classes when there is a single implementation

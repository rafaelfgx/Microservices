# Code Style

- You must use English and no abbreviations, except established terms (`id`, `otp`, `jwt`, `uuid`, `uri`, `dto`, `dlt`)
- You must not use code comments
- You must use 4-space indentation in Java, XML, and YAML (2 spaces in `.docker/kong.yml`)
- You must declare parameters `final` and local variables `final var`
- You must not use static imports; qualify the call (`Assertions.assertThat`, `Mockito.mock`)
- You must use `_` for ignored lambda parameters and caught exceptions
- You must fail fast with one-line guards without braces: `if (condition) throw Error.X.exception();`
- You must break long fluent chains with one call per line
- You must order members as static constants, instance fields, constructors, public methods, private methods
- You must place the defining annotation last: `@RequiredArgsConstructor @Component`, `@RequestMapping @RequiredArgsConstructor @RestController`, `@Transactional @Override`, `@ResponseStatus @PostMapping`

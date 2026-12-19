# Testability

- You must write unit tests and always complement them with integration tests
- You must reach 100% instruction, line, and branch coverage
- You must not use mutable static state; immutable constants in `shared/Data` and shared containers are allowed
- You must reset external state before each test so tests are independent and repeatable
- You must name tests `should<Outcome>When<Condition>`
- You must make delays, timeouts, and retry backoffs configurable (properties or constructor arguments) and use tiny values in tests, so no test waits on a real production delay

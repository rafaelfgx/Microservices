# Testability

- You must write unit tests and always complement them with integration tests
- You must reach 100% instruction, line, and branch coverage
- You must not use mutable static state; immutable constants in `shared/Data` and shared containers are allowed
- You must reset external state before each test so tests are independent and repeatable
- You must name tests `should<Outcome>When<Condition>`

# Anti-Patterns

- You must avoid large classes, deep nesting, and over-engineering
- You must not access another service's database or classes; use its starter ambassador or its Kafka events
- You must not share event classes between services; each service declares its own records

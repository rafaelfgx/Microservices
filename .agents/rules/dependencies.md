# Dependencies

- You must add dependencies only when strictly necessary
- You must declare shared dependencies in `parent/pom.xml`, with versions managed by the Spring Boot parent
- You must make each service depend only on `starter` plus dependencies used by that service alone, and `starter` only on `parent`

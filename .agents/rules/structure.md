# Structure

- You must package by feature (Screaming Architecture) using the matching shape below
- You must name classes `<Feature>Controller`, `<Feature>Repository`, `<Feature>Mapper`, `<Action><Feature>Handler`, `<Action><Feature>Request`, `<Feature>Response`, `<Entity><PastTenseAction>Event`, `<Event>Listener`, `<Event>Handler`
- You must keep `Configuration` (security customizer) and `Error` (`ApplicationError` enum) in `shared/`
- You must mirror the main packages in tests and keep test infrastructure in `shared/`

## Persistence Feature (customer, product, order, payment, configuration)

```
<feature>/
├── <Feature>Controller.java      # Dispatches through Mediator
├── <Feature>Repository.java      # MongoRepository
├── <Feature>Mapper.java          # MapStruct
├── domains/                      # @Document entities and enums
├── handlers/                     # One handler per use case or consumed event
├── requests/
├── responses/
├── events/                       # When applicable
└── listeners/                    # When applicable
```

Exception: configurationservice keeps `Configuration` in the feature root and returns it directly (no `domains/` or `responses/`).

## Consumer-Only Feature (notificationservice)

```
<feature>/
├── <Feature>Event.java
├── <Feature>EventListener.java
├── <Feature>Properties.java
└── <Feature>Service.java
```

## Integration Facade (authservice)

```
<system>/                         # e.g. keycloak/
├── <System><Purpose>Client.java  # @HttpExchange
├── <System>Configuration.java    # @ImportHttpServices
├── <System>Properties.java
├── <System>Service.java          # Use-case logic
└── <System><Model>.java          # External representations
<feature>/                        # e.g. auth/, user/
├── <Feature>Controller.java      # Delegates to <System>Service
├── <Action>Request.java
└── <Feature>Response.java
```

# Structure

- You must package by feature (Screaming Architecture) using the matching shape below
- You must name classes `<Feature>Controller`, `<Feature>Repository`, `<Feature>Mapper`, `<Action><Feature>Handler`, `<Action><Feature>Request`, `<Feature>Response`, `<Entity><PastTenseAction>Event`, `<Event>Handler`
- You must keep `Configuration` (security customizer) and `Error` (`ApplicationError` enum), when present, in `shared/`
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
└── events/                       # When applicable
```

Exception: configurationservice keeps `Configuration` in the feature root and returns it directly (no `domains/` or `responses/`), and keeps `ConfigurationPublisher` (publishes to the Redis stream) and `ConfigurationSynchronizer` (publishes on Mongo changes and Redis reconnects) in the feature root.

## Consumer-Only Feature (notificationservice)

```
<feature>/
├── <Feature>Event.java
└── <Feature>EventHandler.java
```

Exception: `<Feature>Event` is a command to send (`EmailEvent`), so it does not follow `<Entity><PastTenseAction>Event`.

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

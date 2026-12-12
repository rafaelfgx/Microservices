---
name: add-endpoint
description: Add a REST endpoint (request, handler, controller method, security, readme row). Use when exposing a new operation.
---

# Add Endpoint

1. Create the request record and, when data is returned, the response record.
2. Create the handler:
    - `RequestResponseHandler<Request, ResponseEntity<T>>`, dispatched with `mediator.handle(Handler.class, request)`.
    - `ResponseHandler<ResponseEntity<T>>` (no input), dispatched with `mediator.handleResponse(Handler.class)`.
3. Add the controller method returning the handler's result, with `@Operation(summary = "<Action>")`.
4. When access is not the default, add a matcher to `shared/Configuration`.
5. Add a row to `readme.md`: method badge, path, `<Tag> - <Summary>`, access.

## Rules

- Return `ResponseEntity.of(optional)` (get), `ResponseEntity.of(Optional.of(page).filter(Page::hasContent))` (list), `ResponseEntity.status(HttpStatus.CREATED).body(id)` (create), `ResponseEntity.noContent().build()` (others).
- Path-only input: `new Get<Feature>Request(id)`. Path plus body: `@Schema(hidden = true) @With UUID id` in the record and `request.withId(id)`.
- Lists: `@ParameterObject @Valid` request with `@Schema(hidden = true) @With Pageable pageable`, `@ParameterObject Pageable`, and `request.withPageable(pageable)`.
- Both endpoints of an OTP pair share the same summary.
- In authservice, controllers call `KeycloakService`, return bodies directly, and use `@ResponseStatus(HttpStatus.NO_CONTENT)` for void operations.

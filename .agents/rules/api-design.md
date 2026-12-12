# API Design

- You must use plural resource paths (`/customers`) and sub-resources for actions (`/{id}/verify`, `/statuses/{status}`)
- You must validate requests with Bean Validation and `@Valid` and never expose domain entities (except configurationservice `Configuration`)
- You must normalize case-insensitive input (email, username, login) in the record compact constructor with `StringUtils.lowerCase(value, Locale.ROOT)`
- You must report errors through an `ApplicationError` enum (`shared/Error`); the starter `GlobalExceptionHandler` returns `ProblemDetail`
- You must preserve backward compatibility of existing contracts

## Status Codes

| Status | When                                                                                                    |
| ------ | ------------------------------------------------------------------------------------------------------- |
| `200`  | Get or list with content; values returned without creating a local resource (authservice tokens, ids)   |
| `201`  | Create; body is the generated UUID, or empty when the client supplies the id                            |
| `204`  | Update, delete, and actions, even when the local target does not exist                                  |
| `400`  | Validation failure or invalid OTP                                                                       |
| `401`  | Missing or invalid token, or invalid credentials (including an invalid OTP in passwordless)             |
| `403`  | Missing role                                                                                            |
| `404`  | Get of a missing resource, list without content, or a `NOT_FOUND` error                                 |
| `409`  | `CONFLICT` error or `DuplicateKeyException`                                                             |
| `502`  | Downstream server error or unreachable downstream                                                       |

Client errors from other services and Keycloak are propagated with their original status.

## OTP Flows

- `POST .../otp` generates and sends the code; `PATCH ...` (or `POST` for authentication) validates it and applies the change
- The OTP key binds the code to the subject and the confirmed value (`otpId:userId:email`, `id:email`)

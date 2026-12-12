# Security

- Starter default: `/`, `/actuator/health/**`, `/v3/api-docs/**`, `/swagger-ui/**`, and `/public/**` are public; everything else requires the `admin` or `system` realm role
- You must declare exceptions in `shared/Configuration` (`authCustomizer` bean), one matcher per endpoint: `permitAll` (public), `authenticated` (acts only on the caller's token), or `hasAnyRole(...)`
- You must name narrower roles `<service>:<resource>` (e.g. `authservice:users`) and grant them only to the service accounts that need them in `.docker/keycloak.json`
- You must take the caller's identity from the token (`@AuthenticationPrincipal Jwt`), never from the body
- You must not reveal in public endpoints whether an account exists or is eligible

# ADR 0003 — Spring Cloud Gateway as the only entry point, HS256 JWT checked twice

* Status: accepted
* Owners: A (security), C (platform)

## Decision
* Spring Cloud Gateway (WebFlux) is the only service with a public port.
  It routes `/api/v1/{auth,users,bookings,events,payments}/**`, sets `X-Correlation-Id`,
  configures CORS for one front-end origin and serves one aggregated Swagger UI.
* The gateway validates the JWT (OAuth2 Resource Server, HS256 key from `JWT_SECRET`) and returns 401
  before routing. The `Authorization` header is forwarded unchanged.
* Each service validates the token again (defence in depth) with the shared `CommonSecurityConfig`
  and applies role rules (`@PreAuthorize`) and ownership rules itself.
* The gateway does not depend on `common`, because `common` brings Spring MVC types and the gateway is reactive.

## Consequences
+ A service is safe even if someone reaches it bypassing the gateway.
− HS256 means every service knows the signing key; RS256 + JWKS would be the next step (bonus).

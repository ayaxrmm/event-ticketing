# Security (owner: A - Security lead)

## 1. How a request is protected (3 layers)

```
Client --JWT--> Gateway --------------> Service ---------------------> Service code
                1. token valid?           2. token valid again?           3. role rule (@PreAuthorize)
                   no -> 401                 no -> 401                       ownership rule (CurrentUser)
                                                                             no -> 403
```

1. **Gateway** (`gateway/GatewaySecurityConfig`) checks the signature and expiry of the JWT.
   Bad or missing token -> **401** before the request reaches any service.
   Public paths: `/api/v1/auth/**`, health, Swagger.
2. **Every service** checks the token again (`common/security/CommonSecurityConfig`) - defence in depth:
   a service stays safe even if someone calls it directly, bypassing the gateway.
3. **Inside the service**: role rules with `@PreAuthorize`, ownership rules with `CurrentUser`.
   Not allowed -> **403** (ProblemDetail from `GlobalExceptionHandler`).

## 2. The token (identity-service issues it)

* `POST /api/v1/auth/login` -> `{ accessToken, tokenType: "Bearer", expiresIn: 3600 }`
* Algorithm **HS256**, key = `JWT_SECRET` from `.env` (min 32 chars, never committed).
* Claims: `sub` = user id (UUID), `roles` = `["CUSTOMER" | "ORGANIZER" | "ADMIN"]`, `email`, `iss`, `iat`, `exp` (1 h).
* `CommonSecurityConfig` turns `roles` into Spring authorities `ROLE_CUSTOMER`, ... so `hasRole('ADMIN')` works.

## 3. Identity-service endpoints

| Method | Path | Who |
|---|---|---|
| POST | `/api/v1/auth/register` | anyone - always creates a **CUSTOMER** (no role field, no self-promotion) |
| POST | `/api/v1/auth/login` | anyone - wrong email and wrong password give the same 401 message |
| GET | `/api/v1/users/me` | any logged-in user |
| GET | `/api/v1/users/me/logins` | any logged-in user - **only own** login history, the id is taken from the token |
| GET | `/api/v1/users/{id}` | owner or ADMIN |
| GET | `/api/v1/users` | ADMIN |
| PUT | `/api/v1/users/{id}/role` | ADMIN (this is how someone becomes ORGANIZER) |

Passwords: stored only as **BCrypt** hashes, never returned or logged. Email is stored lower-case, unique (409 on duplicate).

**Login history** (`LoginHistory`, relation **User 1-\* LoginHistory**, table `login_history`, migration `V3__login_history.sql`):
every *successful* login saves time, IP address and User-Agent; a failed login saves nothing.
The IP is the **last** value of `X-Forwarded-For` - the gateway appends it; earlier values come from the client
and can be faked. Without the header the direct peer address is used. A user reads it via `/users/me/logins`
(newest first, paged); there is no way to pass another user's id.

## 4. Role and ownership rules for all services

| Service | Action | Rule |
|---|---|---|
| event-service | browse events / seats | any logged-in user |
| event-service | create event | `@PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")` |
| event-service | edit / publish / add seats | ORGANIZER **who owns the event**, or ADMIN |
| booking-service | create booking | `@PreAuthorize("hasRole('CUSTOMER')")` |
| booking-service | view / cancel booking | **owner of the booking**, or ADMIN |
| payment-service | view payments of a booking | owner of the booking, or ADMIN |
| identity-service | list users, change role | ADMIN |

How to write an ownership rule (one line, same in every service):

```java
CurrentUser me = CurrentUser.from(authentication);   // id from "sub", admin from roles
me.requireOwnerOrAdmin(event.getOrganizerId());      // 403 if not owner and not ADMIN
```

## 5. Tests that prove it

| Test | Proves |
|---|---|
| `GatewaySecurityTest` | no token / garbage token / token with another key -> 401; valid token passes; login is public |
| `TokenServiceTest` | our token is accepted by the shared decoder; other key or expired -> rejected |
| `AuthServiceTest` | register gives CUSTOMER + hashed password; duplicate email 409; wrong password rejected; successful login saved to history (user, IP, User-Agent, time); failed login not saved |
| `UserControllerSecurityTest` | 401 without token, 403 for CUSTOMER on admin endpoints, 200 for ADMIN; `/users/me/logins` needs a token and reads only the caller's history (id from token) |
| `ClientIpTest` | IP = last `X-Forwarded-For` value (added by gateway); without the header -> remote address |
| `CurrentUserTest` | owner allowed, ADMIN allowed, anybody else 403 |
| `AuthFlowIT` (Testcontainers, needs Docker) | register -> login -> `/users/me` -> `/users/me/logins` (exactly 1 entry) against real PostgreSQL + Flyway |

## 6. Known limits (honest answers for the defense)

* HS256 = one shared key in every service. Next step: RS256 - identity signs with a private key, others verify with a public key (JWKS).
* No refresh tokens and no logout/blacklist: a token is valid until it expires (1 h).
* No rate limiting on login.

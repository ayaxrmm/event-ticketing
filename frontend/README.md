# Event Ticketing — frontend

React 18 + TypeScript + Vite single-page app for the Event Ticketing microservices.
It talks **only to the API gateway** (`/api/v1/...`), exactly like any other client.

Languages: **Қазақша · Русский · English** (switcher in the top bar, remembered in the browser).

## Run

1. Start the backend from the repository root:

   ```bash
   cp .env.example .env        # first time only
   docker compose up -d --build
   ```

   The gateway listens on `http://localhost:8080` (or `GATEWAY_PORT`).
   CORS on the gateway allows `http://localhost:3000`, which is the port of this dev server.

2. Start the frontend:

   ```bash
   cd frontend
   npm install
   npm run dev                 # http://localhost:3000
   ```

   If the gateway runs on another port, create `frontend/.env.local`:

   ```
   VITE_GATEWAY_URL=http://localhost:8088
   ```

   The dev server proxies `/api` to that address, so the browser sees a single origin.

3. Production build: `npm run build` (type-check + bundle into `dist/`).

## Demo accounts (seed data of identity-service)

| Role | Email | Password |
|---|---|---|
| Customer | customer@ticketing.kz | Customer123! |
| Organizer | organizer@ticketing.kz | Organizer123! |
| Admin | admin@ticketing.kz | Admin123! |

The login page has one-click buttons that fill these in.

Test cards of the stub payment provider: `4242 4242 4242 4242` (approved), `4000 0000 0000 0002` (declined → compensation).

## What each page uses

| Page | Backend calls |
|---|---|
| Catalogue `/events` | `GET /events?q&city&category&status=PUBLISHED&page&size` |
| Event `/events/:id` | `GET /events/{id}`, `GET /events/{id}/seats` (refreshed every 15 s) |
| Checkout `/checkout` | `POST /bookings` → 202 Accepted |
| Booking `/bookings/:id` | polls `GET /bookings/{id}` while PENDING, `GET /payments/by-booking/{id}`, `GET /payments/{id}/attempts`, `POST /bookings/{id}/cancel` |
| My tickets `/account` | `GET /bookings`, `GET /payments`, `GET /users/me`, `GET /users/me/logins` |
| Organizer `/organizer` | `GET /events/mine`, `POST /events`, `PUT /events/{id}`, `POST /events/{id}/seats`, `POST /events/{id}/publish`, `DELETE /events/{id}` |
| Admin `/admin` | `GET /payments/totals`, `GET /payments`, `POST /payments/{id}/refund`, `GET /bookings/all`, `GET /users`, `PUT /users/{id}/role` |

The gateway lets only `/api/v1/auth/**` through without a token, so the catalogue is shown after sign-in.

## Structure

```
src/
  api/          axios client (JWT + error interceptors), DTO types, one module per service,
                pagination.ts (three page shapes → one Page<T>), errors.ts (ProblemDetail → ApiError)
  auth/         token store, AuthContext, RequireAuth (401 → login, wrong role → 403 page)
  hooks/        React Query hooks and query keys (no duplicate requests, cache invalidation)
  i18n/         en / kk / ru dictionaries (TypeScript checks that every language has every key)
  components/   layout, ui (states, badges, fields, tabs, confirm), events (cards, generated art), seats (seat map)
  pages/        one file per route
  styles/       design tokens + component styles (dark navy / purple)
```

Notes:
- The backend has no event images. Each event gets a generated, decorative artwork from its category; it is not presented as a photo.
- Errors show the server message and the `correlationId` from the ProblemDetail, so a request can be found in the logs of every service.
- Only the last 4 digits of a card ever come back from the API; the full number is sent once as the payment token.

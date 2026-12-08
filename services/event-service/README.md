# event-service

Port **8082** · Eureka name **event-service** (used by booking-service's Feign client).

| Method | Path | Result |
|---|---|---|
| GET | `/api/events` | 200 list |
| GET | `/api/events/{id}` | 200 `EventResponse` · 404 |
| POST | `/api/events` | 201 · 400 |

`EventResponse` = `id, title, venue, date, capacity`. Two demo events (ids 1 and 2) are created at startup.

# booking-service

Port **8083** · Eureka name **booking-service**

Creates bookings. Before saving a booking it checks that the event exists by calling
**event-service** through the OpenFeign client `EventClient` (TP4).

## Flow

    Client → booking-service → EventClient (OpenFeign) → event-service
                                   │
                         Eureka + Spring Cloud LoadBalancer resolve "event-service"
                         (internal call: it does NOT go through the gateway)

## Endpoints

| Method | Path | Result |
|---|---|---|
| POST | `/api/bookings` | 201 booking created · 404 if the event does not exist · 400 invalid body |
| GET | `/api/bookings` | 200 list |
| GET | `/api/bookings/{id}` | 200 · 404 |

Body of `POST /api/bookings`:

```json
{"eventId": 1, "customerId": 1, "quantity": 2}
```

## TP4 — OpenFeign

- `@EnableFeignClients` on `BookingApplication`.
- `EventClient` : `@FeignClient(name = "event-service")`, **no `url`** (it would bypass Eureka).
- `BookingService.create()` calls `eventClient.getById(eventId)` **before** saving; only the
  fields really returned by event-service are used (`EventResponse`: id, title, venue, date, capacity).
- Timeouts: `connectTimeout: 2000`, `readTimeout: 3000` (ms), logger level `basic` (no bodies logged).

### How the remote error is shown by booking-service

| event-service answers | Feign throws | booking-service answers |
|---|---|---|
| 200 | — | 201 booking created |
| 404 | `FeignException.NotFound` | **404** problem detail `Event not found in event-service`, nothing saved |
| other error | `FeignException` | **502 Bad Gateway** |

The remote error is never turned into a success.

## Run

    # 1. discovery-server (8761)  2. event-service (8082)  3. booking-service (8083)
    curl -i http://localhost:8082/api/events/1
    curl -i -X POST http://localhost:8083/api/bookings -H "Content-Type: application/json" \
         -d '{"eventId":1,"customerId":1,"quantity":2}'      # 201
    curl -i -X POST http://localhost:8083/api/bookings -H "Content-Type: application/json" \
         -d '{"eventId":999,"customerId":1,"quantity":2}'    # 404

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

## TP5 — Circuit breaker (Resilience4J)

Only `spring-cloud-starter-circuitbreaker-resilience4j` was added (version from the Spring Cloud BOM).
`spring.cloud.openfeign.circuitbreaker.enabled=true` wraps every `EventClient` call in a breaker;
with `alphanumeric-ids` the instance for `EventClient#getById(Long)` is `EventClientgetByIdLong`.

Thresholds (`ticketflow.resilience.event-service.*`, bound to `EventServiceResilienceProperties`,
applied in `EventServiceCircuitBreakerConfig`):

| Property | Value |
|---|---|
| sliding-window-size | 10 calls |
| minimum-number-of-calls | 5 |
| failure-rate-threshold | 50 % |
| wait-in-open-state | 10 s |
| permitted-calls-in-half-open-state | 3 |
| time-limit | 4 s |

- **CLOSED** → calls pass, failures are counted. **OPEN** → rejected immediately with
  `CallNotPermittedException`, no network call. **HALF_OPEN** → after 10 s, 3 test calls decide.
- `FeignException.NotFound` (404) and `FeignException.BadRequest` (400) are **ignored** by the breaker:
  an unknown event does not mean that event-service is down.
- Connection refused, timeouts and 5xx are **failures**.

### HTTP statuses returned by booking-service

| Situation | Exception | Status |
|---|---|---|
| unknown event | `FeignException.NotFound` | **404** (kept) |
| event-service down / timeout | `RetryableException`, `TimeoutException` | **503** |
| no instance in Eureka | `FeignException.ServiceUnavailable` | **503** |
| circuit OPEN | `CallNotPermittedException` | **503** (fast rejection) |
| other remote error | `FeignException` | 502 |

No fallback returns a fake "available" event, and no booking is ever confirmed during an outage.

### Exercise — provoke and measure the opening

    RESERVATION_URL=http://localhost:8083/api/bookings
    RESERVATION_JSON='{"eventId":1,"customerId":1,"quantity":2}'

    # 1) event-service running: unknown event -> 404, repeat at least 4 times, then an existing one -> 201
    curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST "$RESERVATION_URL" \
         -H "Content-Type: application/json" --data '{"eventId":999,"customerId":1,"quantity":2}'

    # 2) stop event-service, then 10 sequential bookings
    for i in $(seq 1 10); do
      printf "Réservation %02d — " "$i"
      curl -sS -o /dev/null -w "HTTP %{http_code} — %{time_total}s\n" \
        -X POST "$RESERVATION_URL" \
        -H "Content-Type: application/json" \
        --data "$RESERVATION_JSON"
    done

Expected: every call answers **503**, never 201. Failures are counted from the 5th recorded call
(minimum-number-of-calls = 5): with event-service stopped from the start the circuit opens on the
5th failure (5/5 = 100 % ≥ 50 %); if one successful booking was recorded just before (step 1),
the window already holds it and the circuit opens on the 4th failure (4/5 = 80 %).
After the opening, the remaining calls are rejected without any network call.
A local "connection refused" is already fast, so the time gain is mostly visible when
event-service is slow (timeout).

`CircuitBreakerTest` automates this scenario (404s ignored, then outage → all 503, circuit OPEN).

# OrderFlow: Event-Driven Order Processing

[![CI](https://github.com/vagdevi06/orderflow/actions/workflows/ci.yml/badge.svg)](https://github.com/vagdevi06/orderflow/actions/workflows/ci.yml)

An online store backend split into three Spring Boot microservices that communicate through Kafka, with a React dashboard that shows each order's progress live. If a payment fails, the reserved stock is released and the order is cancelled automatically.

![OrderFlow dashboard](docs/dashboard.png)

**Stack:** Java 21 · Spring Boot 4.2 · Apache Kafka · PostgreSQL · Redis · Flyway · React · TypeScript · Docker Compose · Testcontainers · GitHub Actions

## Run it

You only need Docker.

```bash
git clone https://github.com/vagdevi06/orderflow.git
cd orderflow
docker compose --profile app up -d --build
```

Open http://localhost:3000 and try these orders:

| Order | Result |
|---|---|
| 1 Laptop Stand | Confirmed |
| 3 Limited Edition Headphones | Cancelled: only 2 in stock |
| 4 27-inch Monitors | Cancelled: payment over $1,000 is declined, and the stock is put back |

## How it works

```mermaid
sequenceDiagram
    participant UI as React dashboard
    participant O as Order service
    participant I as Inventory service
    participant P as Payment service
    UI->>O: POST /api/orders
    O-->>I: order-created
    alt enough stock
        I-->>O: stock-reserved
        I-->>P: stock-reserved
        alt payment succeeds
            P-->>O: payment-completed (order confirmed)
        else payment fails
            P-->>O: payment-failed (order cancelled)
            P-->>I: payment-failed (stock released)
        end
    else not enough stock
        I-->>O: stock-rejected (order cancelled)
    end
```

Dashed arrows are Kafka events. Each service has its own database.

## Design decisions

- **Saga instead of a distributed transaction.** Each service commits locally and publishes an event. A failed payment triggers a compensating action that releases the stock.
- **Transactional outbox.** The event is saved in the same database transaction as the change it describes, then sent to Kafka by a background job. A crash can't leave an order saved without its event.
- **Idempotent consumers.** Kafka can deliver a message more than once, so each service ignores events it has already handled.
- **No overselling.** Product rows are locked in a fixed order while stock is checked, which prevents both overselling and deadlocks.
- **Selective caching.** Product names and prices are cached in Redis. Stock levels are not, because they change with every order.
- **Dead-letter topics.** A message that keeps failing is moved aside after three retries, so it can't block the others.

## Tests

The tests run against real PostgreSQL, Kafka and Redis containers using Testcontainers. One of them has 20 customers compete for the last 2 items at the same moment and checks that exactly 2 succeed.

```bash
cd inventory-service && ./mvnw test
```

## Limitations and next steps

- Payments are simulated, and there is no login.
- The outbox code is copied into each service. With more services, it would become a shared library.
- The dashboard polls every 1.5 seconds. Server-sent events would be more efficient.

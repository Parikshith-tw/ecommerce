# E-Commerce Microservices Platform

A resilient, event-driven e-commerce microservices backend built with Java 21, Spring Boot 3.x, PostgreSQL, Kafka (KRaft), OpenTelemetry, and Resilience4j.

---

## 🏗️ Architecture Overview

The system consists of four microservices and supporting infrastructure orchestrating checkout flows asynchronously:

```mermaid
graph TD
    %% Services
    BFF[BFF Gateway <br> Port 8083]
    CS[Cart Service <br> Port 8082]
    OS[Order Service <br> Port 8081]
    PS[Product Service <br> Port 8080]

    %% Databases
    CartDB[(Cart DB <br> Port 5434)]
    OrderDB[(Order DB <br> Port 5433)]
    ProductDB[(Product DB <br> Port 5432)]

    %% Broker
    Kafka[Kafka Broker <br> Port 9092]

    %% Connections
    BFF --> CS
    BFF --> OS
    BFF --> PS

    CS --> CartDB
    OS --> OrderDB
    PS --> ProductDB

    OS -- "OrderPlacedEvent" --> Kafka
    Kafka -- "OrderPlacedEvent" --> PS
    PS -- "InventoryReservedEvent" --> Kafka
    Kafka -- "InventoryReservedEvent" --> OS
```

### Key Architectural Patterns
* **Backend for Frontend (BFF) Gateway:** Single entry point routing requests, protecting internal networks, and handling rate/fault boundaries.
* **Choreographed Saga Pattern:** Asynchronous distributed transactions spanning services without blocking calls.
* **Transactional Outbox Pattern:** Ensures atomic database updates and guaranteed "at-least-once" event publication to Kafka.
* **Deduplication / Idempotent Consumers:** Uses a `processed_events` schema to filter duplicate messages.
* **Fault Tolerance:** Circuit Breakers & Retries (Resilience4j) with graceful fallback behaviors.
* **Observability:** Distributed tracing (OpenTelemetry $\rightarrow$ Jaeger) and scrapeable metrics (Actuator $\rightarrow$ Prometheus).

---

## 🛠️ Technology Stack
* **Runtime:** Java 21 (virtual threads enabled)
* **Framework:** Spring Boot 3.x
* **Database:** PostgreSQL (with Flyway migration control)
* **Message Broker:** Apache Kafka (running in KRaft mode)
* **Resilience:** Resilience4j
* **Observability:** Micrometer, OpenTelemetry, Jaeger, Prometheus

---

## 🚀 Running the Platform

Ensure you have Docker and Docker Compose installed, then execute:

```bash
docker-compose up -d --build
```

To view container statuses:
```bash
docker-compose ps
```

---

## 📖 API Directory (BFF Gateway - Port 8083)

| Endpoint | Method | Headers | Description |
| :--- | :---: | :---: | :--- |
| `/api/v1/products` | `GET` | - | Query and search seeded items |
| `/api/v1/products/{id}` | `GET` | - | Retrieve detailed product and stock |
| `/api/v1/cart` | `GET` | `X-User-Id: <UUID>` | Fetch active shopping cart |
| `/api/v1/cart/items` | `POST` | `X-User-Id: <UUID>` | Add item to cart (stock-validated) |
| `/api/v1/orders` | `POST` | `X-User-Id: <UUID>` | Initiate checkout (async Saga entry) |
| `/api/v1/orders/{id}/track` | `GET` | - | Get live tracking milestones |

---

## 📊 Monitoring & Visualisation Dashboards

Once the containers are active, you can access the following dashboards:

1. **Distributed Tracing (Jaeger):**
   * URL: [http://localhost:16686](http://localhost:16686)
   * View latency maps and distributed call chains.
2. **Metrics Dashboard (Prometheus):**
   * URL: [http://localhost:9090](http://localhost:9090)
   * Run custom metrics queries (e.g. `business_product_queries_total`).

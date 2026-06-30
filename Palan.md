### 2.1 Product Catalog Context
* **Responsibility:** Search, browse, categorize products, and track real-time warehouse availability.
* **Core Aggregates:** `Product`, `Category`, `InventoryItem`.
* **Database Strategy:** PostgreSQL (Relational schema managed via Flyway). Optimized with read-replicas or a search-index if required for high-volume browsing.

### 2.2 Cart & Checkout Context
* **Responsibility:** Active user shopping carts, adding/removing items, price calculations, and temporary reservation holding.
* **Core Aggregates:** `Cart`, `CartItem`.
* **Database Strategy:** Ephemeral data profile. PostgreSQL with isolated schema, or optimized via an in-memory/NoSQL key-value store (e.g., Redis) for high-frequency writes.

### 2.3 Order & Fulfillment Context
* **Responsibility:** Immutable order placement, payment verification state orchestration, status tracking, and historical lookup.
* **Core Aggregates:** `Order`, `OrderItem`, `OrderStatusHistory`.
* **Database Strategy:** PostgreSQL (Relational schema with strict ACID properties).

---

## 3. Technology Stack & Language Standardization

Agents must enforce the following strict technical parameters across all created codebases:

| Component | Standard Technology | Implementation Requirement |
| :--- | :--- | :--- |
| **Language Runtime** | Java 21 (LTS) | Baseline for all microservices compiles. |
| **Framework Base** | Spring Boot 3.x / Spring Framework 6 | Core dependency injection, security, and web stack. |
| **Data Layer** | Spring Data JPA / Hibernate | Object-Relational Mapping (ORM). |
| **Migration Engine** | Flyway | Structured SQL migration scripts versioned in source control. |
| **API Contract** | OpenAPI 3.0 / Swagger | Automated schema generation and validation. |
| **Concurrency Engine** | Loom Virtual Threads | Enabled globally via configuration. |
| **Containerization** | Docker / Buildpacks | Multi-stage, non-root user lightweight container images. |

### 3.1 Advanced Java 21 Feature Enforcement
All agents generating codebase components must utilize modern Java language semantics:

* **Records:** Use `record` constructs for all Data Transfer Objects (DTOs), API Request/Response payloads, and internal messaging contracts.
    ```java
    public record ProductResponse(UUID id, String name, String sku, BigDecimal price, boolean isAvailable) {}
    ```
* **Pattern Matching for Switch:** Leverage advanced pattern matching for handling domain states, events, and complex condition branches cleanly.
    ```java
    public BigDecimal calculateDiscount(OrderType orderType) {
        return switch(orderType) {
            case VIP(String tier) -> tier.equals("GOLD") ? new BigDecimal("0.20") : new BigDecimal("0.10");
            case Standard standard -> BigDecimal.ZERO;
        };
    }
    ```
* **Virtual Threads:** Optimize I/O bound processing by turning on Virtual Threads in `application.yml` to shift thread allocation away from costly platform OS threads.
    ```yaml
    spring:
      threads:
        virtual:
          enabled: true
    ```

---

## 4. API-First & Service Specifications

Every service must provide an isolated, fully compliant OpenAPI specification prior to business logic instantiation.

### 4.1 Product Catalog Service API
* **`GET /api/v1/products`**
    * *Parameters:* `search` (string), `category` (string), `page` (int), `size` (int).
    * *Response:* `200 OK` with pageable array of products.
* **`GET /api/v1/products/{id}`**
    * *Response:* `200 OK` detailed product entity, `404 Not Found`.

### 4.2 Cart Service API
* **`GET /api/v1/cart`**
    * *Security:* Authorized via user context jwt.
    * *Response:* Active cart structure and aggregate total.
* **`POST /api/v1/cart/items`**
    * *Payload:* `{ "productId": "UUID", "quantity": 2 }`
    * *Response:* `200 OK` / `422 Unprocessable Entity` (insufficient stock).

### 4.3 Order Service API
* **`POST /api/v1/orders`**
    * *Payload:* `{ "shippingAddressId": "UUID", "paymentMethodId": "UUID" }`
    * *Response:* `201 Created` with Order payload.
* **`GET /api/v1/orders/{id}/track`**
    * *Response:* Live order tracking milestone data.

---

## 5. Functional Implementation Matrix

To assist processing workflows, use this step-by-step feature development path:


## 5. Event-Driven Architecture & Distributed Transactions

This section dictates how the agent must handle asynchronous state synchronization, eventual consistency, and workflow orchestration across microservice boundaries.

### 5.1 Technology Selection & Infrastructure
* **Message Broker:** Apache Kafka (preferred) or RabbitMQ, defined as a service within `docker-compose.yml`.
* **Database Driver Strategy:** Every service must use standard ACID relational transactions to support the outbox mechanics before emitting events.

---

### 5.2 Transactional Outbox Pattern
To prevent distributed data loss or phantom events (where a database write succeeds but the message broker publish fails, or vice versa), agents must strictly implement the **Transactional Outbox Pattern**.
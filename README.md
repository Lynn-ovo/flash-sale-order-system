# Seckill System

A high-concurrency flash-sale backend built with **Spring Boot, Redis, RabbitMQ, and PostgreSQL**. The system uses an atomic Redis Lua script for inventory reservation and RabbitMQ for asynchronous order processing.

## Features

* Atomic stock deduction with Redis and Lua
* Inventory overselling prevention under concurrent requests
* Duplicate-purchase prevention per user and product
* Asynchronous order processing with RabbitMQ
* Idempotent order persistence backed by a database unique constraint
* Docker Compose setup for PostgreSQL, Redis, and RabbitMQ
* k6 load-testing script

## Tech Stack

| Technology      | Purpose                                                |
| --------------- | ------------------------------------------------------ |
| Spring Boot     | REST API and application framework                     |
| Redis           | High-speed inventory management and user deduplication |
| Lua Script      | Atomic stock validation and deduction                  |
| RabbitMQ        | Asynchronous order processing and peak shaving         |
| PostgreSQL      | Persistent product and order storage                   |
| Spring Data JPA | Database access                                        |
| Docker Compose  | Local infrastructure setup                             |
| k6              | Load and concurrency testing                           |

---

## Architecture

```text
                         ┌─────────────────────┐
                         │       Client        │
                         └──────────┬──────────┘
                                    │
                                    ▼
                         ┌─────────────────────┐
                         │ SeckillController   │
                         └──────────┬──────────┘
                                    │
                                    ▼
                         ┌─────────────────────┐
                         │   SeckillService    │
                         └──────────┬──────────┘
                                    │
                                    ▼
                    ┌──────────────────────────────┐
                    │ Redis Lua Script             │
                    │                              │
                    │ 1. Check stock               │
                    │ 2. Check duplicate purchase  │
                    │ 3. Deduct stock atomically   │
                    └──────────────┬───────────────┘
                                   │
                    ┌──────────────┴──────────────┐
                    │                             │
             Failed request                Successful request
          (sold out / duplicate)                  │
                    │                             ▼
                    │                    ┌──────────────────┐
                    │                    │    RabbitMQ      │
                    │                    └────────┬─────────┘
                    │                             │
                    │                             ▼
                    │                    ┌──────────────────┐
                    │                    │ OrderConsumer    │
                    │                    └────────┬─────────┘
                    │                             │
                    │                             ▼
                    │                    ┌──────────────────┐
                    └──────────────────► │   PostgreSQL     │
                                         │     Orders       │
                                         └──────────────────┘
```

---

## How It Works

When a purchase request arrives, `SeckillService` executes a Redis Lua script that checks stock, checks whether the user has already purchased the product, and deducts inventory as one atomic operation.

If the reservation succeeds, an order message is published to RabbitMQ. `OrderConsumer` consumes the message asynchronously and persists the order to PostgreSQL. A unique constraint on `(user_id, product_id)` provides an additional safeguard against duplicate orders.

---

## Project Structure

```text
seckill-system/
├── pom.xml
├── docker-compose.yml
├── loadtest/
│   └── seckill_load_test.js
│
└── src/main/
    ├── resources/
    │   ├── application.yml
    │   └── scripts/
    │       └── seckill_stock.lua
    │
    └── java/com/example/seckill/
        ├── SeckillApplication.java
        │
        ├── config/
        │   ├── RedisConfig.java
        │   └── RabbitMQConfig.java
        │
        ├── controller/
        │   └── SeckillController.java
        │
        ├── dto/
        │   ├── SeckillRequest.java
        │   └── OrderMessage.java
        │
        ├── entity/
        │   ├── Product.java
        │   └── Order.java
        │
        ├── repository/
        │
        ├── service/
        │   ├── SeckillService.java
        │   └── OrderConsumer.java
        │
        └── exception/
```

---

## Running Locally

### Prerequisites

Make sure the following tools are installed:

* Java
* Maven
* Docker
* Docker Compose
* k6

### 1. Start the infrastructure

Start PostgreSQL, Redis, and RabbitMQ:

```bash
docker compose up -d
```

### 2. Start the application

```bash
mvn spring-boot:run
```

The required database tables are created automatically through the configured JPA schema settings.

### 3. Create a test product

After the application has created the tables:

```bash
docker exec -it seckill-system-postgres-1 \
  psql -U postgres -d seckill \
  -c "INSERT INTO products (name, price, stock, status)
      VALUES ('Test Product', 9.9, 100, 'ONGOING');"
```

### 4. Warm up inventory in Redis

Before starting the flash sale, load the product inventory into Redis:

```bash
curl -X POST \
  http://localhost:8080/api/seckill/warmup/1
```

### 5. Send a purchase request

```bash
curl -X POST \
  http://localhost:8080/api/seckill/1 \
  -H "Content-Type: application/json" \
  -d '{"userId":1001,"productId":1}'
```

A successful request reserves inventory in Redis and publishes an order message to RabbitMQ. The order is then persisted asynchronously by `OrderConsumer`.

---

## Load Testing

The project includes a k6 load-testing script:

```text
loadtest/seckill_load_test.js
```

Run:

```bash
k6 run loadtest/seckill_load_test.js
```

The test simulates concurrent users attempting to purchase a product with limited inventory.

### Verify the result

After the test finishes:

```sql
SELECT COUNT(*)
FROM orders
WHERE product_id = 1;
```

With an initial stock of 100, the final number of orders should not exceed 100 regardless of the number of concurrent purchase attempts.

## Design Notes

* **Redis + Lua:** stock validation, duplicate checking, and stock deduction are executed atomically to avoid race conditions.
* **RabbitMQ:** successful reservations are queued so database writes can be processed asynchronously instead of directly on the request path.
* **Idempotency:** the consumer checks for an existing order, while the database unique constraint provides a final safeguard against duplicate persistence.
* **Consistency:** Redis handles real-time inventory reservations during the flash-sale flow, while PostgreSQL stores durable order records asynchronously.

## Limitations

This is a demonstration project rather than a production-ready flash-sale platform. Possible extensions include reliable compensation when message publishing fails, dead-letter queues and retries, Redis/database reconciliation, API rate limiting, authentication, observability, and multi-instance deployment.

# Shop E-Commerce

A Java 17 / Spring Boot 3 REST application with a Bootstrap storefront. JPA creates/updates tables for local development; `database/schema.sql` is the MySQL reference schema and seed script.

## Requirements and startup

- Docker with the Compose plugin

Copy `.env.example` to `.env`, replace every placeholder with unique local secrets, and start the complete stack:

```powershell
Copy-Item .env.example .env
# Edit .env and replace the example values.
docker compose -f compose.yml up --build -d
```

The Compose stack builds separate frontend (Nginx), backend (Spring Boot), and cart-service (Spring Boot) images. It also starts MySQL, Redis, RabbitMQ, and Redash (with its separate PostgreSQL metadata database). Open:

- Storefront/API: `http://localhost:8080`
- Redash: `http://localhost:5000`
- RabbitMQ management: `http://localhost:15672`

The frontend's port 8080 is published on all host interfaces. Nginx serves the frontend and routes `/api/cart` to the cart service and other `/api` requests to the backend. The backend and cart service are only reachable on the Compose network. For remote access, use `http://<server-public-ip>:8080` and allow inbound TCP port 8080 only from trusted IP addresses in the host or cloud firewall. The other published service ports remain bound to localhost.

The application creates/updates its MySQL schema via Hibernate and idempotently seeds a 15-product sample catalog across four categories, with locally served SVG images under `src/main/resources/static/images/products`. The same catalog is included in `database/schema.sql`. It also creates the configured local admin account if absent; use `APP_SEED_ADMIN_EMAIL` and `APP_SEED_ADMIN_PASSWORD` from `.env` to set its credentials. Public registration only assigns the CUSTOMER role.

Redash's `redash-init` service initializes its PostgreSQL metadata schema automatically. On first visit, complete Redash's initial administrator setup. Then add a MySQL data source with host `mysql`, port `3306`, database `shop_db`, and the `REDASH_MYSQL_USER` / `REDASH_MYSQL_PASSWORD` credentials from `.env`; the MySQL init script grants this account read-only access. Redis, RabbitMQ, MySQL, and Redash metadata ports are published only on localhost.

To stop the stack without removing persisted data, run `docker compose -f compose.yml down`. Do not use `down -v` unless you intend to delete the database and service data.

For running the backend outside Compose, install Java 17 and Maven 3.8+, run MySQL, Redis, and RabbitMQ separately, and configure the corresponding `DB_*`, `REDIS_*`, and `RABBITMQ_*` environment variables before `mvn spring-boot:run`. The default Spring profile is `backend`; use `SPRING_PROFILES_ACTIVE=cart` and a separate `SERVER_PORT` to run the cart API separately.

## Redis and RabbitMQ

- Product lists, individual products, and category lists are cached in Redis with a 5-minute TTL (15 minutes for categories). Product/category writes and checkout inventory updates evict the relevant catalog caches.
- After an order transaction commits, the app publishes JSON `ORDER_PLACED` and `ORDER_STATUS_CHANGED` events to the durable topic exchange `shop.events`. Routing keys are `order.placed` and `order.status.changed`; both are bound to the durable queue `shop.order-events`. The RabbitMQ management console is available at `http://localhost:15672`; use `RABBITMQ_USERNAME` and `RABBITMQ_PASSWORD` from `.env`.
- Events are published after the database commit, so a failed broker publish is logged rather than rolling back an already-committed order. For guaranteed delivery across broker outages, add a transactional outbox before using the event stream for critical downstream work.

## Redash

Redash is a separate analytics service, not embedded in Spring Boot. Its metadata is stored in its own PostgreSQL database; the MySQL shop database is connected as a read-only query source. Create queries and dashboards in the Redash UI after configuring that data source.

## Folder structure

```text
src/main/java/com/example/shop/
  config/       Security, cache, RabbitMQ, starter data
  controller/   Auth, product, category, cart, order, admin REST controllers
  dto/          Validated request/response records
  events/       Order events and after-commit RabbitMQ publisher
  exception/    API error handling and not-found exception
  model/        JPA entities and enums
  repository/   Spring Data repositories
  security/     JWT filter/service and UserDetails service
  service/      Authentication, catalog, cart and order logic
  ShopApplication.java
src/main/resources/
  application.properties
  static/       index.html, css/app.css, js/app.js
database/schema.sql
database/init/  MySQL initialization for the Redash read-only account
postman/E-Commerce.postman_collection.json
Dockerfile                 Backend and cart image targets
Dockerfile.frontend        Nginx frontend image
nginx/default.conf         Frontend API routing
compose.yml
.env.example
```

## API

All responses and request bodies use JSON unless noted. Send `Authorization: Bearer <token>` on secured endpoints. `ADMIN` operations require the ADMIN role; cart and customer order history require CUSTOMER.

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register customer (`name`, `email`, `password`) |
| POST | `/api/auth/login` | Public | Login; returns JWT and user identity |
| GET | `/api/products?q=&categoryId=` | Public | Browse, search by name, filter by category |
| GET | `/api/products/{id}` | Public | Product details |
| POST / PUT / DELETE | `/api/products[/{id}]` | ADMIN | Manage products |
| GET | `/api/categories` | Public | List categories |
| POST / PUT / DELETE | `/api/categories[/{id}]` | ADMIN | Manage categories |
| GET | `/api/cart` | CUSTOMER | View current cart (cart service) |
| POST | `/api/cart/items/{productId}?quantity=1` | CUSTOMER | Add quantity to cart (cart service) |
| PUT / DELETE | `/api/cart/items/{productId}` | CUSTOMER | Update quantity (`{"quantity":2}`) / remove item (cart service) |
| POST | `/api/orders` | CUSTOMER | Place order from cart and decrement inventory |
| GET | `/api/orders/my` | CUSTOMER | Customer order history |
| GET | `/api/orders` | ADMIN | View every order |
| PATCH | `/api/orders/{id}/status` | ADMIN | Change status (`PLACED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`) |
| GET | `/api/admin/users` | ADMIN | List users |

Validation errors return HTTP 400 with field details. Missing resources return 404 and conflicts (for example deleting a referenced category) return 409. Cart/order calculations use decimal monetary values and checkout revalidates stock within a transaction.

## Postman

Import `postman/E-Commerce.postman_collection.json`. Run the login request to save the JWT into the collection's `token` variable. For customer-only flows, log in with a registered customer; use the seeded administrator for admin endpoints.
# Realtime-project

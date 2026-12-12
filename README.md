# Gridstore

By nuzhee.

Gridstore is an online store for PC components. Customers can search by name, category, or specifications and filter by price and availability. PC Builder checks whether the selected parts work together and lets customers add the build to their cart.

Prices are in Kyrgyz soms (KGS). At checkout, Gridstore updates stock levels and records the purchase price of each item.

## Setup

Gridstore requires JDK 25, Maven, and PostgreSQL. It uses Spring Boot, Spring Security, Thymeleaf, and JdbcTemplate.

Connect to PostgreSQL and create the database. Keep the double quotes to preserve the capital G.

```sql
CREATE DATABASE "Gridstore";
```

Open PowerShell in the project root, replace the placeholders with your passwords, and start the application.

```powershell
$env:GRIDSTORE_DB_PASSWORD = "<PostgreSQL password>"
$env:GRIDSTORE_CLIENT_PASSWORD = "<customer password>"
$env:GRIDSTORE_WORKER_PASSWORD = "<employee password>"
$env:GRIDSTORE_ADMIN_PASSWORD = "<admin password>"

mvn spring-boot:run
```

Open the [catalog](http://localhost:8080/catalog) or [sign in](http://localhost:8080/login).

By default, Gridstore connects to `jdbc:postgresql://localhost:5432/Gridstore` as `postgres`. To use a different database URL or username, set `GRIDSTORE_DB_URL` or `GRIDSTORE_DB_USER` before starting the application. See [application.properties](src/main/resources/application.properties) for the connection settings.

On first startup, Gridstore runs [schema.sql](src/main/resources/schema.sql) to create the tables and populate the catalog.

Set `GROQ_API_KEY` to enable chat in PC Builder. All other features work without it.

## User accounts

| Username | Permissions |
| --- | --- |
| `client` | Build a PC, place orders, view order history, and track order status |
| `worker` | View order details, start processing orders, and mark them as complete |
| `admin` | Add, edit, and delete products, update prices, and manage stock |

At startup, Gridstore creates an account only if its password is set. Changing the environment variable does not reset an existing account's password.

## Routes

| Method | Path | Description |
| --- | --- | --- |
| GET | `/` | Redirect to the user's menu |
| GET, POST | `/login` | Show the sign-in form or sign in |
| POST | `/logout` | Sign out |
| GET | `/catalog` | Browse, search, and filter products |
| GET | `/api/products` | List products as JSON |
| GET | `/client`, `/worker`, `/admin` | Show the menu for each role |
| GET | `/client/build` | Open PC Builder |
| POST | `/client/build/check` | Check component compatibility |
| POST | `/client/build/cart` | Add the build to the cart |
| POST | `/client/build/ask`, `/client/build/clear-chat` | Ask a question or clear the chat |
| GET | `/client/cart` | View the cart |
| POST | `/client/cart/{id}/add` | Add a product to the cart |
| POST | `/client/cart/{id}/quantity` | Update the quantity |
| POST | `/client/cart/{id}/remove` | Remove a product from the cart |
| POST | `/client/cart/checkout` | Place an order |
| GET | `/client/orders` | View the customer's orders |
| GET | `/worker/orders` | View all orders |
| GET | `/worker/orders/{id}` | View order items |
| POST | `/worker/orders/{id}/status` | Advance the order to the next status |
| GET | `/admin/products` | List and search products |
| GET, POST | `/admin/products/new` | Show the form or create a product |
| GET, POST | `/admin/products/{id}/edit` | Show the form or save changes to a product |
| POST | `/admin/products/{id}/price` | Update the price |
| POST | `/admin/products/{id}/delete` | Delete a product |

## Tests

```sh
mvn test
```

Unit tests run without a database. The integration test requires an empty PostgreSQL database named `gridstore_test` on `127.0.0.1`, owned by the `gridstore_test` user. Set `GRIDSTORE_TEST_PASSWORD` before running the tests. Set `GRIDSTORE_TEST_PORT` if PostgreSQL uses a port other than `5432`.

Maven skips the integration test if the password is unset. Use a fresh database for each run because the test leaves its tables and data in place.

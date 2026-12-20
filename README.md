# Gridstore

**Author:** Nurzhigit A  
**GitHub Repository:** https://github.com/nuzhee/Gridstore

Gridstore is an online store for PC components. Customers can search for products by name, category, or specifications and filter them by price and availability.

The website also includes a PC Builder that checks whether selected components are compatible with each other. For example, if a motherboard requires DDR5 and the selected memory kit uses DDR4, PC Builder shows the compatibility issue. It also checks CPU sockets, cooler compatibility, and memory capacity.

Customers can order individual components or add their entire PC build to the shopping cart.

## Technologies

| Technology | Purpose |
| --- | --- |
| Java 25 | Main programming language |
| Spring Boot | Web application framework |
| Spring Security | Authentication and role-based access control |
| Thymeleaf | Server-side HTML rendering |
| PostgreSQL | Relational database |
| JdbcTemplate | Database operations |
| Maven | Dependency management and application build |
| Groq API | Optional AI assistant for PC Builder |

## Setup

### 1. Requirements

Make sure you have the following installed:

- JDK 25
- Maven
- PostgreSQL
- Git

### 2. Clone the repository

```powershell
git clone https://github.com/nuzhee/Gridstore.git
cd Gridstore
```

### 3. Create the database

Connect to PostgreSQL and execute the following SQL statement. Keep the double quotes to preserve the capital G.

```sql
CREATE DATABASE "Gridstore";
```

By default, Gridstore uses the following database settings:

| Parameter | Default value |
| --- | --- |
| Host | localhost |
| Port | 5432 |
| Database | Gridstore |
| Username | postgres |

To use a different database URL or username, set `GRIDSTORE_DB_URL` or `GRIDSTORE_DB_USER` before starting the application.

### 4. Configure environment variables

Open PowerShell in the project root and replace the placeholders with your passwords.

```powershell
$env:GRIDSTORE_DB_PASSWORD = "<PostgreSQL password>"
$env:GRIDSTORE_CLIENT_PASSWORD = "<customer password>"
$env:GRIDSTORE_WORKER_PASSWORD = "<employee password>"
$env:GRIDSTORE_ADMIN_PASSWORD = "<admin password>"
```

To enable the AI assistant in PC Builder, set the following optional environment variable:

```powershell
$env:GROQ_API_KEY = "<your API key>"
```

Component compatibility checks work without an API key.

### 5. Run the application

Run the following command in the same PowerShell session:

```powershell
mvn spring-boot:run
```

After the application starts, open one of the following pages:

- [Product catalog](http://localhost:8080/catalog)
- [Login page](http://localhost:8080/login)

Gridstore automatically runs `schema.sql` during startup to initialize the database and populate the catalog.

## User accounts

Gridstore uses three predefined user roles.

| Username | Permissions |
| --- | --- |
| `client` | Browse products, build a PC, manage the shopping cart, place orders, and track order status |
| `worker` | View customer orders, check order details, and update order status |
| `admin` | Add, edit, and delete products, update prices, and manage stock |

Each account is created automatically at startup if its password is provided and the account does not already exist.

Passwords are stored in the database as hashes. Changing an environment variable does not reset the password of an existing account.

Visitors can browse the product catalog without signing in.

## Main features

### Customer

- Search products by name and specifications.
- Filter products by category, price, and availability.
- Select PC components and check their compatibility.
- Ask the AI assistant questions about a PC build.
- Add individual products or an entire PC build to the cart.
- Change product quantities and remove items from the cart.
- Place orders and view order history.

### Worker

- View customer orders.
- Check the products and quantities in each order.
- Start processing new orders.
- Mark processed orders as completed.

Each order goes through three statuses:

`NEW` → `PROCESSING` → `COMPLETED`

### Administrator

- View and search the product catalog.
- Add new products with category-specific specifications.
- Edit existing product information.
- Update product prices and stock quantities.
- Delete products.

## Project architecture

Gridstore uses a layered architecture. Controllers handle HTTP requests, services contain business logic, and repositories communicate with PostgreSQL.

Spring manages dependencies through constructor injection.

The main Java packages are located in [src/main/java/com/gridstore](src/main/java/com/gridstore).

| Package | Responsibility |
| --- | --- |
| [model](src/main/java/com/gridstore/model) | Domain classes, product types, orders, and PC builds |
| [controller](src/main/java/com/gridstore/controller) | HTTP requests, form submission, and page navigation |
| [service](src/main/java/com/gridstore/service) | Business rules, validation, order processing, and compatibility checks |
| [repository](src/main/java/com/gridstore/repository) | Repository interfaces and their JdbcTemplate implementations |
| [exception](src/main/java/com/gridstore/exception) | Custom exceptions for stock and product changes |

### Object-Oriented Programming

The `Product` class contains common product properties such as ID, brand, model, price, and stock.

Different PC components extend the `Product` class and have their own specifications.

For example:

- `Processor` stores the CPU socket.
- `Motherboard` stores the supported CPU socket and memory type.
- `MemoryKit` stores the memory type and capacity.
- `CpuCooler` stores information about supported sockets.

The `PcBuild` class uses these specifications to check component compatibility.

Database operations are defined through the `ProductRepository` and `OrderRepository` interfaces. Their implementations, `JdbcProductRepository` and `JdbcOrderRepository`, use JdbcTemplate to execute SQL queries.

## Database

Gridstore uses PostgreSQL to store products, component specifications, user accounts, and orders.

### Main tables

| Table | Description |
| --- | --- |
| `categories` | Product categories |
| `products` | Common product information, prices, and stock |
| `store_users` | Usernames, password hashes, and roles |
| `orders` | Customer orders and their current status |
| `order_items` | Individual items included in each order |

### Component specification tables

| Table | Component |
| --- | --- |
| `processors` | CPU |
| `motherboards` | Motherboard |
| `memory_kits` | RAM |
| `graphics_cards` | GPU |
| `power_supplies` | Power supply |
| `pc_cases` | PC case |
| `cpu_coolers` | CPU cooler |
| `storage_drives` | Storage drive |

### Database relationships

- One category can contain multiple products (1:N).
- One customer can place multiple orders (1:N).
- One order can contain multiple order items (1:N).
- One order can contain multiple products, and the same product can appear in multiple orders (N:M).

The `order_items` table connects orders and products.

### Configuration files

| File | Purpose |
| --- | --- |
| [application.properties](src/main/resources/application.properties) | Database connection and application settings |
| [schema.sql](src/main/resources/schema.sql) | Database schema, table creation, and initial catalog data |
| [pom.xml](pom.xml) | Maven dependencies and build configuration |

Initial product data is included in `schema.sql`, so a separate `data.sql` file is not required.

## Endpoints

### General

| Method | Path | Description |
| --- | --- | --- |
| GET | `/` | Redirect to the user's menu |
| GET, POST | `/login` | Show the login form or sign in |
| POST | `/logout` | Sign out |
| GET | `/catalog` | Browse, search, and filter products |
| GET | `/api/products` | Return products as JSON |
| GET | `/client` | Open the customer menu |
| GET | `/worker` | Open the employee menu |
| GET | `/admin` | Open the administrator menu |

### PC Builder

| Method | Path | Description |
| --- | --- | --- |
| GET | `/client/build` | Open PC Builder |
| POST | `/client/build/check` | Check component compatibility |
| POST | `/client/build/cart` | Add the build to the cart |
| POST | `/client/build/ask` | Send a question to the AI assistant |
| POST | `/client/build/clear-chat` | Clear the chat history |

### Shopping Cart and Orders

| Method | Path | Description |
| --- | --- | --- |
| GET | `/client/cart` | View the shopping cart |
| POST | `/client/cart/{id}/add` | Add a product to the cart |
| POST | `/client/cart/{id}/quantity` | Update product quantity |
| POST | `/client/cart/{id}/remove` | Remove a product from the cart |
| POST | `/client/cart/checkout` | Place an order |
| GET | `/client/orders` | View customer order history |

### Worker Panel

| Method | Path | Description |
| --- | --- | --- |
| GET | `/worker/orders` | View all orders |
| GET | `/worker/orders/{id}` | View order details |
| POST | `/worker/orders/{id}/status` | Advance the order to the next status |

### Admin Panel

| Method | Path | Description |
| --- | --- | --- |
| GET | `/admin/products` | List and search products |
| GET, POST | `/admin/products/new` | Show the form or create a product |
| GET, POST | `/admin/products/{id}/edit` | Show the form or save product changes |
| POST | `/admin/products/{id}/price` | Update the product price |
| POST | `/admin/products/{id}/delete` | Delete a product |

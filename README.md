# Artisan Connect

Artisan Connect is a full-stack e-commerce platform for handmade Indian artisan products. It connects customers with artisan makers and provides role-based flows for **Customers**, **Artisans**, and **Admins**.

> **Important:** The root [`index.html`](./index.html) is the approved UI reference. The Spring Boot application serves the integrated copy from `src/main/resources/static/index.html` with the same layout, styling, sections, IDs, and function names.

## Overview

- **Storefront**: browse categories and handmade products (pottery, paintings, jewellery, textiles, woodcraft, handicrafts).
- **Customer**: register/login, wishlist, cart, checkout/orders, reviews, saved addresses.
- **Artisan**: manage profile and own products, view artisan stats/orders.
- **Admin**: dashboard metrics, manage users/artisans/orders/categories, demo reset.
- **Currency**: INR (₹).

## Tech Stack

- **Backend**: Java 17, Spring Boot, Spring Web, Spring Security (JWT), Spring Data JPA (Hibernate)
- **Database**: MySQL 8 (target/production-like local DB)
- **Optional smoke-test DB**: H2 in-memory (profile `local`) — **not a substitute for MySQL**
- **Build**: Maven
- **Frontend reference**: `index.html` (vanilla HTML/CSS/JS, approved)

## Repository Structure

```text
.
├── database/
│   ├── schema.sql              # MySQL 8 schema (CREATE DATABASE/TABLES, FKs, indexes)
│   └── sample-data.sql         # Seed data matching the approved frontend
├── docs/
│   └── API.md                  # REST API contract
├── src/
│   ├── main/java/              # Spring Boot source
│   └── main/resources/
│       ├── application*.properties
│       └── static/             # Served frontend: index.html, css/style.css, js/*.js
├── index.html                  # Approved frontend reference (kept unchanged)
├── pom.xml                     # Maven build (owned by backend engineer)
└── README.md
```

## Prerequisites

Install the following before running the project:

1. **JDK 17+** (Java 17 recommended)
   - Verify: `java -version`
2. **Maven 3.9+** (or use the Maven wrapper if present)
   - Verify: `mvn -version`
3. **MySQL 8.0+**
   - Verify: `mysql --version`
4. **VS Code** (recommended) with extensions:
   - *Extension Pack for Java*
   - *Spring Boot Extension Pack* (optional but helpful)

> Windows PowerShell note: commands below are shown for PowerShell.

## MySQL Setup (Required for real verification)

> **Real MySQL verification requires a running MySQL 8 server.**  
> The H2 `local` profile is only for quick smoke tests and **is not a substitute for MySQL validation**.

### 1. Start MySQL 8

On this machine the MySQL 8 service is `MySQL80` (MySQL 8.0.46, listening on `127.0.0.1:3306`). Start it from PowerShell (run as Administrator if prompted):

```powershell
Start-Service MySQL80
# Equivalent: net start MySQL80
```

Stop it with:

```powershell
Stop-Service MySQL80
# Equivalent: net stop MySQL80
```

Confirm it is listening:

```powershell
Get-NetTCPConnection -LocalPort 3306 -State Listen
```

The local `src/main/resources/application.properties` is configured with username `root` and password `Test@12345`. Change this for any shared or deployed environment.

### 2. Create DB and load schema

From the project root in PowerShell:

```powershell
# Open MySQL shell (you will be prompted for password)
mysql -u root -p
```

Then run inside the MySQL prompt:

```sql
SOURCE C:/Users/DELL/OneDrive/Desktop/Default Project/database/schema.sql;
SOURCE C:/Users/DELL/OneDrive/Desktop/Default Project/database/sample-data.sql;
EXIT;
```

**Alternative (PowerShell, non-interactive prompt):**

```powershell
mysql -u root -p -e "SOURCE C:/Users/DELL/OneDrive/Desktop/Default Project/database/schema.sql;"
mysql -u root -p -e "SOURCE C:/Users/DELL/OneDrive/Desktop/Default Project/database/sample-data.sql;"
```

### 3. Verify the data

```powershell
mysql -u root -p artisan_connect -e "SHOW TABLES;"
mysql -u root -p artisan_connect -e "SELECT id, email, role FROM users;"
mysql -u root -p artisan_connect -e "SELECT id, name, price FROM products;"
```

Expected seed accounts/products include 3 users, 6 categories, 21 seeded products (including 9 budget-friendly items under Rs. 1000), 3 reviews, and 2 orders.

## Application Configuration

Configure the backend in `src/main/resources/application.properties` (or `application.yml`). Example:

```properties
# MySQL datasource (current local machine values)
spring.datasource.url=jdbc:mysql://localhost:3306/artisan_connect?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&characterEncoding=utf8
spring.datasource.username=root
spring.datasource.password=Test@12345
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA / Hibernate (schema is created by database/schema.sql)
spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# JWT (use a strong secret in real environments; min 32 chars for HS256)
app.jwt.secret=change-this-to-a-long-random-secret-key-at-least-32-chars
app.jwt.expiration-ms=86400000

# Image uploads (local folder)
app.upload.dir=uploads

# Multipart upload limits
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=10MB

# Server
server.port=8080
```

Notes:
- `spring.jpa.hibernate.ddl-auto=none` is used because the schema is managed by `database/schema.sql`.
- Do **not** commit real passwords/secrets.

## Running the Application

### Option A: Run with Maven (VS Code terminal / PowerShell)

From the project root:

```powershell
mvn spring-boot:run
```

The app starts at: `http://localhost:8080`

### Option B: Build a JAR and run

```powershell
mvn clean package
java -jar target/artisan-connect-1.0.0.jar
```

(If the packaged JAR name differs, use the file generated in `target/`.)

### Option C: Run from VS Code

1. Open the project folder in VS Code.
2. Let Java extensions finish importing the Maven project.
3. Open the Spring Boot main application class (in `src/main/java/...`).
4. Click **Run** / **Run Java**, or use the Spring Boot Dashboard.

## Optional H2 Smoke Test Profile (NOT MySQL)

For a quick smoke test when MySQL is not available, the backend may provide a `local` profile backed by H2:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=local'
```

**Important limitations:**
- H2 behavior can differ from MySQL 8 (SQL dialect, constraints, indexing, collations).
- Passing H2 smoke tests **does not** prove MySQL compatibility.
- Use this only for local smoke checks. **Real validation must be done against MySQL 8** using the scripts in `database/`.

## Default Login Credentials (Seed Data)

These users are inserted by `database/sample-data.sql` (BCrypt hashes stored in DB):

| Role     | Email                        | Password      | Notes |
|----------|------------------------------|---------------|-------|
| Admin    | `admin@artisanconnect.in`    | `Admin@123`   | Full admin access |
| Artisan  | `rameshwar@artisanconnect.in`| `Artisan@123` | Approved artisan (Rameshwar Kumhar) |
| Customer | `ananya@example.com`         | `Customer@123`| Demo customer (Ananya Sharma) |

## API Documentation

See [`docs/API.md`](./docs/API.md) for endpoint details, auth roles, request/response examples, DTO shapes, and error format.

Base URL: `http://localhost:8080/api/v1`

## Seed Data (Matches Approved Frontend)

`database/sample-data.sql` is aligned with the root `index.html` seed data:
- **6 categories**: Handicrafts, Handmade Jewellery, Pottery, Paintings, Wooden Crafts, Handloom and Textiles
- **21 seeded products**: 12 original showcase items + 9 budget-friendly items under Rs. 1000; exact names, INR prices, descriptions, image URLs, ratings, featured flags
- **3 reviews**: for product 1 (2 reviews) and product 2 (1 review)
- **2 orders**: `ORD-8492` (Shipped) and `ORD-8510` (Pending), associated to customer 1
- **Extras**: 1 cart with 1 item, 1 wishlist with 2 items, 1 default address

## Image Upload Notes

- Product images can be added via `POST /api/v1/products/{id}/images` (`multipart/form-data`, field `file`).
- Uploaded files should be stored under the configured `app.upload.dir` (default `uploads`).
- The backend exposes uploaded files at `/images/uploads/<filename>` and persists that URL in `product_images.image_url`.
- Seed data uses Unsplash image URLs, so the demo works without local uploads.
- Ensure the `uploads/` directory is writable and is **not committed** (see `.gitignore`).

## Testing Checklist

Use this checklist for manual verification against the running MySQL 8 instance (the checks below were completed on this machine; see the Verification Note):

### Database / Setup
- [ ] MySQL 8 service is running
- [ ] `database/schema.sql` runs without errors
- [ ] `database/sample-data.sql` runs without errors
- [ ] Seed counts are correct (users/categories/products/reviews/orders)

### Auth & Security
- [ ] Register customer and artisan
- [ ] Login as admin/artisan/customer
- [ ] `GET /api/v1/auth/me` returns current user with valid JWT
- [ ] Protected endpoints reject missing/invalid token (`401`)
- [ ] Role-restricted endpoints reject wrong role (`403`)

### Product & Catalog
- [ ] List categories
- [ ] List/filter/search products (`category`, `q`, `maxPrice`, `sort`, `featured`)
- [ ] Product detail returns images, artisan info, review count
- [ ] Artisan/Admin product CRUD works (owner checks enforced)
- [ ] Image upload and delete work

### Cart / Wishlist / Orders
- [ ] Add/update/remove cart items
- [ ] Add/remove wishlist items
- [ ] Checkout creates order with correct totals
- [ ] Customer can view own orders
- [ ] Order cancel works (only when allowed)
- [ ] Artisan/Admin can update order status

### Admin
- [ ] Dashboard metrics load
- [ ] Users/artisans/orders/activity endpoints load
- [ ] Enable/disable user works
- [ ] Demo reset works (demo environment only)

### Frontend / UX
- [ ] `/index.html` loads and renders categories/products from the API
- [ ] Responsive layout works on mobile/tablet/desktop
- [ ] No console errors in browser

## Troubleshooting

### MySQL connection fails
- Confirm MySQL 8 is running and listening on port `3306`.
- Check `spring.datasource.url`, username, and password.
- If you see auth plugin errors, ensure your JDBC driver is current and use `allowPublicKeyRetrieval=true` for local dev.

### `schema.sql` / `sample-data.sql` errors
- Run `schema.sql` before `sample-data.sql`.
- Make sure you are using **MySQL 8** (not MariaDB/MySQL 5.x compatibility assumptions).
- If re-running manually, `schema.sql` drops tables in FK-safe order; `sample-data.sql` also clears data.

### Port 8080 already in use
- Stop the other process or change `server.port` in `application.properties`.

### JWT/auth issues
- Ensure `jwt.secret` is set and long enough (32+ chars).
- Confirm `Authorization: Bearer <token>` header is sent.

### Image upload fails
- Confirm `app.upload.dir` exists or is creatable by the app.
- Check multipart size limits (`spring.servlet.multipart.*`).
- Verify request is `multipart/form-data` with field name `file`.

### "It works on H2 but not MySQL"
- This is expected risk because H2 is not MySQL. Re-test against MySQL 8 using the provided scripts.
- Check dialect, column types, FK constraints, and SQL syntax.

## Verification Note (Honest)

- `mvn -q -DskipTests compile` passes.
- `mvn test` passes 6 H2-backed smoke tests.
- Real MySQL validation **was performed** on this machine against MySQL 8 (local `MySQL80` service, version 8.0.46) on `127.0.0.1:3306` using `root` / `Test@12345`.
- `database/schema.sql` and `database/sample-data.sql` were loaded into `artisan_connect` and verified. The seed file now defines 21 products (12 original showcase items plus 9 budget-friendly items under Rs. 1000). The live database also contains user-created demo records, so its current totals are higher.
- The app was started with `mvn spring-boot:run` and checked live:
  - `GET /` → `200` (UI served from `static/index.html`)
  - `GET /api/v1/products` → `200`, currently 22 products (10 priced at or below Rs. 999)
  - `GET /api/v1/categories` → `200`, 6 categories
  - `POST /api/v1/auth/login` (admin) → `200` with JWT
  - `GET /api/v1/admin/dashboard` with JWT → `200` with live counts
  - Category CRUD, review creation, order status update, image upload/delete, and demo reset were also exercised successfully against MySQL 8.
- The H2 `local` profile is only for smoke testing and is **not** a substitute for MySQL validation.
- Running locally at `http://localhost:8080` is **not** a public deployment; no cloud hosting or domain was configured.


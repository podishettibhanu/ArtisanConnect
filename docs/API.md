# Artisan Connect REST API

Base URL: `http://localhost:8080/api/v1`

The API is stateless and uses JWT bearer tokens. Public frontend assets are served from `/`, `/index.html`, `/css/**`, `/js/**`, and uploaded images from `/images/uploads/**`.

## Authentication and roles

Roles: `CUSTOMER`, `ARTISAN`, `ADMIN`. Send the token returned by login/register as:

```http
Authorization: Bearer <jwt_token>
```

Access rules:

- Public: auth, contact, catalog GET endpoints, artisan directory GET endpoints, product reviews GET, static assets.
- Authenticated: cart, wishlist, orders, customer profile, logout.
- Artisan or admin: product writes and image upload/delete.
- Admin only: all `/admin/**` endpoints and category writes.
- Ownership is enforced in services: customers can only access their own cart/wishlist/orders; artisans can only manage their own products and orders containing their products.

### Error format

```json
{
  "timestamp": "2026-12-14T10:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/products"
}
```

Common statuses: `400` invalid input, `401` missing/invalid token, `403` forbidden, `404` not found, `409` duplicate resource, `500` unexpected error.

---

## Auth

### POST `/auth/register` — public

Registers a customer or artisan. Returns `200 OK`.

```json
{
  "role": "CUSTOMER",
  "name": "Ananya Sharma",
  "email": "ananya@example.com",
  "password": "Customer@123",
  "phone": "+91 98490 11223",
  "studio": "",
  "location": "",
  "specialty": "",
  "bio": ""
}
```

Role may be `CUSTOMER` or `ARTISAN`. `studio`, `location`, `specialty`, `bio`, and `phone` are optional.

### POST `/auth/login` — public

Returns `200 OK`.

```json
{ "email": "ananya@example.com", "password": "Customer@123" }
```

### GET `/auth/me` — authenticated

Returns `200 OK` with `UserDTO`.

### POST `/auth/logout` — authenticated

Returns `200 OK`:

```json
{ "message": "Logged out successfully" }
```

JWT is stateless; the client should also discard its stored token.

---

## Categories

### GET `/categories` — public

Returns `200 OK` with `CategoryDTO[]`:

```json
[{ "id": 3, "name": "Pottery", "description": "Jaipur blue pottery", "icon": "🏺" }]
```

### POST `/categories` — admin

Request: `{ "name": "Bamboo Crafts", "description": "...", "icon": "🎋" }`. Returns `201 Created`.

### PUT `/categories/{id}` — admin

Same request shape. Returns `200 OK`.

### DELETE `/categories/{id}` — admin

Returns `204 No Content`.

---

## Products

### GET `/products` — public

Optional query parameters: `category`, `q`, `maxPrice`, `sort`, `featured`.

Supported `sort` values include `price_asc`, `price_desc`, `newest`, and `rating`. Returns `ProductDTO[]`.

### GET `/products/{id}` — public

Returns `ProductDTO`.

### POST `/products` — artisan/admin

Returns `201 Created`. Request fields:

```json
{
  "name": "Blue Pottery Vase",
  "category": "Pottery",
  "price": 1850.00,
  "image": "https://images.unsplash.com/photo-...",
  "description": "Hand-painted vase",
  "stock": 15,
  "featured": true
}
```

`category` is the category **name**, not an ID. `image` may be an external URL, a relative URL, or a base64 data URL; base64 image data is stored as a file and returned under `/images/uploads/...`.

### PUT `/products/{id}` — owner artisan/admin

Same request shape as POST. Returns `200 OK`.

### DELETE `/products/{id}` — owner artisan/admin

Returns `204 No Content`.

### POST `/products/{id}/images` — owner artisan/admin

`multipart/form-data`, field name `file`. Allowed: JPG/JPEG/PNG/WEBP/GIF up to 5 MB. Returns `201 Created` with `ProductImageDTO`.

### DELETE `/products/{id}/images/{imageId}` — owner artisan/admin

Returns `204 No Content`.

### GET `/products/{id}/reviews` — public

Returns `ReviewDTO[]`.

### POST `/products/{id}/reviews` — authenticated

Request: `{ "rating": 5, "comment": "Beautiful craftsmanship." }`. Rating must be 1–5. Returns `201 Created` with `ReviewDTO`.

---

## Artisans

### GET `/artisans` — public

Returns `ArtisanDTO[]`.

### GET `/artisans/{id}` — public

Returns `ArtisanDTO`.

### GET `/artisans/me` — artisan/admin

Returns `ArtisanDTO`.

### GET `/artisans/me/products` — artisan/admin

Returns `ProductDTO[]`.

### GET `/artisans/me/stats` — artisan/admin

Returns `ArtisanStatsDTO`:

```json
{ "revenue": 4750.00, "pendingOrders": 1, "productCount": 12, "rating": 4.8 }
```

### GET `/artisans/me/orders` — artisan/admin

Returns `OrderDTO[]`.

### PUT `/artisans/profile` — artisan/admin

Request:

```json
{
  "name": "Rameshwar Kumhar",
  "studio": "Sanganer Blue Art Pottery",
  "location": "Jaipur, Rajasthan",
  "specialty": "Blue pottery",
  "bio": "Master potter",
  "phone": "+91 98290 44556"
}
```

Returns `200 OK` with `UserDTO`.

---

## Customers

### GET `/customers/me` — authenticated

Returns `CustomerDTO`: `{ id, name, email, phone }`.

### PUT `/customers/me` — authenticated

Request: `{ "name": "Ananya Sharma", "phone": "+91 98490 11223" }`. Returns `200 OK` with `UserDTO`.

### GET `/customers/me/orders` — authenticated

Returns `OrderDTO[]`.

### GET `/customers/me/addresses` — authenticated

Returns `AddressDTO[]`.

### POST `/customers/me/addresses` — authenticated

Request:

```json
{
  "fullName": "Ananya Sharma",
  "phone": "+91 98490 11223",
  "addressLine": "Flat 402, Banjara Hills",
  "city": "Hyderabad",
  "state": "Telangana",
  "pincode": "500034",
  "isDefault": true
}
```

Returns `201 Created` with `AddressDTO`.

---

## Cart

### GET `/cart` — authenticated

Returns `200 OK` with `CartDTO`.

### POST `/cart/items` — authenticated

Request: `{ "productId": 2, "quantity": 1 }`. Returns `200 OK` with `CartDTO`.

### PUT `/cart/items/{id}` — authenticated

Request: `{ "quantity": 2 }`. Returns `200 OK` with `CartDTO`.

### DELETE `/cart/items/{id}` — authenticated

Returns `200 OK` with `CartDTO`.

---

## Wishlist

The wishlist response contains product IDs only; the frontend resolves them through `/products`.

### GET `/wishlist` — authenticated

Returns `200 OK`: `{ "productIds": [1, 2] }`.

### POST `/wishlist` — authenticated

Request: `{ "productId": 1 }`. Returns `200 OK` with the updated `productIds` array.

### DELETE `/wishlist/{productId}` — authenticated

Returns `200 OK` with the updated `productIds` array.

---

## Orders

### POST `/orders` — authenticated

Places an order from the current cart. Request:

```json
{
  "customerName": "Ananya Sharma",
  "phone": "+91 98490 11223",
  "address": "Flat 402, Banjara Hills, Hyderabad"
}
```

Returns `201 Created` with `OrderDTO`.

### GET `/orders` — authenticated

Returns role-scoped `OrderDTO[]`: customer's own orders, artisan-relevant orders, or all orders for admin.

### GET `/orders/{id}` — authenticated

Returns `OrderDTO` if the caller owns/is authorised for the order.

### PUT `/orders/{id}/cancel` — customer owner/admin

Only `PENDING` orders can be cancelled. Returns `200 OK` with `OrderDTO`.

### PUT `/orders/{id}/status` — artisan/admin

Request: `{ "status": "SHIPPED" }`. Accepted values: `PENDING`, `SHIPPED`, `DELIVERED`, `CANCELLED` (case-insensitive). Returns `200 OK` with `OrderDTO`.

---

## Admin

### GET `/admin/dashboard` — admin

Returns `AdminDashboardDTO`.

### GET `/admin/users` — admin

Returns `AdminUserDTO[]`.

### GET `/admin/artisans` — admin

Returns `ArtisanDTO[]`.

### GET `/admin/orders` — admin

Returns `OrderDTO[]`.

### GET `/admin/activity` — admin

Returns `ActivityDTO[]`.

### PUT `/admin/users/{id}/status` — admin

Request: `{ "enabled": false }`. Returns `200 OK` with `AdminUserDTO`.

### POST `/admin/reset-demo` — admin

Returns `200 OK`:

```json
{ "message": "Demo data restored to its original state" }
```

---

## Contact

### POST `/contact` — public

Request: `{ "name": "Ananya Sharma", "email": "ananya@example.com", "message": "I would like..." }`.

Returns `200 OK`:

```json
{ "message": "Thank you! Our craft support team will contact you within 24 hours." }
```

---

## DTO reference

```text
UserDTO           { id, email, name, role, studio, location, specialty, bio, phone, enabled }
AuthResponse      { token, user: UserDTO }
CategoryDTO       { id, name, description, icon }
ProductDTO        { id, name, category, categoryId, price, stock, rating, featured, status,
                    image, images:[ProductImageDTO], artisanId, artisanName, artisanStudio,
                    location, description, reviewCount }
ProductImageDTO   { id, imageUrl, isPrimary }
ArtisanDTO        { id, name, studio, location, specialty, bio, phone, approved, userId, email }
ArtisanStatsDTO   { revenue, pendingOrders, productCount, rating }
CustomerDTO       { id, name, email, phone }
AddressDTO        { id, fullName, phone, addressLine, city, state, pincode, isDefault }
CartItemDTO       { id, productId, productName, price, quantity, image, artisanName, lineTotal }
CartDTO           { items:[CartItemDTO], subtotal, shipping, total, itemCount }
WishlistDTO       { productIds:[Long] }
ReviewDTO         { id, userName, rating, comment, date }
OrderItemDTO      { productId, productName, quantity, unitPrice }
OrderDTO          { id, orderNumber, customerName, phone, address, city, state, pincode,
                    subtotal, shipping, total, status, date, items:[OrderItemDTO], canCancel }
AdminUserDTO      { id, name, email, role, enabled, status, createdAt, studio, location }
MonthlySalesDTO   { month, sales }
ActivityDTO       { message, date }
AdminDashboardDTO { totalCustomers, totalArtisans, totalProducts, totalOrders, totalSales,
                    pendingOrders, monthlySales:[MonthlySalesDTO], recentOrders:[OrderDTO],
                    activity:[ActivityDTO] }
MessageResponse   { message }
```

Order `status` and product `status` are enum names (`PENDING`, `SHIPPED`, `DELIVERED`, `CANCELLED`; `ACTIVE`, etc.). Product `image` and `ProductImageDTO.imageUrl` use the same URL form: external URL, relative URL, or `/images/uploads/<file>`.

## Notes

- Prices are in INR.
- The root `index.html` is the approved UI reference. The served frontend lives in `src/main/resources/static/`.
- MySQL 8 is the required target database. The optional `local` profile uses H2 for smoke tests only and does not validate MySQL compatibility.

-- ============================================================
-- Artisan Connect - MySQL 8 Schema
-- Database: artisan_connect
-- ============================================================
-- This script creates the database and all tables required by
-- the Artisan Connect Spring Boot (Hibernate/JPA) application.
-- Run as a MySQL user with CREATE/DROP privileges.
-- ============================================================

CREATE DATABASE IF NOT EXISTS artisan_connect
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE artisan_connect;

-- ------------------------------------------------------------
-- Drop tables in FK-safe order (children first, parents last)
-- ------------------------------------------------------------
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS cart;
DROP TABLE IF EXISTS wishlist_items;
DROP TABLE IF EXISTS wishlist;
DROP TABLE IF EXISTS reviews;
DROP TABLE IF EXISTS product_images;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS addresses;
DROP TABLE IF EXISTS artisans;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

-- ------------------------------------------------------------
-- users
-- Core authentication/authorization record.
-- role: ADMIN | ARTISAN | CUSTOMER
-- ------------------------------------------------------------
CREATE TABLE users (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  email      VARCHAR(255)  NOT NULL,
  password   VARCHAR(255)  NOT NULL,
  role       VARCHAR(20)   NOT NULL,
  enabled    BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at DATETIME      NOT NULL,
  CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- customers
-- One-to-one profile for CUSTOMER users.
-- ------------------------------------------------------------
CREATE TABLE customers (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT        NOT NULL,
  name       VARCHAR(150)  NOT NULL,
  phone      VARCHAR(30)   NULL,
  created_at DATETIME      NOT NULL,
  CONSTRAINT uq_customers_user_id UNIQUE (user_id),
  CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- artisans
-- One-to-one profile for ARTISAN users.
-- approved: admin moderation flag (default FALSE).
-- ------------------------------------------------------------
CREATE TABLE artisans (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT        NOT NULL,
  name       VARCHAR(150)  NOT NULL,
  studio     VARCHAR(200)  NULL,
  location   VARCHAR(200)  NULL,
  specialty  VARCHAR(255)  NULL,
  bio        TEXT          NULL,
  phone      VARCHAR(30)   NULL,
  approved   BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at DATETIME      NOT NULL,
  CONSTRAINT uq_artisans_user_id UNIQUE (user_id),
  CONSTRAINT fk_artisans_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- categories
-- Product categories shown in the storefront.
-- icon stores an SVG string or URL (matches frontend usage).
-- ------------------------------------------------------------
CREATE TABLE categories (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100)  NOT NULL,
  description   VARCHAR(255)  NULL,
  icon          VARCHAR(1000) NULL,
  display_order INT           DEFAULT 0,
  CONSTRAINT uq_categories_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- products
-- Handmade products listed by artisans.
-- status: ACTIVE | INACTIVE (soft visibility control)
-- price: INR (DECIMAL for exact currency values)
-- ------------------------------------------------------------
CREATE TABLE products (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  artisan_id  BIGINT         NOT NULL,
  category_id BIGINT         NOT NULL,
  name        VARCHAR(255)   NOT NULL,
  description TEXT           NULL,
  price       DECIMAL(10,2)  NOT NULL,
  stock       INT            NOT NULL DEFAULT 0,
  rating      DECIMAL(2,1)   NOT NULL DEFAULT 0.0,
  featured    BOOLEAN        NOT NULL DEFAULT FALSE,
  status      VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
  created_at  DATETIME       NOT NULL,
  updated_at  DATETIME       NOT NULL,
  CONSTRAINT fk_products_artisan  FOREIGN KEY (artisan_id)  REFERENCES artisans (id),
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
  INDEX idx_products_category (category_id),
  INDEX idx_products_artisan  (artisan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- product_images
-- One-to-many images per product. First/primary image is used
-- as the product card thumbnail.
-- ------------------------------------------------------------
CREATE TABLE product_images (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT        NOT NULL,
  image_url  VARCHAR(1000) NOT NULL,
  is_primary BOOLEAN       NOT NULL DEFAULT FALSE,
  sort_order INT           NOT NULL DEFAULT 0,
  CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- cart
-- One cart per customer (persistent server-side cart).
-- ------------------------------------------------------------
CREATE TABLE cart (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT   NOT NULL,
  updated_at  DATETIME NOT NULL,
  CONSTRAINT uq_cart_customer_id UNIQUE (customer_id),
  CONSTRAINT fk_cart_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- cart_items
-- Line items in a cart. UNIQUE(cart_id, product_id) prevents
-- duplicate rows for the same product.
-- ------------------------------------------------------------
CREATE TABLE cart_items (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  cart_id    BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity   INT    NOT NULL,
  CONSTRAINT uq_cart_items_cart_product UNIQUE (cart_id, product_id),
  CONSTRAINT fk_cart_items_cart    FOREIGN KEY (cart_id)    REFERENCES cart (id)     ON DELETE CASCADE,
  CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- wishlist
-- One wishlist per customer.
-- ------------------------------------------------------------
CREATE TABLE wishlist (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  CONSTRAINT uq_wishlist_customer_id UNIQUE (customer_id),
  CONSTRAINT fk_wishlist_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- wishlist_items
-- Products saved to a wishlist.
-- ------------------------------------------------------------
CREATE TABLE wishlist_items (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  wishlist_id BIGINT NOT NULL,
  product_id  BIGINT NOT NULL,
  CONSTRAINT uq_wishlist_items UNIQUE (wishlist_id, product_id),
  CONSTRAINT fk_wishlist_items_wishlist FOREIGN KEY (wishlist_id) REFERENCES wishlist (id) ON DELETE CASCADE,
  CONSTRAINT fk_wishlist_items_product  FOREIGN KEY (product_id)  REFERENCES products (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- orders
-- Customer orders. Stores a snapshot of customer/shipping info
-- at order time. status: PENDING | SHIPPED | DELIVERED | CANCELLED
-- ------------------------------------------------------------
CREATE TABLE orders (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_number  VARCHAR(50)   NOT NULL,
  customer_id   BIGINT        NOT NULL,
  customer_name VARCHAR(150)  NOT NULL,
  phone         VARCHAR(30)   NULL,
  address       VARCHAR(500)  NULL,
  city          VARCHAR(100)  NULL,
  state         VARCHAR(100)  NULL,
  pincode       VARCHAR(20)   NULL,
  subtotal      DECIMAL(10,2) NOT NULL,
  shipping      DECIMAL(10,2) NOT NULL DEFAULT 0,
  total_amount  DECIMAL(10,2) NOT NULL,
  status        VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
  created_at    DATETIME      NOT NULL,
  cancelled_at  DATETIME      NULL,
  CONSTRAINT uq_orders_order_number UNIQUE (order_number),
  CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
  INDEX idx_orders_customer (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- order_items
-- Line-item snapshot for an order. product_id/artisan_id are
-- nullable to preserve history if a product/artisan is removed.
-- ------------------------------------------------------------
CREATE TABLE order_items (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id     BIGINT        NOT NULL,
  product_id   BIGINT        NULL,
  product_name VARCHAR(255)  NOT NULL,
  quantity     INT           NOT NULL,
  unit_price   DECIMAL(10,2) NOT NULL,
  artisan_id   BIGINT        NULL,
  CONSTRAINT fk_order_items_order   FOREIGN KEY (order_id)   REFERENCES orders (id)   ON DELETE CASCADE,
  CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id),
  CONSTRAINT fk_order_items_artisan FOREIGN KEY (artisan_id) REFERENCES artisans (id),
  INDEX idx_order_items_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- reviews
-- Product reviews. customer_id is nullable to allow display of
-- seeded/guest-style reviews while keeping FK integrity.
-- ------------------------------------------------------------
CREATE TABLE reviews (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id  BIGINT       NOT NULL,
  customer_id BIGINT       NULL,
  user_name   VARCHAR(150) NOT NULL,
  rating      INT          NOT NULL,
  comment     TEXT         NULL,
  created_at  DATETIME     NOT NULL,
  CONSTRAINT fk_reviews_product  FOREIGN KEY (product_id)  REFERENCES products (id)  ON DELETE CASCADE,
  CONSTRAINT fk_reviews_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
  INDEX idx_reviews_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- addresses
-- Saved shipping addresses for a customer.
-- ------------------------------------------------------------
CREATE TABLE addresses (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id  BIGINT       NOT NULL,
  full_name    VARCHAR(150) NOT NULL,
  phone        VARCHAR(30)  NULL,
  address_line VARCHAR(255) NULL,
  city         VARCHAR(100) NULL,
  state        VARCHAR(100) NULL,
  pincode      VARCHAR(20)  NULL,
  is_default   BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_addresses_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- End of schema

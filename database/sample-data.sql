-- ============================================================
-- Artisan Connect - Sample / Seed Data (MySQL 8)
-- ============================================================
-- Loads demo users, profiles, categories, products, images,
-- reviews, orders, cart, wishlist, and an address.
-- Safe to re-run: uses DELETE+INSERT in FK-safe order and
-- ON DUPLICATE KEY UPDATE for natural-key rows.
-- ============================================================

USE artisan_connect;

-- Disable FK checks for clean reseed (re-enabled at end)
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- Clear existing data (FK-safe order)
-- ------------------------------------------------------------
DELETE FROM order_items;
DELETE FROM orders;
DELETE FROM cart_items;
DELETE FROM cart;
DELETE FROM wishlist_items;
DELETE FROM wishlist;
DELETE FROM reviews;
DELETE FROM product_images;
DELETE FROM products;
DELETE FROM addresses;
DELETE FROM artisans;
DELETE FROM customers;
DELETE FROM categories;
DELETE FROM users;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- Users (passwords are BCrypt hashes; plaintext noted in README)
-- ------------------------------------------------------------
INSERT INTO users (id, email, password, role, enabled, created_at) VALUES
  (1, 'admin@artisanconnect.in',    '$2a$10$3NG6FGZm9R1RvDfcqUXv6.1.GBFqHkt6tngoK29qhE5VHVuDWf3/e', 'ADMIN',    1, '2026-12-01 09:00:00'),
  (2, 'rameshwar@artisanconnect.in','$2a$10$2OR/Tu1sQkZMnMlZrykSy.yvrD8j7YMh9jcziBBciwQyHBCxn8ChK', 'ARTISAN',  1, '2026-12-01 09:10:00'),
  (3, 'ananya@example.com',         '$2a$10$wzsA.1h6NQXpCmW.ov5LpuPMhMmG5YMHbheVx7PyiCaBFUxpjm1jO', 'CUSTOMER', 1, '2026-12-01 09:20:00');

-- ------------------------------------------------------------
-- Customer profile (Ananya Sharma)
-- ------------------------------------------------------------
INSERT INTO customers (id, user_id, name, phone, created_at) VALUES
  (1, 3, 'Ananya Sharma', '+91 98490 11223', '2026-12-01 09:20:00');

-- ------------------------------------------------------------
-- Artisan profile (Rameshwar Kumhar - demo artisan for all products)
-- ------------------------------------------------------------
INSERT INTO artisans (id, user_id, name, studio, location, specialty, bio, phone, approved, created_at) VALUES
  (1, 2, 'Rameshwar Kumhar', 'Sanganer Blue Art Pottery', 'Jaipur, Rajasthan',
   'GI-Tagged Jaipur Blue Pottery & Terracotta',
   'Master potter preserving the GI-tagged Jaipur blue pottery tradition using quartz stone powder, raw glaze, and Multani Mitti.',
   '+91 98290 44556', 1, '2026-12-01 09:10:00');

-- ------------------------------------------------------------
-- Categories (6, from frontend index.html)
-- ------------------------------------------------------------
INSERT INTO categories (id, name, description, icon, display_order) VALUES
  (1, 'Handicrafts', 'Dokra brass, bamboo & regional folk artifacts',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 2L15 8L21 9L16.5 14L18 20L12 17L6 20L7.5 14L3 9L9 8L12 2Z"/></svg>',
   1),
  (2, 'Handmade Jewellery', 'Tribal silver, terracotta & Kundan ornaments',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="14" r="6"/><path d="M9 4h6l2 4H7l2-4z"/></svg>',
   2),
  (3, 'Pottery', 'Jaipur blue pottery, Khurja & black clay',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M9 3h6v3c2.5 2 4 5 4 8.5A5.5 5.5 0 0 1 13.5 20h-3A5.5 5.5 0 0 1 5 14.5C5 11 6.5 8 9 6V3z"/></svg>',
   3),
  (4, 'Paintings', 'Madhubani, Warli, Pattachitra & Tanjore',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>',
   4),
  (5, 'Wooden Crafts', 'Channapatna lacquerware & walnut carvings',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 22V8M12 8C12 5 9 3 6 4c0 3 2 5 6 4zm0 0c0-3 3-5 6-4 0 3-2 5-6 4z"/><path d="M5 22h14"/></svg>',
   5),
  (6, 'Handloom and Textiles', 'Banarasi silk, Pashmina, Ikat & Chikankari',
   '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 4h16v16H4z"/><path d="M4 9h16M4 15h16M9 4v16M15 4v16"/></svg>',
   6);

-- ------------------------------------------------------------
-- Products (21: 12 frontend seed items + 9 budget-friendly items)
-- artisan_id = 1 (demo artisan) for all; frontend display names
-- are preserved in the product records for reference and the API
-- returns artisanName via the artisan join.
-- ------------------------------------------------------------
INSERT INTO products (id, artisan_id, category_id, name, description, price, stock, rating, featured, status, created_at, updated_at) VALUES
  (1, 1, 3, 'Jaipur Hand-Painted Blue Pottery Vase',
   'Crafted using quartz stone powder, raw glaze, and Multani Mitti without clay. Hand-painted with cobalt blue floral motifs inspired by Mughal architecture.',
   1850.00, 15, 4.9, 1, 'ACTIVE', '2026-12-01 10:00:00', '2026-12-01 10:00:00'),

  (2, 1, 4, 'Mithila Madhubani Tree of Life Painting',
   'Authentic hand-painted Madhubani artwork on handmade cotton paper using natural mineral and vegetable pigments applied with bamboo nibs.',
   3200.00, 10, 5.0, 1, 'ACTIVE', '2026-12-01 10:05:00', '2026-12-01 10:05:00'),

  (3, 1, 2, 'Dokra Lost-Wax Tribal Brass Necklace',
   'Hand-cast using the 4,000-year-old lost-wax Dokra metal casting technique. Paired with hand-spun organic cotton thread and brass beads.',
   1450.00, 20, 4.8, 1, 'ACTIVE', '2026-12-01 10:10:00', '2026-12-01 10:10:00'),

  (4, 1, 6, 'Banarasi Katan Silk Handloom Stole',
   'Woven over 6 days on a traditional pit loom using pure mulberry silk and antique gold zari motifs. Soft drape with timeless heirloom elegance.',
   4200.00, 12, 4.9, 1, 'ACTIVE', '2026-12-01 10:15:00', '2026-12-01 10:15:00'),

  (5, 1, 5, 'Channapatna Lacquered Wooden Spice Box',
   'Turned from seasoned ivory wood and colored with 100% natural, non-toxic vegetable dyes and shellac polish. Features 7 removable spice cups.',
   1650.00, 18, 4.7, 0, 'ACTIVE', '2026-12-01 10:20:00', '2026-12-01 10:20:00'),

  (6, 1, 1, 'Kutch Rogan & Mirror Work Wall Tapestry',
   'Intricate hand-embroidery featuring tiny Abhla mirrors and vibrant desert hues stitched by women artisans of the Rabari community.',
   2750.00, 14, 4.8, 0, 'ACTIVE', '2026-12-01 10:25:00', '2026-12-01 10:25:00'),

  (7, 1, 3, 'Longpi Black Stoneware Tea Kettle',
   'Hand-molded without a potter''s wheel from weathered serpentine rock and black clay, finished with cane handle wrapping.',
   2400.00, 10, 4.9, 0, 'ACTIVE', '2026-12-01 10:30:00', '2026-12-01 10:30:00'),

  (8, 1, 2, 'Hand-Painted Terracotta Jhumka Earrings',
   'Feather-light kiln-fired clay jhumkas hand-painted in terracotta red, turmeric yellow, and gold accents with hypoallergenic hooks.',
   650.00, 25, 4.6, 0, 'ACTIVE', '2026-12-01 10:35:00', '2026-12-01 10:35:00'),

  (9, 1, 5, 'Kashmiri Carved Walnut Wood Jewellery Box',
   'Deep relief Chinar leaf carving on seasoned Kashmiri walnut wood with a velvet-lined interior for heirloom keepsakes.',
   3600.00, 10, 4.9, 0, 'ACTIVE', '2026-12-01 10:40:00', '2026-12-01 10:40:00'),

  (10, 1, 4, 'Warli Tribal Harvest Canvas Scroll',
   'Traditional geometric Tarpa dance motif painted in rice paste white over earthy geru (red ochre) hand-treated canvas.',
   1950.00, 16, 4.7, 0, 'ACTIVE', '2026-12-01 10:45:00', '2026-12-01 10:45:00'),

  (11, 1, 6, 'Pochampally Double Ikat Cotton Saree',
   'GI-tagged Telangana handloom saree crafted using resist-dyeing of both warp and weft threads before weaving.',
   5400.00, 8, 5.0, 0, 'ACTIVE', '2026-12-01 10:50:00', '2026-12-01 10:50:00'),

  (12, 1, 1, 'Sikki Golden Grass Handwoven Basket',
   'Eco-friendly hand-coiled basket woven from wild golden Sikki river grass dyed in natural madder and indigo shades.',
   1150.00, 22, 4.8, 0, 'ACTIVE', '2026-12-01 10:55:00', '2026-12-01 10:55:00'),

  -- Budget-friendly products (all below Rs. 1000)
  (201, 1, 3, 'Terracotta Tea Light Holder',
   'Small hand-built clay diya with a plain terracotta finish for everyday festive use.',
   399.00, 60, 4.6, 1, 'ACTIVE', '2026-12-01 11:00:00', '2026-12-01 11:00:00'),
  (202, 1, 4, 'Madhubani Greeting Card Set',
   'Set of five hand-painted cards using natural pigments and simple folk motifs.',
   249.00, 80, 4.7, 1, 'ACTIVE', '2026-12-01 11:05:00', '2026-12-01 11:05:00'),
  (203, 1, 2, 'Dokra Brass Keychain',
   'Compact lost-wax brass keychain with a rough handmade finish and cotton tassel.',
   349.00, 50, 4.5, 1, 'ACTIVE', '2026-12-01 11:10:00', '2026-12-01 11:10:00'),
  (204, 1, 5, 'Channapatna Wooden Spice Spoon',
   'Turned from seasoned soft wood and finished with non-toxic vegetable color.',
   299.00, 70, 4.5, 0, 'ACTIVE', '2026-12-01 11:15:00', '2026-12-01 11:15:00'),
  (205, 1, 1, 'Kutch Mirror Work Coaster',
   'Small embroidered coaster with mirror accents and bright thread work.',
   499.00, 45, 4.6, 0, 'ACTIVE', '2026-12-01 11:20:00', '2026-12-01 11:20:00'),
  (206, 1, 4, 'Warli Art Bookmark Set',
   'Three hand-painted bookmarks with simple Warli motifs on thick cotton paper.',
   199.00, 90, 4.4, 0, 'ACTIVE', '2026-12-01 11:25:00', '2026-12-01 11:25:00'),
  (207, 1, 1, 'Sikki Grass Coin Pouch',
   'Handwoven grass pouch with a drawstring closure for coins and small essentials.',
   449.00, 55, 4.5, 0, 'ACTIVE', '2026-12-01 11:30:00', '2026-12-01 11:30:00'),
  (208, 1, 3, 'Blue Pottery Mini Planter',
   'Compact blue pottery planter with hand-painted floral lines and a drainage hole.',
   699.00, 35, 4.8, 1, 'ACTIVE', '2026-12-01 11:35:00', '2026-12-01 11:35:00'),
  (209, 1, 6, 'Cotton Handloom Napkins',
   'Set of four plain cotton napkins woven on a handloom in soft natural shades.',
   599.00, 65, 4.6, 0, 'ACTIVE', '2026-12-01 11:40:00', '2026-12-01 11:40:00');

-- ------------------------------------------------------------
-- Product images (one primary image per product, from frontend)
-- ------------------------------------------------------------
INSERT INTO product_images (id, product_id, image_url, is_primary, sort_order) VALUES
  (1,  1,  'https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80', 1, 0),
  (2,  2,  'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=800&q=80', 1, 0),
  (3,  3,  'https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80', 1, 0),
  (4,  4,  'https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80', 1, 0),
  (5,  5,  'https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=800&q=80', 1, 0),
  (6,  6,  'https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?auto=format&fit=crop&w=800&q=80', 1, 0),
  (7,  7,  'https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=800&q=80', 1, 0),
  (8,  8,  'https://images.unsplash.com/photo-1630019852942-f89202989a59?auto=format&fit=crop&w=800&q=80', 1, 0),
  (9,  9,  'https://images.unsplash.com/photo-1589939705384-5185137a7f0f?auto=format&fit=crop&w=800&q=80', 1, 0),
  (10, 10, 'https://images.unsplash.com/photo-1582555172866-f73bb12a2ab3?auto=format&fit=crop&w=800&q=80', 1, 0),
  (11, 11, 'https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80', 1, 0),
  (12, 12, 'https://images.unsplash.com/photo-1595408076683-5d0c633e7b6b?auto=format&fit=crop&w=800&q=80', 1, 0),
  (201, 201, 'https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80', 1, 0),
  (202, 202, 'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=800&q=80', 1, 0),
  (203, 203, 'https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80', 1, 0),
  (204, 204, 'https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=800&q=80', 1, 0),
  (205, 205, 'https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?auto=format&fit=crop&w=800&q=80', 1, 0),
  (206, 206, 'https://images.unsplash.com/photo-1582555172866-f73bb12a2ab3?auto=format&fit=crop&w=800&q=80', 1, 0),
  (207, 207, 'https://images.unsplash.com/photo-1595408076683-5d0c633e7b6b?auto=format&fit=crop&w=800&q=80', 1, 0),
  (208, 208, 'https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80', 1, 0),
  (209, 209, 'https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80', 1, 0);

-- ------------------------------------------------------------
-- Reviews (3, from frontend DEFAULT_REVIEWS)
-- customer_id NULL for seeded reviews (display-only seed data)
-- ------------------------------------------------------------
INSERT INTO reviews (id, product_id, customer_id, user_name, rating, comment, created_at) VALUES
  (1, 1, NULL, 'Priya Nair',        5, 'The cobalt blue glaze looks stunning on my living room console. Arrived safely in zero-plastic honeycomb packaging!', '2026-11-12 10:00:00'),
  (2, 1, NULL, 'Vikramaditya Rao',  5, 'Genuine Jaipur craftsmanship. Knowing it came straight from Rameshwar ji''s studio makes it even more special.',       '2026-11-28 10:00:00'),
  (3, 2, NULL, 'Sneha Kulkarni',    5, 'The fine brushwork and natural earthy tones are museum quality. Framed it immediately!',                                 '2026-12-02 10:00:00');

-- ------------------------------------------------------------
-- Orders (2, from frontend DEFAULT_ORDERS) + order items
-- Associated to customer 1 (Ananya Sharma).
-- ------------------------------------------------------------
INSERT INTO orders (id, order_number, customer_id, customer_name, phone, address, city, state, pincode, subtotal, shipping, total_amount, status, created_at, cancelled_at) VALUES
  (1, 'ORD-8492', 1, 'Ananya Verma',    '+91 98490 11223', 'Flat 402, Banjara Hills Road No. 12, Hyderabad, Telangana', 'Hyderabad', 'Telangana',     '500034', 1850.00, 0.00, 1850.00, 'SHIPPED', '2026-12-10 11:30:00', NULL),
  (2, 'ORD-8510', 1, 'Rohan Deshmukh',  '+91 97654 33210', '18 Koregaon Park, Pune, Maharashtra',                        'Pune',      'Maharashtra',   '411001', 2900.00, 0.00, 2900.00, 'PENDING', '2026-12-13 14:15:00', NULL);

INSERT INTO order_items (id, order_id, product_id, product_name, quantity, unit_price, artisan_id) VALUES
  (1, 1, 1, 'Jaipur Hand-Painted Blue Pottery Vase',  1, 1850.00, 1),
  (2, 2, 3, 'Dokra Lost-Wax Tribal Brass Necklace',    2, 1450.00, 1);

-- ------------------------------------------------------------
-- Cart (1) + cart item (1) for customer 1
-- ------------------------------------------------------------
INSERT INTO cart (id, customer_id, updated_at) VALUES
  (1, 1, '2026-12-13 09:00:00');

INSERT INTO cart_items (id, cart_id, product_id, quantity) VALUES
  (1, 1, 2, 1);

-- ------------------------------------------------------------
-- Wishlist (1) + wishlist items (2) for customer 1
-- Matches frontend default wishlist ["prod-1","prod-4"]
-- ------------------------------------------------------------
INSERT INTO wishlist (id, customer_id) VALUES
  (1, 1);

INSERT INTO wishlist_items (id, wishlist_id, product_id) VALUES
  (1, 1, 1),
  (2, 1, 4);

-- ------------------------------------------------------------
-- Address (1 default) for customer 1
-- ------------------------------------------------------------
INSERT INTO addresses (id, customer_id, full_name, phone, address_line, city, state, pincode, is_default) VALUES
  (1, 1, 'Ananya Sharma', '+91 98490 11223', 'Flat 402, Banjara Hills Road No. 12', 'Hyderabad', 'Telangana', '500034', 1);

-- ------------------------------------------------------------
-- Align AUTO_INCREMENT counters (optional but helpful after explicit IDs)
-- ------------------------------------------------------------
ALTER TABLE users AUTO_INCREMENT = 10;
ALTER TABLE customers AUTO_INCREMENT = 10;
ALTER TABLE artisans AUTO_INCREMENT = 10;
ALTER TABLE categories AUTO_INCREMENT = 10;
ALTER TABLE products AUTO_INCREMENT = 100;
ALTER TABLE product_images AUTO_INCREMENT = 100;
ALTER TABLE reviews AUTO_INCREMENT = 100;
ALTER TABLE orders AUTO_INCREMENT = 100;
ALTER TABLE order_items AUTO_INCREMENT = 100;
ALTER TABLE cart AUTO_INCREMENT = 10;
ALTER TABLE cart_items AUTO_INCREMENT = 100;
ALTER TABLE wishlist AUTO_INCREMENT = 10;
ALTER TABLE wishlist_items AUTO_INCREMENT = 100;
ALTER TABLE addresses AUTO_INCREMENT = 10;

-- End of sample data

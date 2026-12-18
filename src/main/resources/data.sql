-- =====================================================================
-- Dati iniziali Mini E-Commerce (eseguito dopo la creazione dello schema
-- grazie a spring.jpa.defer-datasource-initialization=true)
--
-- Gli ID NON sono inseriti a mano: le colonne sono IDENTITY e le chiavi
-- esterne sono risolte con sottoquery, cosi' gli insert successivi
-- dell'applicazione non vanno in conflitto con la sequenza.
-- =====================================================================

-- ---------------------------------------------------------------------
-- UTENTI (password in BCrypt, strength 10)
--   admin / admin123  -> ROLE_ADMIN
--   mario / mario123  -> ROLE_CUSTOMER (ha 2 ordini storici)
--   laura / laura123  -> ROLE_CUSTOMER
-- ---------------------------------------------------------------------
INSERT INTO users (username, email, password, role) VALUES
  ('admin', 'admin@elis-shop.it', '$2a$10$XvVw7e3yj4gMSuV49aPgcOAf8YF/E0.loIU8CSL92hNk9P5ZivLEa', 'ROLE_ADMIN'),
  ('mario', 'mario.rossi@example.com', '$2a$10$.AJ/C6IRZ/XFeM0Vn6zRAu2d5WHe8GEEK..fV8Hl0kTNjjQtKJEFa', 'ROLE_CUSTOMER'),
  ('laura', 'laura.bianchi@example.com', '$2a$10$NXjHdg9r7e0RVBCKyNXXM.2kGkhdB4x2wDhw11KxbU1fp5jN1/0o2', 'ROLE_CUSTOMER');

-- ---------------------------------------------------------------------
-- CARRELLI (uno per utente, inizialmente vuoti)
-- ---------------------------------------------------------------------
INSERT INTO carts (user_id) SELECT id FROM users WHERE username = 'admin';
INSERT INTO carts (user_id) SELECT id FROM users WHERE username = 'mario';
INSERT INTO carts (user_id) SELECT id FROM users WHERE username = 'laura';

-- ---------------------------------------------------------------------
-- PRODOTTI (8)
--   BOOK-001 -> stockQuantity = 1  (ultimo pezzo)
--   ELEC-004 -> stockQuantity = 0  (esaurito)
--   ELEC-005 -> active = FALSE     (fuori catalogo)
-- ---------------------------------------------------------------------
INSERT INTO products (sku, name, description, price, stock_quantity, active) VALUES
  ('ELEC-001', 'Mouse wireless', 'Mouse ottico wireless 2.4GHz, 1600 DPI', 24.90, 50, TRUE),
  ('ELEC-002', 'Tastiera meccanica', 'Tastiera meccanica layout italiano, switch brown', 79.00, 20, TRUE),
  ('ELEC-003', 'Cuffie Bluetooth', 'Cuffie over-ear con cancellazione del rumore', 59.99, 15, TRUE),
  ('HOME-001', 'Tazza termica', 'Tazza termica in acciaio inox 350 ml', 12.50, 100, TRUE),
  ('BOOK-001', 'Manuale Java 21', 'Guida completa a Java 21 e Spring Boot', 39.90, 1, TRUE),
  ('ELEC-004', 'Webcam HD', 'Webcam 1080p con microfono integrato', 45.00, 0, TRUE),
  ('HOME-002', 'Lampada da scrivania LED', 'Lampada LED dimmerabile con porta USB', 29.99, 30, TRUE),
  ('ELEC-005', 'Hub USB-C', 'Hub USB-C 7 in 1 (fuori produzione)', 19.90, 8, FALSE);

-- ---------------------------------------------------------------------
-- COUPON (3)
-- ---------------------------------------------------------------------
INSERT INTO coupons (code, discount_type, discount_value, min_order_amount, expiration_date, active) VALUES
  ('WELCOME10', 'PERCENTAGE', 10.00, 20.00, DATE '2030-12-31', TRUE),
  ('SAVE15',    'FIXED',      15.00, 50.00, DATE '2030-12-31', TRUE),
  ('OLD20',     'PERCENTAGE', 20.00,  0.00, DATE '2024-12-31', TRUE);

-- ---------------------------------------------------------------------
-- ORDINI STORICI di mario (2)
--
-- Ordine 1 (05/10/2026): 1x Tastiera 79.00 + 2x Tazza 12.50 = 104.00
--   coupon SAVE15 -> sconto 15.00 -> 89.00 (>= 50, spedizione 0.00) -> totale 89.00
-- Ordine 2 (20/11/2026): 1x Mouse 24.90 = 24.90
--   coupon WELCOME10 -> sconto 2.49 -> 22.41 (< 50, spedizione 5.99) -> totale 28.40
-- ---------------------------------------------------------------------
INSERT INTO orders (user_id, created_at, status, subtotal, discount_amount, shipping_cost, total, coupon_code)
  SELECT id, TIMESTAMP '2026-10-05 10:15:00', 'DELIVERED', 104.00, 15.00, 0.00, 89.00, 'SAVE15'
  FROM users WHERE username = 'mario';

INSERT INTO orders (user_id, created_at, status, subtotal, discount_amount, shipping_cost, total, coupon_code)
  SELECT id, TIMESTAMP '2026-11-20 18:40:00', 'SHIPPED', 24.90, 2.49, 5.99, 28.40, 'WELCOME10'
  FROM users WHERE username = 'mario';

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity, line_total)
  SELECT o.id, p.id, p.name, 79.00, 1, 79.00
  FROM orders o, products p
  WHERE o.created_at = TIMESTAMP '2026-10-05 10:15:00' AND p.sku = 'ELEC-002';

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity, line_total)
  SELECT o.id, p.id, p.name, 12.50, 2, 25.00
  FROM orders o, products p
  WHERE o.created_at = TIMESTAMP '2026-10-05 10:15:00' AND p.sku = 'HOME-001';

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity, line_total)
  SELECT o.id, p.id, p.name, 24.90, 1, 24.90
  FROM orders o, products p
  WHERE o.created_at = TIMESTAMP '2026-11-20 18:40:00' AND p.sku = 'ELEC-001';

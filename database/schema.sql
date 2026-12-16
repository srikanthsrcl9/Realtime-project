CREATE DATABASE IF NOT EXISTS shop_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE shop_db;

CREATE TABLE roles (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(30) NOT NULL UNIQUE
);
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(150) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  password VARCHAR(255) NOT NULL,
  role_id BIGINT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
);
CREATE TABLE categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL UNIQUE,
  description VARCHAR(500)
);
CREATE TABLE products (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(160) NOT NULL,
  description VARCHAR(2000),
  price DECIMAL(12,2) NOT NULL,
  stock INT NOT NULL,
  image_url VARCHAR(1000),
  category_id BIGINT NOT NULL,
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id),
  INDEX idx_products_category (category_id),
  INDEX idx_products_name (name)
);
CREATE TABLE carts (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL UNIQUE,
  CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE cart_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  cart_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE,
  CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT uq_cart_product UNIQUE (cart_id, product_id)
);
CREATE TABLE orders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  total DECIMAL(12,2) NOT NULL,
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_orders_user_created (user_id, created_at)
);
CREATE TABLE order_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products(id)
);

INSERT INTO roles (name) VALUES ('ADMIN'), ('CUSTOMER');
INSERT INTO categories (name, description) VALUES
  ('Electronics', 'Everyday technology and accessories'),
  ('Home', 'Useful items for your home'),
  ('Sports & Outdoors', 'Gear for active days and outdoor adventures'),
  ('Accessories', 'Everyday carry and useful accessories');
INSERT INTO products (name, description, price, stock, image_url, category_id) VALUES
  ('Wireless Headphones', 'Comfortable wireless headphones for everyday listening.', 59.99, 25, '/images/products/wireless-headphones.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Bluetooth Speaker', 'Portable speaker with rich sound for home or travel.', 39.99, 30, '/images/products/bluetooth-speaker.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Mechanical Keyboard', 'Responsive mechanical keyboard for work and play.', 79.99, 18, '/images/products/mechanical-keyboard.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Wireless Mouse', 'Ergonomic wireless mouse with precise tracking.', 24.99, 40, '/images/products/wireless-mouse.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Smart Watch', 'Everyday smartwatch with a bright digital display.', 99.99, 16, '/images/products/smart-watch.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Digital Camera', 'Compact digital camera for capturing everyday moments.', 149.99, 10, '/images/products/digital-camera.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Wireless Earbuds', 'Lightweight wireless earbuds with a compact charging case.', 49.99, 28, '/images/products/wireless-earbuds.svg', (SELECT id FROM categories WHERE name = 'Electronics')),
  ('Ceramic Coffee Mug', 'Durable ceramic mug for your favorite hot drinks.', 12.99, 50, '/images/products/ceramic-coffee-mug.svg', (SELECT id FROM categories WHERE name = 'Home')),
  ('Table Lamp', 'Modern table lamp with a soft, warm glow.', 34.99, 20, '/images/products/table-lamp.svg', (SELECT id FROM categories WHERE name = 'Home')),
  ('Indoor Planter', 'Minimal ceramic planter for small indoor plants.', 18.99, 24, '/images/products/indoor-planter.svg', (SELECT id FROM categories WHERE name = 'Home')),
  ('Desk Organizer', 'Keep pens and desk essentials neatly arranged.', 16.99, 32, '/images/products/desk-organizer.svg', (SELECT id FROM categories WHERE name = 'Home')),
  ('Cotton Throw Blanket', 'Soft woven throw blanket for a cozy home.', 42.99, 14, '/images/products/cotton-throw-blanket.svg', (SELECT id FROM categories WHERE name = 'Home')),
  ('Yoga Mat', 'Comfortable non-slip mat for stretching and yoga.', 29.99, 22, '/images/products/yoga-mat.svg', (SELECT id FROM categories WHERE name = 'Sports & Outdoors')),
  ('Water Bottle', 'Reusable stainless steel bottle for daily hydration.', 21.99, 35, '/images/products/water-bottle.svg', (SELECT id FROM categories WHERE name = 'Sports & Outdoors')),
  ('Travel Backpack', 'Lightweight backpack with room for daily essentials.', 54.99, 19, '/images/products/travel-backpack.svg', (SELECT id FROM categories WHERE name = 'Accessories'));

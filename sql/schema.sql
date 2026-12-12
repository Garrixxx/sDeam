-- sDeam development schema. MySQL >= 8.0.16 (enforced CHECK constraints).
-- Entity fields are the source of column names; 27 tables after transaction migration 005.
-- Names: lowercase snake_case; User -> `user`, Order -> `order`.
-- Always quote identifiers with backticks, including user/order in Mapper SQL.
-- Run once against an absent database: reset.sql is a SEPARATE MANUAL step.
-- No IF NOT EXISTS: refuse silently reusing an incompatible database.
-- DECIMAL discount_rate is the DISCOUNT, not the remaining-price ratio.
-- No triggers: cross-table rules (subtype match, no nested bundles, valid
-- review ownership, refund scope, payment/order totals, library provenance)
-- require transactional service validation; data.sql includes diagnostic queries.
-- Transaction rules and migration limits: docs/design/transaction-module.md.
CREATE DATABASE `sdeam` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `sdeam`;
SET NAMES utf8mb4;
SET SESSION sql_mode = 'STRICT_TRANS_TABLES,NO_ZERO_DATE,NO_ZERO_IN_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';

-- User
CREATE TABLE `user` (
  `user_id` INT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL,
  `nickname` VARCHAR(50) NOT NULL,
  `email` VARCHAR(254) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `created_at` DATETIME NOT NULL,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `uq_user_1` UNIQUE (`username`),
  CONSTRAINT `uq_user_2` UNIQUE (`email`),
  CONSTRAINT ck_user_nickname_nonblank CHECK (REGEXP_LIKE(nickname, '[^[:space:]]'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Product
CREATE TABLE `product` (
  `product_id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(200) NOT NULL,
  `short_description` VARCHAR(500) NOT NULL,
  `detailed_description` TEXT NOT NULL,
  `cover_url` VARCHAR(512) NOT NULL,
  `product_type` VARCHAR(10) NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `discount_rate` DECIMAL(5,4) NOT NULL,
  PRIMARY KEY (`product_id`),
  CONSTRAINT `ck_product_1` CHECK (`discount_rate` BETWEEN 0 AND 1),
  CONSTRAINT `ck_product_2` CHECK (`status` IN ('ON_SALE', 'OFF_SALE')),
  CONSTRAINT `ck_product_3` CHECK (`product_type` IN ('GAME','DLC','BUNDLE')),
  KEY `idx_product_type_status` (`product_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- FeaturedProduct: manually scheduled products of any product type.
CREATE TABLE `featured_product` (
  `product_id` INT NOT NULL,
  `featured_date` DATE NOT NULL,
  `sort_order` INT NOT NULL,
  PRIMARY KEY (`product_id`, `featured_date`),
  CONSTRAINT `fk_featured_product_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `uq_featured_product_1` UNIQUE (`featured_date`, `sort_order`),
  CONSTRAINT `ck_featured_product_1` CHECK (`sort_order` >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Game
CREATE TABLE `game` (
  `product_id` INT NOT NULL,
  `base_price` DECIMAL(10,2) NOT NULL,
  `release_date` DATE NULL,
  `developer` VARCHAR(200) NOT NULL,
  `publisher` VARCHAR(200) NOT NULL,
  `minimum_requirements` TEXT NOT NULL,
  `recommended_requirements` TEXT NOT NULL,
  PRIMARY KEY (`product_id`),
  CONSTRAINT `fk_game_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_game_1` CHECK (`base_price` >= 0),
  KEY `idx_game_release_date` (`release_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Dlc
CREATE TABLE `dlc` (
  `product_id` INT NOT NULL,
  `game_product_id` INT NOT NULL,
  `base_price` DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (`product_id`),
  CONSTRAINT `fk_dlc_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_dlc_game_product_id` FOREIGN KEY (`game_product_id`) REFERENCES `game` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_dlc_1` CHECK (`base_price` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Bundle
CREATE TABLE `bundle` (
  `product_id` INT NOT NULL,
  PRIMARY KEY (`product_id`),
  CONSTRAINT `fk_bundle_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Tag
CREATE TABLE `tag` (
  `tag_id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(200) NOT NULL,
  PRIMARY KEY (`tag_id`),
  CONSTRAINT `uq_tag_1` UNIQUE (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- GameTag
CREATE TABLE `game_tag` (
  `game_product_id` INT NOT NULL,
  `tag_id` INT NOT NULL,
  PRIMARY KEY (`game_product_id`, `tag_id`),
  CONSTRAINT `fk_game_tag_game_product_id` FOREIGN KEY (`game_product_id`) REFERENCES `game` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_game_tag_tag_id` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`tag_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- BundleComponent
CREATE TABLE `bundle_component` (
  `bundle_product_id` INT NOT NULL,
  `component_product_id` INT NOT NULL,
  PRIMARY KEY (`bundle_product_id`, `component_product_id`),
  CONSTRAINT `fk_bundle_component_bundle_product_id` FOREIGN KEY (`bundle_product_id`) REFERENCES `bundle` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_bundle_component_component_product_id` FOREIGN KEY (`component_product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_bundle_component_1` CHECK (`bundle_product_id` <> `component_product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- GameScreenshot
CREATE TABLE `game_screenshot` (
  `screenshot_id` INT NOT NULL AUTO_INCREMENT,
  `game_product_id` INT NOT NULL,
  `image_url` VARCHAR(512) NOT NULL,
  `sort_order` INT NOT NULL,
  PRIMARY KEY (`screenshot_id`),
  CONSTRAINT `fk_game_screenshot_game_product_id` FOREIGN KEY (`game_product_id`) REFERENCES `game` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_game_screenshot_1` CHECK (`sort_order` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Language
CREATE TABLE `language` (
  `language_id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(200) NOT NULL,
  PRIMARY KEY (`language_id`),
  CONSTRAINT `uq_language_1` UNIQUE (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- GameLanguage
CREATE TABLE `game_language` (
  `game_product_id` INT NOT NULL,
  `language_id` INT NOT NULL,
  `interface_supported` TINYINT(1) NOT NULL,
  `audio_supported` TINYINT(1) NOT NULL,
  `subtitle_supported` TINYINT(1) NOT NULL,
  PRIMARY KEY (`game_product_id`, `language_id`),
  CONSTRAINT `fk_game_language_game_product_id` FOREIGN KEY (`game_product_id`) REFERENCES `game` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_game_language_language_id` FOREIGN KEY (`language_id`) REFERENCES `language` (`language_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_game_language_1` CHECK (`interface_supported` IN (0,1)),
  CONSTRAINT `ck_game_language_2` CHECK (`audio_supported` IN (0,1)),
  CONSTRAINT `ck_game_language_3` CHECK (`subtitle_supported` IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Feature
CREATE TABLE `feature` (
  `feature_id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(200) NOT NULL,
  `icon_url` VARCHAR(512) NOT NULL,
  PRIMARY KEY (`feature_id`),
  CONSTRAINT `uq_feature_1` UNIQUE (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- GameFeature
CREATE TABLE `game_feature` (
  `game_product_id` INT NOT NULL,
  `feature_id` INT NOT NULL,
  PRIMARY KEY (`game_product_id`, `feature_id`),
  CONSTRAINT `fk_game_feature_game_product_id` FOREIGN KEY (`game_product_id`) REFERENCES `game` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_game_feature_feature_id` FOREIGN KEY (`feature_id`) REFERENCES `feature` (`feature_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Cart
CREATE TABLE `cart` (
  `cart_id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  PRIMARY KEY (`cart_id`),
  CONSTRAINT `uq_cart_1` UNIQUE (`user_id`),
  CONSTRAINT `fk_cart_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- CartItem
CREATE TABLE `cart_item` (
  `cart_item_id` INT NOT NULL AUTO_INCREMENT,
  `cart_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `purchase_type` VARCHAR(4) NOT NULL,
  `recipient_id` INT NULL,
  PRIMARY KEY (`cart_item_id`),
  CONSTRAINT `fk_cart_item_cart_id` FOREIGN KEY (`cart_id`) REFERENCES `cart` (`cart_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_cart_item_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_cart_item_recipient_id` FOREIGN KEY (`recipient_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_cart_item_1` CHECK (`purchase_type` IN ('SELF','GIFT')),
  CONSTRAINT `ck_cart_item_2` CHECK ((`purchase_type` = 'SELF' AND `recipient_id` IS NULL) OR `purchase_type` = 'GIFT')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Order
CREATE TABLE `order` (
  `order_id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `total_amount` DECIMAL(10,2) NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `created_at` DATETIME NOT NULL,
  `updated_at` DATETIME NOT NULL,
  PRIMARY KEY (`order_id`),
  CONSTRAINT `fk_order_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_order_1` CHECK (`total_amount` >= 0),
  CONSTRAINT `ck_order_2` CHECK (`status` IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'PARTIALLY_REFUNDED', 'REFUNDED')),
  CONSTRAINT `ck_order_3` CHECK (`updated_at` >= `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- OrderItem
CREATE TABLE `order_item` (
  `order_item_id` INT NOT NULL AUTO_INCREMENT,
  `order_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `original_price` DECIMAL(10,2) NOT NULL,
  `discount_rate` DECIMAL(5,4) NOT NULL,
  `final_price` DECIMAL(10,2) NOT NULL,
  `purchase_type` VARCHAR(4) NOT NULL,
  `recipient_id` INT NULL,
  PRIMARY KEY (`order_item_id`),
  CONSTRAINT `fk_order_item_order_id` FOREIGN KEY (`order_id`) REFERENCES `order` (`order_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_order_item_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_order_item_recipient_id` FOREIGN KEY (`recipient_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_order_item_1` CHECK (`original_price` >= 0),
  CONSTRAINT `ck_order_item_2` CHECK (`discount_rate` BETWEEN 0 AND 1),
  CONSTRAINT `ck_order_item_3` CHECK (`final_price` >= 0),
  CONSTRAINT `ck_order_item_4` CHECK (`purchase_type` IN ('SELF','GIFT')),
  CONSTRAINT `ck_order_item_5` CHECK ((`purchase_type` = 'SELF' AND `recipient_id` IS NULL) OR `purchase_type` = 'GIFT'),
  CONSTRAINT `ck_order_item_6` CHECK (`final_price` = ROUND(`original_price` * (1 - `discount_rate`), 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Payment
CREATE TABLE `payment` (
  `payment_id` INT NOT NULL AUTO_INCREMENT,
  `order_id` INT NOT NULL,
  `amount` DECIMAL(10,2) NOT NULL,
  `payment_method` VARCHAR(30) NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `created_at` DATETIME NOT NULL,
  `paid_at` DATETIME NULL,
  PRIMARY KEY (`payment_id`),
  CONSTRAINT `fk_payment_order_id` FOREIGN KEY (`order_id`) REFERENCES `order` (`order_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_payment_1` CHECK (`amount` >= 0),
  CONSTRAINT `ck_payment_2` CHECK (`status` IN ('PENDING', 'SUCCESS', 'FAILED')),
  CONSTRAINT `ck_payment_3` CHECK ((`status` = 'SUCCESS' AND `paid_at` IS NOT NULL AND `paid_at` >= `created_at`) OR (`status` IN ('PENDING','FAILED') AND `paid_at` IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Refund
CREATE TABLE `refund` (
  `refund_id` INT NOT NULL AUTO_INCREMENT,
  `order_item_id` INT NOT NULL,
  `amount` DECIMAL(10,2) NOT NULL,
  `reason` TEXT NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `created_at` DATETIME NOT NULL,
  `processed_at` DATETIME NULL,
  PRIMARY KEY (`refund_id`),
  CONSTRAINT `fk_refund_order_item_id` FOREIGN KEY (`order_item_id`) REFERENCES `order_item` (`order_item_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_refund_1` CHECK (`amount` >= 0),
  CONSTRAINT `ck_refund_2` CHECK (`status` IN ('PENDING', 'SUCCESS', 'REJECTED')),
  CONSTRAINT `ck_refund_3` CHECK ((`status` = 'PENDING' AND `processed_at` IS NULL) OR (`status` IN ('SUCCESS','REJECTED') AND `processed_at` IS NOT NULL AND `processed_at` >= `created_at`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Gift
CREATE TABLE `gift` (
  `gift_id` INT NOT NULL AUTO_INCREMENT,
  `order_item_id` INT NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `created_at` DATETIME NOT NULL,
  `responded_at` DATETIME NULL,
  PRIMARY KEY (`gift_id`),
  CONSTRAINT `uq_gift_1` UNIQUE (`order_item_id`),
  CONSTRAINT `fk_gift_order_item_id` FOREIGN KEY (`order_item_id`) REFERENCES `order_item` (`order_item_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_gift_1` CHECK (`status` IN ('PENDING', 'ACCEPTED', 'DECLINED')),
  CONSTRAINT `ck_gift_2` CHECK ((`status` = 'PENDING' AND `responded_at` IS NULL) OR (`status` IN ('ACCEPTED','DECLINED') AND `responded_at` IS NOT NULL AND `responded_at` >= `created_at`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- OrderStatusHistory
CREATE TABLE `order_status_history` (
  `history_id` INT NOT NULL AUTO_INCREMENT,
  `order_id` INT NOT NULL,
  `status` VARCHAR(24) NOT NULL,
  `changed_at` DATETIME NOT NULL,
  PRIMARY KEY (`history_id`),
  CONSTRAINT `fk_order_status_history_order_id` FOREIGN KEY (`order_id`) REFERENCES `order` (`order_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_order_status_history_1` CHECK (`status` IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'PARTIALLY_REFUNDED', 'REFUNDED')),
  KEY `idx_history_order_time` (`order_id`, `changed_at`, `history_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Library
CREATE TABLE `library` (
  `library_id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `order_item_id` INT NOT NULL,
  `acquired_at` DATETIME NOT NULL,
  PRIMARY KEY (`library_id`),
  CONSTRAINT `uq_library_1` UNIQUE (`user_id`, `product_id`),
  CONSTRAINT `fk_library_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_library_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_library_order_item_id` FOREIGN KEY (`order_item_id`) REFERENCES `order_item` (`order_item_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Review
CREATE TABLE `review` (
  `review_id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `product_id` INT NOT NULL,
  `recommended` TINYINT(1) NOT NULL,
  `content` TEXT NOT NULL,
  `created_at` DATETIME NOT NULL,
  `updated_at` DATETIME NOT NULL,
  PRIMARY KEY (`review_id`),
  CONSTRAINT `uq_review_1` UNIQUE (`user_id`, `product_id`),
  CONSTRAINT `fk_review_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_review_product_id` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_review_1` CHECK (`recommended` IN (0,1)),
  CONSTRAINT `ck_review_2` CHECK (`updated_at` >= `created_at`),
  KEY `idx_review_product_recommended` (`product_id`, `recommended`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Additive migration. Execute once on existing sdeam, never reset the database.
-- user uq_user_1(username), uq_user_2(email), cart uq_cart_1(user_id) already exist.
CREATE TABLE `friendship` (
 `friendship_id` INT NOT NULL AUTO_INCREMENT,
 `requester_id` INT NOT NULL,
 `receiver_id` INT NOT NULL,
 `status` VARCHAR(16) NOT NULL,
 `created_at` DATETIME NOT NULL,
 `pair_low` INT GENERATED ALWAYS AS (LEAST(requester_id,receiver_id)) STORED,
 `pair_high` INT GENERATED ALWAYS AS (GREATEST(requester_id,receiver_id)) STORED,
 PRIMARY KEY (`friendship_id`),
 CONSTRAINT uq_friend_pair UNIQUE (pair_low,pair_high),
 CONSTRAINT ck_friend_self CHECK (requester_id != receiver_id),
 CONSTRAINT ck_friend_status CHECK (status IN ('PENDING','ACCEPTED','REJECTED')),
 CONSTRAINT fk_friend_requester FOREIGN KEY (requester_id) REFERENCES `user`(user_id) ON DELETE RESTRICT,
 CONSTRAINT fk_friend_receiver FOREIGN KEY (receiver_id) REFERENCES `user`(user_id) ON DELETE RESTRICT,
 KEY idx_friend_receiver (receiver_id,status,created_at,friendship_id),
 KEY idx_friend_requester (requester_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `notification` (
 `notification_id` INT NOT NULL AUTO_INCREMENT,
 `sender_id` INT NULL,
 `receiver_id` INT NOT NULL,
 `type` VARCHAR(24) NOT NULL,
 `reference_id` INT NOT NULL,
 `content` VARCHAR(500) NOT NULL,
 `is_read` BOOLEAN NOT NULL DEFAULT FALSE,
 `created_at` DATETIME NOT NULL,
 PRIMARY KEY (notification_id),
 CONSTRAINT uq_notification_event UNIQUE (receiver_id,type,reference_id),
 CONSTRAINT ck_notification_type CHECK (type IN ('FRIEND_REQUEST','FRIEND_ACCEPTED','GIFT_RECEIVED')),
 CONSTRAINT ck_notification_read CHECK (is_read IN (0,1)),
 CONSTRAINT fk_notification_sender FOREIGN KEY (sender_id) REFERENCES `user`(user_id) ON DELETE RESTRICT,
 CONSTRAINT fk_notification_receiver FOREIGN KEY (receiver_id) REFERENCES `user`(user_id) ON DELETE RESTRICT,
 KEY idx_notification_list (receiver_id,created_at,notification_id),
 KEY idx_notification_unread (receiver_id,is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Transaction constraints (005)
ALTER TABLE cart_item ADD UNIQUE KEY uq_cart_product (cart_id, product_id);
ALTER TABLE `order`
  ADD request_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL,
  ADD pending_user_id INT GENERATED ALWAYS AS (CASE WHEN status='PENDING_PAYMENT' THEN user_id END) STORED,
  ADD UNIQUE KEY uq_pending_user (pending_user_id),
  ADD UNIQUE KEY uq_order_request (user_id,request_key),
  ADD INDEX idx_order_expiry (status,created_at),
  ADD INDEX idx_order_list (user_id,created_at);
ALTER TABLE order_item DROP CHECK ck_order_item_6,
  ADD CONSTRAINT ck_order_item_limit CHECK (final_price <= original_price);
CREATE TABLE order_item_component (
  component_id INT PRIMARY KEY AUTO_INCREMENT,
  order_item_id INT NOT NULL,
  product_id INT NOT NULL,
  original_price DECIMAL(10,2) NOT NULL,
  discount_rate DECIMAL(5,4) NOT NULL,
  final_price DECIMAL(10,2) NOT NULL,
  UNIQUE KEY uq_component_product (order_item_id,product_id),
  FOREIGN KEY (order_item_id) REFERENCES order_item(order_item_id),
  FOREIGN KEY (product_id) REFERENCES product(product_id),
  CHECK (original_price >= 0 AND final_price BETWEEN 0 AND original_price),
  CHECK (discount_rate BETWEEN 0 AND 1)
) ENGINE=InnoDB;
ALTER TABLE library
  ADD component_id INT NULL,
  ADD FOREIGN KEY (component_id) REFERENCES order_item_component(component_id),
  ADD playtime_minutes INT NOT NULL DEFAULT 0 CHECK (playtime_minutes >= 0);
ALTER TABLE refund
  ADD component_id INT NULL,
  ADD FOREIGN KEY (component_id) REFERENCES order_item_component(component_id),
  ADD successful_component INT GENERATED ALWAYS AS (CASE WHEN status='SUCCESS' THEN component_id END) STORED,
  ADD UNIQUE KEY uq_component_refund (successful_component);

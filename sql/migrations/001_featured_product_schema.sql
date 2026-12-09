-- Additive migration for an existing sdeam database, MySQL >= 8.0.16.
-- Run ONCE. Refuse an existing table rather than hide incompatible structure.
-- No ALTER/DROP of existing tables; no existing business data is changed.
USE `sdeam`;
SET NAMES utf8mb4;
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

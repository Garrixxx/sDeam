-- Optional demo initialization AFTER 001; never run data.sql on an existing DB.
-- Only inserts featured_product rows; preserves every already scheduled day.
-- Run serially while no other editor is writing the schedule (unique keys guard races).
USE `sdeam`;
SET NAMES utf8mb4;
SET SESSION time_zone = '+08:00';
START TRANSACTION;
-- Manually chosen fixtures, relative to the execution date (Beijing time).
-- Today includes Game 1, DLC 31, Bundle 37, and OFF_SALE Game 28.
-- Reuse Game 1 on another day; ordering is editorial, not algorithmic.
-- On an existing database, skip an ENTIRE day if it already has a schedule.
-- Missing fixture product IDs are skipped; inspect the result below.
SET @featured_today = CURRENT_DATE();
INSERT INTO `featured_product` (`product_id`, `featured_date`, `sort_order`)
SELECT s.`product_id`, s.`featured_date`, s.`sort_order`
FROM (
  SELECT 1 AS `product_id`, CAST(@featured_today AS DATE) AS `featured_date`, 1 AS `sort_order`
  UNION ALL SELECT 31, CAST(@featured_today AS DATE), 2
  UNION ALL SELECT 37, CAST(@featured_today AS DATE), 3
  UNION ALL SELECT 28, CAST(@featured_today AS DATE), 4
  UNION ALL SELECT 2, DATE_ADD(@featured_today, INTERVAL 1 DAY), 1
  UNION ALL SELECT 32, DATE_ADD(@featured_today, INTERVAL 1 DAY), 2
  UNION ALL SELECT 38, DATE_ADD(@featured_today, INTERVAL 1 DAY), 3
  UNION ALL SELECT 1, DATE_ADD(@featured_today, INTERVAL 1 DAY), 4
  UNION ALL SELECT 3, DATE_SUB(@featured_today, INTERVAL 1 DAY), 1
  UNION ALL SELECT 37, DATE_SUB(@featured_today, INTERVAL 1 DAY), 2
) AS s
JOIN `product` AS p ON p.`product_id` = s.`product_id`
WHERE NOT EXISTS (
  SELECT 1 FROM `featured_product` AS f WHERE f.`featured_date` = s.`featured_date`
);
COMMIT;
SELECT f.*, p.`name`, p.`product_type`, p.`status`
FROM `featured_product` AS f JOIN `product` AS p ON p.`product_id` = f.`product_id`
WHERE f.`featured_date` BETWEEN DATE_SUB(@featured_today, INTERVAL 1 DAY) AND DATE_ADD(@featured_today, INTERVAL 1 DAY)
ORDER BY f.`featured_date`, f.`sort_order`;

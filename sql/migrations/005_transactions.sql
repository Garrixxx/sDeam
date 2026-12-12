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

START TRANSACTION;
INSERT INTO order_item_component(order_item_id,product_id,original_price,discount_rate,final_price)
SELECT i.order_item_id,i.product_id,i.original_price,i.discount_rate,i.final_price
FROM order_item i JOIN product p USING(product_id) WHERE p.product_type IN ('GAME','DLC');
UPDATE library l
JOIN product p ON p.product_id=l.product_id
LEFT JOIN order_item_component c ON c.order_item_id=l.order_item_id AND c.product_id=l.product_id
SET l.component_id=c.component_id,
    l.playtime_minutes=CASE WHEN p.product_type='GAME' THEN 119+MOD(l.library_id,3) ELSE 0 END;
UPDATE refund r JOIN order_item_component c ON c.order_item_id=r.order_item_id AND c.final_price=r.amount
SET r.component_id=c.component_id;
COMMIT;

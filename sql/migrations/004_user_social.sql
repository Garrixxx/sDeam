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

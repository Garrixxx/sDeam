ALTER TABLE `user` ADD COLUMN nickname VARCHAR(50) NULL AFTER username;
UPDATE `user` SET nickname = username WHERE nickname IS NULL;
ALTER TABLE `user`
  MODIFY COLUMN nickname VARCHAR(50) NOT NULL,
  ADD CONSTRAINT ck_user_nickname_nonblank CHECK (REGEXP_LIKE(nickname, '[^[:space:]]'));

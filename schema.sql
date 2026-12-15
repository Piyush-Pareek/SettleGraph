-- Reference schema for MySQL 8. Hibernate creates the same tables automatically
-- (spring.jpa.hibernate.ddl-auto=update), so running this by hand is optional.
-- Money is stored as BIGINT paise (1 rupee = 100 paise) to avoid floating-point errors.

CREATE TABLE `groups` (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(100) NOT NULL,
  created_at  TIMESTAMP(6) NOT NULL
);

CREATE TABLE members (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  name      VARCHAR(100) NOT NULL,
  group_id  BIGINT NOT NULL,
  UNIQUE KEY uk_member_group_name (group_id, name),
  FOREIGN KEY (group_id) REFERENCES `groups`(id)
);

CREATE TABLE expenses (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  group_id           BIGINT NOT NULL,
  paid_by_member_id  BIGINT NOT NULL,
  amount_paise       BIGINT NOT NULL,
  description        VARCHAR(200) NOT NULL,
  created_at         TIMESTAMP(6) NOT NULL,
  FOREIGN KEY (group_id) REFERENCES `groups`(id),
  FOREIGN KEY (paid_by_member_id) REFERENCES members(id)
);

CREATE TABLE expense_splits (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  expense_id   BIGINT NOT NULL,
  member_id    BIGINT NOT NULL,
  share_paise  BIGINT NOT NULL,
  FOREIGN KEY (expense_id) REFERENCES expenses(id),
  FOREIGN KEY (member_id) REFERENCES members(id)
);

CREATE TABLE settlements (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  group_id        BIGINT NOT NULL,
  from_member_id  BIGINT NOT NULL,
  to_member_id    BIGINT NOT NULL,
  amount_paise    BIGINT NOT NULL,
  created_at      TIMESTAMP(6) NOT NULL,
  FOREIGN KEY (group_id) REFERENCES `groups`(id),
  FOREIGN KEY (from_member_id) REFERENCES members(id),
  FOREIGN KEY (to_member_id) REFERENCES members(id)
);

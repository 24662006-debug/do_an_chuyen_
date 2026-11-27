CREATE TABLE IF NOT EXISTS roles (
  role_id BIGINT NOT NULL AUTO_INCREMENT,
  role_name VARCHAR(40) NOT NULL,
  PRIMARY KEY (role_id),
  UNIQUE KEY uk_roles_role_name (role_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL,
  email VARCHAR(150) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_users_email (email),
  KEY ix_users_role_id (role_id),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customers (
  customer_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  address VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (customer_id),
  UNIQUE KEY uk_customers_user_id (user_id),
  CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS auth_sessions (
  session_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at DATETIME(3) NOT NULL,
  revoked_at DATETIME(3) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (session_id),
  UNIQUE KEY uk_auth_sessions_token_hash (token_hash),
  KEY ix_auth_sessions_user_expiry (user_id, expires_at),
  CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  reset_token_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at DATETIME(3) NOT NULL,
  used_at DATETIME(3) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (reset_token_id),
  UNIQUE KEY uk_password_reset_token_hash (token_hash),
  KEY ix_password_reset_user_expiry (user_id, expires_at),
  CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO roles (role_name) VALUES ('CUSTOMER'), ('ADMIN');

CREATE TABLE IF NOT EXISTS ticket_types (
  ticket_type_id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(500) NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (ticket_type_id),
  UNIQUE KEY uk_ticket_types_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS swim_courses (
  course_id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(150) NOT NULL,
  description VARCHAR(1000) NOT NULL,
  schedule VARCHAR(200) NOT NULL,
  capacity INT NOT NULL,
  price DECIMAL(12,2) NOT NULL DEFAULT 0,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pool_bookings (
  booking_id BIGINT NOT NULL AUTO_INCREMENT,
  booking_code VARCHAR(24) NOT NULL,
  customer_id BIGINT NOT NULL,
  ticket_type_id BIGINT NOT NULL,
  visit_date DATE NOT NULL,
  quantity INT NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  confirmed_at DATETIME NULL,
  PRIMARY KEY (booking_id),
  UNIQUE KEY uk_pool_bookings_code (booking_code),
  KEY ix_pool_bookings_customer_date (customer_id, visit_date),
  KEY ix_pool_bookings_status (status),
  CONSTRAINT fk_pool_bookings_customer FOREIGN KEY (customer_id) REFERENCES customers (customer_id),
  CONSTRAINT fk_pool_bookings_ticket FOREIGN KEY (ticket_type_id) REFERENCES ticket_types (ticket_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pool_booking_payments (
  booking_id BIGINT NOT NULL,
  payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
  paid_at DATETIME NULL,
  refunded_at DATETIME NULL,
  PRIMARY KEY (booking_id),
  CONSTRAINT fk_booking_payment_booking FOREIGN KEY (booking_id) REFERENCES pool_bookings (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pool_booking_ticket_snapshots (
  booking_id BIGINT NOT NULL,
  ticket_name VARCHAR(100) NOT NULL,
  PRIMARY KEY (booking_id),
  CONSTRAINT fk_booking_ticket_snapshot FOREIGN KEY (booking_id) REFERENCES pool_bookings (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pool_booking_checkins (
  booking_id BIGINT NOT NULL,
  checked_in_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (booking_id),
  CONSTRAINT fk_booking_checkin_booking FOREIGN KEY (booking_id) REFERENCES pool_bookings (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pool_daily_capacities (
  visit_date DATE NOT NULL,
  capacity INT NOT NULL,
  is_custom BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (visit_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO pool_booking_payments (booking_id)
SELECT booking_id FROM pool_bookings;

INSERT IGNORE INTO pool_booking_ticket_snapshots (booking_id,ticket_name)
SELECT b.booking_id,t.name FROM pool_bookings b
JOIN ticket_types t ON t.ticket_type_id=b.ticket_type_id;

CREATE TABLE IF NOT EXISTS course_enrollments (
  enrollment_id BIGINT NOT NULL AUTO_INCREMENT,
  enrollment_code VARCHAR(24) NOT NULL,
  customer_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  confirmed_at DATETIME NULL,
  PRIMARY KEY (enrollment_id),
  UNIQUE KEY uk_course_enrollments_code (enrollment_code),
  UNIQUE KEY uk_course_enrollments_customer_course (customer_id, course_id),
  KEY ix_course_enrollments_course_status (course_id, status),
  CONSTRAINT fk_course_enrollments_customer FOREIGN KEY (customer_id) REFERENCES customers (customer_id),
  CONSTRAINT fk_course_enrollments_course FOREIGN KEY (course_id) REFERENCES swim_courses (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS course_enrollment_prices (
  enrollment_id BIGINT NOT NULL,
  course_title VARCHAR(150) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (enrollment_id),
  CONSTRAINT fk_enrollment_price_enrollment FOREIGN KEY (enrollment_id) REFERENCES course_enrollments (enrollment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO course_enrollment_prices (enrollment_id,course_title,amount)
SELECT e.enrollment_id,c.title,c.price FROM course_enrollments e
JOIN swim_courses c ON c.course_id=e.course_id;

CREATE TABLE IF NOT EXISTS course_enrollment_payments (
  enrollment_id BIGINT NOT NULL,
  payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
  paid_at DATETIME NULL,
  PRIMARY KEY (enrollment_id),
  CONSTRAINT fk_enrollment_payment_enrollment FOREIGN KEY (enrollment_id) REFERENCES course_enrollments (enrollment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO course_enrollment_payments (enrollment_id)
SELECT enrollment_id FROM course_enrollments;

INSERT IGNORE INTO ticket_types (name, description, unit_price) VALUES
  ('Vé người lớn', 'Vé vào hồ bơi trong ngày dành cho người lớn.', 60000),
  ('Vé trẻ em', 'Vé vào hồ bơi trong ngày dành cho trẻ em.', 40000),
  ('Vé buổi tối', 'Vé sử dụng hồ bơi trong khung giờ buổi tối.', 45000);

INSERT INTO swim_courses (title, description, schedule, capacity, price)
SELECT 'Bơi căn bản', 'Làm quen với môi trường nước, tập thở và các kỹ thuật bơi cơ bản.', 'Thứ 2, 4, 6 · 17:30', 12, 1200000
WHERE NOT EXISTS (SELECT 1 FROM swim_courses WHERE title = 'Bơi căn bản');
INSERT INTO swim_courses (title, description, schedule, capacity, price)
SELECT 'Bơi nâng cao', 'Hoàn thiện kỹ thuật bơi sải, bơi ếch và tăng sức bền.', 'Thứ 3, 5, 7 · 18:30', 10, 1500000
WHERE NOT EXISTS (SELECT 1 FROM swim_courses WHERE title = 'Bơi nâng cao');

-- MySQL 8.0.16+ · 初始化空库，不覆盖已有表
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS lab_booking CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE lab_booking;

CREATE TABLE app_user (
  user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_no VARCHAR(24) NOT NULL UNIQUE,
  full_name VARCHAR(40) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  user_role ENUM('学生','管理员') NOT NULL,
  enabled_flag TINYINT NOT NULL DEFAULT 1 CHECK (enabled_flag IN (0,1)),
  gender ENUM('男','女') NULL COMMENT '原型个人中心扩展'
) ENGINE=InnoDB;

CREATE TABLE lab_room (
  lab_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  lab_code VARCHAR(24) NOT NULL UNIQUE,
  lab_name VARCHAR(60) NOT NULL,
  location VARCHAR(100) NOT NULL,
  manager_id BIGINT NOT NULL,
  FOREIGN KEY(manager_id) REFERENCES app_user(user_id)
) ENGINE=InnoDB;

CREATE TABLE device_category (
  category_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_name VARCHAR(50) NOT NULL UNIQUE,
  description VARCHAR(200)
) ENGINE=InnoDB;

CREATE TABLE device (
  device_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  asset_no VARCHAR(40) NOT NULL UNIQUE,
  device_name VARCHAR(80) NOT NULL,
  model_spec VARCHAR(80),
  device_status ENUM('可预约','暂停预约','维修中') NOT NULL DEFAULT '可预约',
  lab_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  FOREIGN KEY(lab_id) REFERENCES lab_room(lab_id),
  FOREIGN KEY(category_id) REFERENCES device_category(category_id)
) ENGINE=InnoDB;

CREATE TABLE device_slot (
  slot_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  start_at DATETIME NOT NULL,
  end_at DATETIME NOT NULL,
  open_flag TINYINT NOT NULL DEFAULT 1 CHECK (open_flag IN (0,1)),
  CHECK(end_at>start_at),
  UNIQUE(device_id,start_at),
  FOREIGN KEY(device_id) REFERENCES device(device_id)
) ENGINE=InnoDB;

CREATE TABLE reservation (
  booking_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  slot_id BIGINT NOT NULL,
  purpose VARCHAR(200) NOT NULL,
  booking_status ENUM('待审批','已通过','已驳回','已取消','使用中','已完成') NOT NULL DEFAULT '待审批',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  cancel_reason VARCHAR(200),
  -- 待审批即占用，驳回或取消后可重新申请
  occupied_slot BIGINT GENERATED ALWAYS AS
    (CASE WHEN booking_status IN ('已取消','已驳回') THEN NULL ELSE slot_id END) VIRTUAL UNIQUE,
  FOREIGN KEY(user_id) REFERENCES app_user(user_id),
  FOREIGN KEY(slot_id) REFERENCES device_slot(slot_id),
  INDEX(user_id,booking_status), INDEX(created_at)
) ENGINE=InnoDB;

CREATE TABLE booking_review (
  review_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  booking_id BIGINT NOT NULL UNIQUE,
  reviewer_id BIGINT NOT NULL,
  decision ENUM('已通过','已驳回') NOT NULL,
  review_note VARCHAR(200),
  reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(booking_id) REFERENCES reservation(booking_id),
  FOREIGN KEY(reviewer_id) REFERENCES app_user(user_id)
) ENGINE=InnoDB;

CREATE TABLE usage_record (
  usage_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  booking_id BIGINT NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  check_in_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  check_out_at DATETIME,
  condition_note VARCHAR(200),
  usage_note VARCHAR(200),
  CHECK(check_out_at>=check_in_at),
  FOREIGN KEY(booking_id) REFERENCES reservation(booking_id),
  FOREIGN KEY(user_id) REFERENCES app_user(user_id)
) ENGINE=InnoDB;

CREATE TABLE fault_report (
  report_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  description VARCHAR(300) NOT NULL,
  report_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status ENUM('待处理','处理中','已处理') NOT NULL DEFAULT '待处理',
  result VARCHAR(300),
  FOREIGN KEY(device_id) REFERENCES device(device_id),
  FOREIGN KEY(user_id) REFERENCES app_user(user_id),
  UNIQUE(report_id,device_id)
) ENGINE=InnoDB;

CREATE TABLE maintenance (
  maint_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME,
  maint_note VARCHAR(300) NOT NULL,
  CHECK(finished_at>=started_at),
  FOREIGN KEY(device_id) REFERENCES device(device_id),
  UNIQUE(maint_id,device_id)
) ENGINE=InnoDB;

CREATE TABLE fault_maintenance (
  report_id BIGINT NOT NULL,
  maint_id BIGINT NOT NULL,
  device_id BIGINT NOT NULL,
  PRIMARY KEY(report_id,maint_id),
  FOREIGN KEY(report_id,device_id) REFERENCES fault_report(report_id,device_id),
  FOREIGN KEY(maint_id,device_id) REFERENCES maintenance(maint_id,device_id)
) ENGINE=InnoDB;

CREATE DATABASE IF NOT EXISTS glowkid_crm DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE glowkid_crm;

CREATE TABLE IF NOT EXISTS sys_dept (
  id BIGINT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  parent_id BIGINT DEFAULT 0,
  sort INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_parent (parent_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY,
  username VARCHAR(64) NOT NULL,
  password_hash VARCHAR(128) NOT NULL,
  real_name VARCHAR(64) NOT NULL,
  dept_id BIGINT NULL,
  email VARCHAR(128) NULL,
  phone VARCHAR(32) NULL,
  status TINYINT DEFAULT 1,
  last_login_at DATETIME NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username),
  INDEX idx_dept (dept_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY,
  code VARCHAR(32) NOT NULL,
  name VARCHAR(64) NOT NULL,
  data_scope TINYINT DEFAULT 1,
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_user_role (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_audit_log (
  id BIGINT PRIMARY KEY,
  user_id BIGINT NULL,
  module VARCHAR(64) NOT NULL,
  action VARCHAR(64) NOT NULL,
  target_id VARCHAR(64) NULL,
  detail JSON NULL,
  ip VARCHAR(64) NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_time (user_id, created_at),
  INDEX idx_module_time (module, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_company (
  id BIGINT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  name_en VARCHAR(128) NULL,
  address VARCHAR(255) NULL,
  phone VARCHAR(64) NULL,
  email VARCHAR(128) NULL,
  bank_info VARCHAR(255) NULL,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_doc_rule (
  id BIGINT PRIMARY KEY,
  pi_template VARCHAR(128) NOT NULL,
  ci_template VARCHAR(128) NOT NULL,
  pl_template VARCHAR(128) NOT NULL,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_notice (
  id BIGINT PRIMARY KEY,
  user_id BIGINT NULL,
  title VARCHAR(128) NOT NULL,
  content VARCHAR(512) NULL,
  read_flag TINYINT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user (user_id, read_flag)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_setting (
  setting_key VARCHAR(64) PRIMARY KEY,
  setting_value VARCHAR(512) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_backup (
  id BIGINT PRIMARY KEY,
  file_path VARCHAR(255) NOT NULL,
  created_by BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_stage (
  id BIGINT PRIMARY KEY,
  code VARCHAR(32) NOT NULL,
  name VARCHAR(64) NOT NULL,
  sort INT DEFAULT 0,
  probability TINYINT DEFAULT 0,
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_customer_field (
  id BIGINT PRIMARY KEY,
  field_key VARCHAR(64) NOT NULL,
  label VARCHAR(64) NOT NULL,
  field_type VARCHAR(16) NOT NULL,
  options JSON NULL,
  required TINYINT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  sort INT DEFAULT 0,
  UNIQUE KEY uk_key (field_key)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_customer (
  id BIGINT PRIMARY KEY,
  company VARCHAR(255) NOT NULL,
  company_en VARCHAR(255) NULL,
  country VARCHAR(64) NULL,
  city VARCHAR(64) NULL,
  website VARCHAR(255) NULL,
  industry VARCHAR(64) NULL,
  contact_name VARCHAR(64) NULL,
  contact_title VARCHAR(64) NULL,
  email VARCHAR(128) NULL,
  whatsapp VARCHAR(64) NULL,
  facebook VARCHAR(128) NULL,
  stage VARCHAR(32) DEFAULT 'LEAD',
  source_channel VARCHAR(32) NULL,
  score INT DEFAULT 0,
  favorite TINYINT DEFAULT 0,
  dynamic_fields JSON NULL,
  owner_id BIGINT NULL,
  next_follow_at DATE NULL,
  last_contact_at DATETIME NULL,
  remark TEXT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_stage (stage),
  INDEX idx_owner (owner_id),
  INDEX idx_source (source_channel),
  INDEX idx_follow (next_follow_at),
  INDEX idx_company (company)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_follow_up (
  id BIGINT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  channel VARCHAR(32) NOT NULL,
  content TEXT NOT NULL,
  next_follow_at DATE NULL,
  operator_id BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_customer (customer_id, created_at),
  INDEX idx_operator (operator_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_pi (
  id BIGINT PRIMARY KEY,
  pi_no VARCHAR(64) NOT NULL,
  customer_id BIGINT NOT NULL,
  status VARCHAR(16) DEFAULT 'DRAFT',
  pi_date DATE NULL,
  currency VARCHAR(8) DEFAULT 'USD',
  total_amount DECIMAL(18,2) DEFAULT 0.00,
  order_id BIGINT NULL,
  archive_zip VARCHAR(255) NULL,
  archived_at DATETIME NULL,
  creator_id BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pi_no (pi_no),
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_pi_item (
  id BIGINT PRIMARY KEY,
  pi_id BIGINT NOT NULL,
  product_name VARCHAR(255) NOT NULL,
  model VARCHAR(64) NULL,
  qty INT DEFAULT 0,
  unit VARCHAR(16) DEFAULT 'PCS',
  unit_price DECIMAL(18,2) DEFAULT 0.00,
  remark VARCHAR(255) NULL,
  INDEX idx_pi (pi_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_order (
  id BIGINT PRIMARY KEY,
  order_no VARCHAR(64) NOT NULL,
  pi_id BIGINT NULL,
  customer_id BIGINT NOT NULL,
  status VARCHAR(32) DEFAULT 'PRODUCING',
  currency VARCHAR(8) DEFAULT 'USD',
  total_amount DECIMAL(18,2) DEFAULT 0.00,
  eta DATE NULL,
  ship_approved_by BIGINT NULL,
  ship_approved_at DATETIME NULL,
  owner_id BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_order_no (order_no),
  INDEX idx_customer (customer_id),
  INDEX idx_status (status),
  INDEX idx_eta (eta)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_order_item (
  id BIGINT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  product_name VARCHAR(255) NOT NULL,
  model VARCHAR(64) NULL,
  qty INT DEFAULT 0,
  unit_price DECIMAL(18,2) DEFAULT 0.00,
  INDEX idx_order (order_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_payment (
  id BIGINT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  invoice_no VARCHAR(64) NULL,
  due_date DATE NULL,
  paid_amount DECIMAL(18,2) NOT NULL,
  paid_at DATE NULL,
  method VARCHAR(32) NULL,
  voucher_path VARCHAR(255) NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_order (order_id),
  INDEX idx_due (due_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_document (
  id BIGINT PRIMARY KEY,
  doc_no VARCHAR(64) NOT NULL,
  doc_type VARCHAR(8) NOT NULL,
  customer_id BIGINT NOT NULL,
  order_id BIGINT NULL,
  file_path VARCHAR(255) NULL,
  generated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_doc_no (doc_no),
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS crm_attachment (
  id BIGINT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  pi_id BIGINT NULL,
  folder_name VARCHAR(64) NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  file_path VARCHAR(255) NOT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_channel_account (
  id BIGINT PRIMARY KEY,
  channel VARCHAR(32) NOT NULL,
  mode VARCHAR(16) NOT NULL,
  account_name VARCHAR(128) NULL,
  access_token_encrypted TEXT NULL,
  smtp_host VARCHAR(128) NULL,
  smtp_port INT NULL,
  page_id VARCHAR(64) NULL,
  phone_number_id VARCHAR(64) NULL,
  webhook_secret VARCHAR(128) NULL,
  daily_limit INT DEFAULT 200,
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_channel (channel)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_lead (
  id BIGINT PRIMARY KEY,
  customer_id BIGINT NULL,
  channel VARCHAR(32) NOT NULL,
  external_id VARCHAR(128) NULL,
  company VARCHAR(255) NOT NULL,
  contact_name VARCHAR(64) NULL,
  country VARCHAR(64) NULL,
  email VARCHAR(128) NULL,
  whatsapp VARCHAR(64) NULL,
  raw_content TEXT NULL,
  status VARCHAR(24) DEFAULT 'NEW',
  owner_id BIGINT NULL,
  dedup_hash CHAR(32) NULL,
  captured_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_status (status),
  INDEX idx_channel (channel),
  INDEX idx_dedup (dedup_hash),
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_social_profile (
  id BIGINT PRIMARY KEY,
  customer_id BIGINT NULL,
  lead_id BIGINT NULL,
  channel VARCHAR(32) NULL,
  profile_url VARCHAR(255) NULL,
  summary TEXT NULL,
  score INT DEFAULT 0,
  recommend_strategy TEXT NULL,
  model_version VARCHAR(64) NULL,
  analyzed_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_customer (customer_id),
  INDEX idx_lead (lead_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_profile_tag (
  id BIGINT PRIMARY KEY,
  profile_id BIGINT NOT NULL,
  tag_key VARCHAR(64) NOT NULL,
  tag_value VARCHAR(128) NOT NULL,
  INDEX idx_profile (profile_id),
  INDEX idx_tag (tag_key, tag_value)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_email_template (
  id BIGINT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  subject VARCHAR(255) NULL,
  body_html TEXT NULL,
  variables JSON NULL,
  enabled TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_sequence (
  id BIGINT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  target_rule JSON NULL,
  status VARCHAR(16) DEFAULT 'ACTIVE',
  owner_id BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_sequence_step (
  id BIGINT PRIMARY KEY,
  sequence_id BIGINT NOT NULL,
  step_no INT NOT NULL,
  offset_days INT NOT NULL,
  channel VARCHAR(32) NOT NULL,
  exec_mode VARCHAR(16) NOT NULL,
  template_id BIGINT NULL,
  send_hour INT DEFAULT 9,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_sequence (sequence_id, step_no)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_outreach_task (
  id BIGINT PRIMARY KEY,
  sequence_id BIGINT NOT NULL,
  step_id BIGINT NOT NULL,
  customer_id BIGINT NOT NULL,
  lead_id BIGINT NULL,
  channel VARCHAR(32) NOT NULL,
  exec_mode VARCHAR(16) NOT NULL,
  content TEXT NULL,
  scheduled_at DATETIME NOT NULL,
  status VARCHAR(16) DEFAULT 'PENDING',
  idempotent_key VARCHAR(128) NOT NULL,
  retry_count INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_idempotent (idempotent_key),
  INDEX idx_status_time (status, scheduled_at),
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_outreach_log (
  id BIGINT PRIMARY KEY,
  task_id BIGINT NOT NULL,
  customer_id BIGINT NOT NULL,
  event VARCHAR(32) NOT NULL,
  event_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  detail JSON NULL,
  INDEX idx_task (task_id),
  INDEX idx_customer (customer_id),
  INDEX idx_event (event)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_finder_job (
  id BIGINT PRIMARY KEY,
  keyword VARCHAR(128) NOT NULL,
  channel VARCHAR(32) NOT NULL,
  status VARCHAR(16) DEFAULT 'DONE',
  result_count INT DEFAULT 0,
  owner_id BIGINT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_owner_time (owner_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_conversation (
  id BIGINT PRIMARY KEY,
  lead_id BIGINT NULL,
  customer_id BIGINT NULL,
  channel VARCHAR(32) NOT NULL,
  external_thread_id VARCHAR(128) NULL,
  last_message_at DATETIME NULL,
  unread_count INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_lead (lead_id),
  INDEX idx_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_message (
  id BIGINT PRIMARY KEY,
  conversation_id BIGINT NOT NULL,
  direction VARCHAR(8) NOT NULL,
  content TEXT NULL,
  send_status VARCHAR(16) NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_conversation (conversation_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS dev_blacklist (
  id BIGINT PRIMARY KEY,
  email VARCHAR(128) NULL,
  whatsapp VARCHAR(64) NULL,
  reason VARCHAR(128) NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_email (email),
  INDEX idx_whatsapp (whatsapp)
) ENGINE=InnoDB;

INSERT IGNORE INTO crm_stage (id, code, name, sort, probability) VALUES
  (1,'LEAD','线索',1,10),(2,'INTENT','意向客户',2,30),(3,'QUOTED','已发送报价',3,50),
  (4,'SAMPLE','样品试用',4,70),(5,'WON','成交',5,100),(6,'LOST','丢单',6,0);

INSERT IGNORE INTO sys_role (id, code, name, data_scope) VALUES
  (1,'ADMIN','管理员',3),(2,'MANAGER','业务主管',2),(3,'SALES','业务员',1);

INSERT IGNORE INTO sys_dept (id, name, parent_id, sort) VALUES
  (1,'销售一部',0,1),(2,'销售二部',0,2);

INSERT IGNORE INTO crm_customer_field (id, field_key, label, field_type, options, required, sort) VALUES
  (1,'annual_volume','年采购量','text',NULL,0,1),
  (2,'certification','认证要求','select','["CE","RoHS","FCC","ISO9001"]',0,2),
  (3,'oem_required','是否需要OEM','select','["是","否"]',0,3);

INSERT IGNORE INTO dev_channel_account (id, channel, mode, account_name, daily_limit) VALUES
  (1,'EMAIL','MOCK','SMTP 企业邮箱（模拟）',200),
  (2,'WHATSAPP','MOCK','WhatsApp 官方接口（模拟）',200),
  (3,'FACEBOOK','MOCK','Facebook 官方接口（模拟）',200);

INSERT IGNORE INTO sys_company (id, name, name_en, address, phone, email, bank_info) VALUES
  (1,'GlowKid','GlowKid Co., Ltd.','Shenzhen, China','0755-00000000','sales@glowkid.example','Bank of China / 0000');

INSERT IGNORE INTO sys_doc_rule (id, pi_template, ci_template, pl_template) VALUES
  (1,'PI-{yyyyMMdd}-{seq}','CI-{abbr}-{yyyyMMdd}{seq}','PL-{abbr}-{yyyyMMdd}{seq}');

INSERT IGNORE INTO sys_setting (setting_key, setting_value) VALUES
  ('daily_per_customer','1'),
  ('daily_global_limit','200'),
  ('reply_action','STOP_AND_NOTIFY'),
  ('channel_mode','MOCK'),
  ('mail_mode','MOCK'),
  ('ai_mode','MOCK');

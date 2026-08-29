SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS erp CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE erp;

CREATE TABLE IF NOT EXISTS sys_department (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, dept_name VARCHAR(100) NOT NULL UNIQUE, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL
);
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(50) NOT NULL UNIQUE, real_name VARCHAR(50) NOT NULL, phone VARCHAR(20), password_hash VARCHAR(255) NOT NULL, dept_id BIGINT, status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', last_login_at DATETIME NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_user_status(status), CONSTRAINT fk_user_dept FOREIGN KEY(dept_id) REFERENCES sys_department(id)
);
CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, role_code VARCHAR(50) NOT NULL UNIQUE, role_name VARCHAR(100) NOT NULL UNIQUE, status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL
);
CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, permission_code VARCHAR(100) NOT NULL UNIQUE, permission_name VARCHAR(100) NOT NULL, created_at DATETIME NOT NULL
);
CREATE TABLE IF NOT EXISTS sys_user_role (user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, PRIMARY KEY(user_id,role_id), CONSTRAINT fk_ur_user FOREIGN KEY(user_id) REFERENCES sys_user(id), CONSTRAINT fk_ur_role FOREIGN KEY(role_id) REFERENCES sys_role(id));
CREATE TABLE IF NOT EXISTS sys_role_permission (role_id BIGINT NOT NULL, permission_id BIGINT NOT NULL, PRIMARY KEY(role_id,permission_id), CONSTRAINT fk_rp_role FOREIGN KEY(role_id) REFERENCES sys_role(id), CONSTRAINT fk_rp_permission FOREIGN KEY(permission_id) REFERENCES sys_permission(id));

CREATE TABLE IF NOT EXISTS customer (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, customer_code VARCHAR(50) NOT NULL UNIQUE, customer_name VARCHAR(200) NOT NULL, customer_type VARCHAR(50), contact_name VARCHAR(50), phone VARCHAR(20), status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', address VARCHAR(255), remark VARCHAR(500), created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_customer_name(customer_name), INDEX idx_customer_status(status)
);
CREATE TABLE IF NOT EXISTS supplier (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, supplier_code VARCHAR(50) NOT NULL UNIQUE, supplier_name VARCHAR(200) NOT NULL, supplier_type VARCHAR(50), contact_name VARCHAR(50), phone VARCHAR(20), status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', address VARCHAR(255), remark VARCHAR(500), created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_supplier_name(supplier_name), INDEX idx_supplier_status(status)
);
CREATE TABLE IF NOT EXISTS inventory_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, sku VARCHAR(100) NOT NULL UNIQUE, product_name VARCHAR(200) NOT NULL, item_type VARCHAR(30) NOT NULL DEFAULT 'OTHER_MATERIAL', category VARCHAR(100), model_code VARCHAR(100), series_name VARCHAR(100), material VARCHAR(200), color VARCHAR(100), image_url VARCHAR(500), row_version INT NOT NULL DEFAULT 0, specification VARCHAR(200), unit VARCHAR(20), unit_cost DECIMAL(18,2) NOT NULL DEFAULT 0, quantity INT NOT NULL DEFAULT 0, available_quantity INT NOT NULL DEFAULT 0, warning_threshold INT NOT NULL DEFAULT 0, status VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_inventory_name(product_name), INDEX idx_inventory_category(category), INDEX idx_inventory_item_type(item_type), INDEX idx_inventory_series(series_name), INDEX idx_inventory_status(status), CONSTRAINT chk_inventory_item_type CHECK(item_type IN ('FINISHED_GOOD','RAW_MATERIAL','COMPONENT','CONSUMABLE','PACKAGING','OTHER_MATERIAL'))
);
CREATE TABLE IF NOT EXISTS product_bom (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, finished_item_id BIGINT NOT NULL, version_no VARCHAR(30) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', effective_date DATE, remark VARCHAR(500), row_version INT NOT NULL DEFAULT 0, created_by BIGINT, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, UNIQUE KEY uk_bom_finished_version(finished_item_id,version_no), INDEX idx_bom_finished_status(finished_item_id,status), CONSTRAINT fk_bom_finished_item FOREIGN KEY(finished_item_id) REFERENCES inventory_item(id)
);
CREATE TABLE IF NOT EXISTS product_bom_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, bom_id BIGINT NOT NULL, material_item_id BIGINT NOT NULL, quantity DECIMAL(18,4) NOT NULL, loss_rate DECIMAL(8,4) NOT NULL DEFAULT 0, unit VARCHAR(20) NOT NULL, sequence_no INT NOT NULL DEFAULT 0, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, UNIQUE KEY uk_bom_material(bom_id,material_item_id), INDEX idx_bom_item_material(material_item_id), CONSTRAINT fk_bom_item_bom FOREIGN KEY(bom_id) REFERENCES product_bom(id) ON DELETE CASCADE, CONSTRAINT fk_bom_item_material FOREIGN KEY(material_item_id) REFERENCES inventory_item(id)
);
CREATE TABLE IF NOT EXISTS sales_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(50) NOT NULL UNIQUE, customer_id BIGINT NOT NULL, total_amount DECIMAL(18,2) NOT NULL DEFAULT 0, order_date DATE NOT NULL, delivery_date DATE, status VARCHAR(30) NOT NULL, remark VARCHAR(500), created_by BIGINT, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_sales_date(order_date), INDEX idx_sales_status(status), CONSTRAINT fk_sales_customer FOREIGN KEY(customer_id) REFERENCES customer(id)
);
CREATE TABLE IF NOT EXISTS sales_order_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, item_id BIGINT NOT NULL, product_name_snapshot VARCHAR(200), sku_snapshot VARCHAR(100), model_code_snapshot VARCHAR(100), series_name_snapshot VARCHAR(100), material_snapshot VARCHAR(200), color_snapshot VARCHAR(100), specification_snapshot VARCHAR(200), image_url_snapshot VARCHAR(500), quantity INT NOT NULL, unit_price DECIMAL(18,2) NOT NULL, discount DECIMAL(8,2) NOT NULL DEFAULT 100, amount DECIMAL(18,2) NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, CONSTRAINT fk_soi_order FOREIGN KEY(order_id) REFERENCES sales_order(id) ON DELETE CASCADE, CONSTRAINT fk_soi_item FOREIGN KEY(item_id) REFERENCES inventory_item(id)
);
CREATE TABLE IF NOT EXISTS purchase_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(50) NOT NULL UNIQUE, supplier_id BIGINT NOT NULL, total_amount DECIMAL(18,2) NOT NULL DEFAULT 0, order_date DATE NOT NULL, expected_arrival_date DATE, status VARCHAR(30) NOT NULL, remark VARCHAR(500), created_by BIGINT, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_purchase_date(order_date), INDEX idx_purchase_status(status), CONSTRAINT fk_purchase_supplier FOREIGN KEY(supplier_id) REFERENCES supplier(id)
);
CREATE TABLE IF NOT EXISTS production_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(50) NOT NULL UNIQUE, product_name VARCHAR(200) NOT NULL, planned_quantity INT NOT NULL, planned_start_date DATE, planned_end_date DATE, status VARCHAR(30) NOT NULL, remark VARCHAR(500), created_by BIGINT, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_production_status(status), INDEX idx_production_date(planned_start_date)
);
CREATE TABLE IF NOT EXISTS receivable (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, bill_no VARCHAR(50) NOT NULL UNIQUE, customer_id BIGINT NOT NULL, receivable_amount DECIMAL(18,2) NOT NULL, received_amount DECIMAL(18,2) NOT NULL DEFAULT 0, outstanding_amount DECIMAL(18,2) NOT NULL DEFAULT 0, due_date DATE, status VARCHAR(30) NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, INDEX idx_receivable_status(status), INDEX idx_receivable_due(due_date), CONSTRAINT fk_receivable_customer FOREIGN KEY(customer_id) REFERENCES customer(id)
);
CREATE TABLE IF NOT EXISTS inventory_transaction (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, sku VARCHAR(100) NOT NULL, type VARCHAR(20) NOT NULL, quantity INT NOT NULL, business_no VARCHAR(100), remark VARCHAR(500), operator_id BIGINT, created_at DATETIME NOT NULL, INDEX idx_tx_sku_time(sku,created_at), INDEX idx_tx_business(business_no)
);
CREATE TABLE IF NOT EXISTS sys_audit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT, module VARCHAR(50), action VARCHAR(255), target_id BIGINT, request_method VARCHAR(20), request_uri VARCHAR(255), ip VARCHAR(64), detail VARCHAR(1000), created_at DATETIME NOT NULL, INDEX idx_audit_user_time(user_id,created_at), INDEX idx_audit_module(module)
);

ALTER TABLE inventory_item
  ADD COLUMN item_type VARCHAR(30) NOT NULL DEFAULT 'OTHER_MATERIAL' AFTER product_name,
  ADD COLUMN model_code VARCHAR(100) NULL AFTER category,
  ADD COLUMN series_name VARCHAR(100) NULL AFTER model_code,
  ADD COLUMN material VARCHAR(200) NULL AFTER series_name,
  ADD COLUMN color VARCHAR(100) NULL AFTER material,
  ADD COLUMN image_url VARCHAR(500) NULL AFTER color,
  ADD COLUMN row_version INT NOT NULL DEFAULT 0 AFTER image_url,
  ADD INDEX idx_inventory_item_type (item_type),
  ADD INDEX idx_inventory_series (series_name);

CREATE TABLE furniture_bom (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  finished_item_id BIGINT NOT NULL,
  version_no VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  effective_date DATE NULL,
  remark VARCHAR(500) NULL,
  row_version INT NOT NULL DEFAULT 0,
  created_by BIGINT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_bom_finished_version (finished_item_id, version_no),
  INDEX idx_bom_finished_status (finished_item_id, status),
  CONSTRAINT fk_bom_finished_item FOREIGN KEY (finished_item_id) REFERENCES inventory_item(id)
);

CREATE TABLE furniture_bom_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  bom_id BIGINT NOT NULL,
  material_item_id BIGINT NOT NULL,
  quantity DECIMAL(18,4) NOT NULL,
  loss_rate DECIMAL(8,4) NOT NULL DEFAULT 0,
  unit VARCHAR(20) NOT NULL,
  sequence_no INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_bom_material (bom_id, material_item_id),
  INDEX idx_bom_item_material (material_item_id),
  CONSTRAINT fk_bom_item_bom FOREIGN KEY (bom_id) REFERENCES furniture_bom(id) ON DELETE CASCADE,
  CONSTRAINT fk_bom_item_material FOREIGN KEY (material_item_id) REFERENCES inventory_item(id)
);

ALTER TABLE sales_order_item
  ADD COLUMN created_at DATETIME NULL AFTER amount,
  ADD COLUMN updated_at DATETIME NULL AFTER created_at;

UPDATE sales_order_item soi
JOIN sales_order so ON so.id = soi.order_id
SET soi.created_at = so.created_at,
    soi.updated_at = so.updated_at
WHERE soi.created_at IS NULL OR soi.updated_at IS NULL;

ALTER TABLE sales_order_item
  MODIFY created_at DATETIME NOT NULL,
  MODIFY updated_at DATETIME NOT NULL;

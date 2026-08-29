-- Development-only virtual records for the 2026-08 demonstration.
-- Run only against the local ERP development database.
START TRANSACTION;

INSERT INTO sales_order(order_no, customer_id, total_amount, order_date, delivery_date, status, remark, created_by, created_at, updated_at) VALUES
('SO2026081801', 1, 58800.00, '2026-08-18', '2026-08-20', 'PENDING_REVIEW', '虚拟演示数据-2026-08', 1, '2026-08-28 10:00:00', '2026-08-28 10:00:00'),
('SO2026082102', 2, 74400.00, '2026-08-21', '2026-08-22', 'APPROVED', '虚拟演示数据-2026-08', 1, '2026-08-28 10:05:00', '2026-08-28 10:05:00'),
('SO2026082403', 3, 52200.00, '2026-08-24', '2026-08-26', 'PENDING_SHIP', '虚拟演示数据-2026-08', 1, '2026-08-28 10:10:00', '2026-08-28 10:10:00'),
('SO2026082804', 4, 61200.00, '2026-08-28', '2026-08-28', 'COMPLETED', '虚拟演示数据-2026-08', 1, '2026-08-28 10:15:00', '2026-08-28 10:15:00');

INSERT INTO sales_order_item(order_id, item_id, product_name_snapshot, sku_snapshot, model_code_snapshot, series_name_snapshot, material_snapshot, color_snapshot, specification_snapshot, image_url_snapshot, quantity, unit_price, discount, amount, created_at, updated_at)
SELECT order_data.id, item.id, item.product_name, item.sku, item.model_code, item.series_name, item.material, item.color, item.specification, item.image_url,
  seed.quantity, seed.unit_price, 100.00, seed.quantity * seed.unit_price, '2026-08-28 10:20:00', '2026-08-28 10:20:00'
FROM (
  SELECT 'SO2026081801' AS order_no, 1 AS item_id, 20 AS quantity, 2940.00 AS unit_price
  UNION ALL SELECT 'SO2026082102', 2, 32, 2325.00
  UNION ALL SELECT 'SO2026082403', 3, 20, 2610.00
  UNION ALL SELECT 'SO2026082804', 1, 24, 2550.00
) seed
JOIN sales_order order_data ON order_data.order_no = seed.order_no
JOIN inventory_item item ON item.id = seed.item_id;

INSERT INTO purchase_order(order_no, supplier_id, total_amount, order_date, expected_arrival_date, status, remark, created_by, created_at, updated_at) VALUES
('PO2026081901', 1, 36800.00, '2026-08-19', '2026-08-20', 'PENDING_RECEIVE', '虚拟演示数据-2026-08', 1, '2026-08-28 10:25:00', '2026-08-28 10:25:00'),
('PO2026082202', 2, 52400.00, '2026-08-22', '2026-08-24', 'APPROVED', '虚拟演示数据-2026-08', 1, '2026-08-28 10:30:00', '2026-08-28 10:30:00'),
('PO2026082603', 3, 41750.00, '2026-08-26', '2026-08-28', 'PENDING_REVIEW', '虚拟演示数据-2026-08', 1, '2026-08-28 10:35:00', '2026-08-28 10:35:00');

INSERT INTO production_order(order_no, product_name, planned_quantity, planned_start_date, planned_end_date, status, remark, created_by, created_at, updated_at) VALUES
('MO2026082001', '标准控制柜', 300, '2026-08-20', '2026-08-24', 'PENDING', '虚拟演示数据-2026-08', 1, '2026-08-28 10:40:00', '2026-08-28 10:40:00'),
('MO2026082302', '循环泵组', 160, '2026-08-23', '2026-08-28', 'IN_PROGRESS', '虚拟演示数据-2026-08', 1, '2026-08-28 10:45:00', '2026-08-28 10:45:00'),
('MO2026082703', '输送模块', 100, '2026-08-27', '2026-08-28', 'COMPLETED', '虚拟演示数据-2026-08', 1, '2026-08-28 10:50:00', '2026-08-28 10:50:00');

INSERT INTO receivable(bill_no, customer_id, receivable_amount, received_amount, outstanding_amount, due_date, status, created_at, updated_at) VALUES
('AR2026082501', 1, 58800.00, 12000.00, 46800.00, '2026-08-28', 'PARTIAL', '2026-08-28 10:55:00', '2026-08-28 10:55:00'),
('AR2026082802', 4, 61200.00, 0.00, 61200.00, '2026-08-28', 'UNPAID', '2026-08-28 11:00:00', '2026-08-28 11:00:00');

COMMIT;

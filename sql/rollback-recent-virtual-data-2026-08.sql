-- Rolls back only the virtual records from recent-virtual-data-2026-08.sql.
START TRANSACTION;

DELETE line_item
FROM sales_order_item line_item
JOIN sales_order orders ON orders.id = line_item.order_id
WHERE orders.order_no IN ('SO2026081801', 'SO2026082102', 'SO2026082403', 'SO2026082804');

DELETE FROM sales_order WHERE order_no IN ('SO2026081801', 'SO2026082102', 'SO2026082403', 'SO2026082804');
DELETE FROM purchase_order WHERE order_no IN ('PO2026081901', 'PO2026082202', 'PO2026082603');
DELETE FROM production_order WHERE order_no IN ('MO2026082001', 'MO2026082302', 'MO2026082703');
DELETE FROM receivable WHERE bill_no IN ('AR2026082501', 'AR2026082802');

COMMIT;

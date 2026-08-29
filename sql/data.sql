SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

USE erp;
INSERT IGNORE INTO sys_department(id,dept_name,created_at,updated_at) VALUES (1,'管理部',NOW(),NOW()),(2,'销售部',NOW(),NOW()),(3,'采购部',NOW(),NOW()),(4,'仓储部',NOW(),NOW()),(5,'生产部',NOW(),NOW()),(6,'财务部',NOW(),NOW());
INSERT IGNORE INTO customer(id,customer_code,customer_name,customer_type,contact_name,phone,status,address,remark,created_at,updated_at) VALUES
(1,'C0001','北京科技有限公司','科技企业','张三','13800001001','ACTIVE','北京市海淀区','重点客户',NOW(),NOW()),(2,'C0002','上海贸易有限公司','贸易企业','李四','13800001002','ACTIVE','上海市浦东新区','',NOW(),NOW()),(3,'C0003','广州电子有限公司','制造企业','王五','13800001003','ACTIVE','广州市天河区','',NOW(),NOW()),(4,'C0004','深圳创新科技有限公司','科技企业','赵六','13800001004','ACTIVE','深圳市南山区','',NOW(),NOW()),(5,'C0005','杭州软件有限公司','科技企业','孙七','13800001005','ACTIVE','杭州市滨江区','',NOW(),NOW());
INSERT IGNORE INTO supplier(id,supplier_code,supplier_name,supplier_type,contact_name,phone,status,address,remark,created_at,updated_at) VALUES
(1,'S0001','广州恒源贸易有限公司','原材料供应商','陈伟','13600002001','ACTIVE','广州市白云区','',NOW(),NOW()),(2,'S0002','深圳协创物料有限公司','设备供应商','林晓','13600002002','ACTIVE','深圳市宝安区','',NOW(),NOW()),(3,'S0003','上海华信贸易有限公司','原材料供应商','周宁','13600002003','ACTIVE','上海市松江区','',NOW(),NOW()),(4,'S0004','北京金象有限公司','服务供应商','吴凡','13600002004','ACTIVE','北京市朝阳区','',NOW(),NOW()),(5,'S0005','杭州新材料有限公司','原材料供应商','郑敏','13600002005','ACTIVE','杭州市萧山区','',NOW(),NOW());
INSERT IGNORE INTO inventory_item(id,sku,product_name,item_type,category,model_code,series_name,material,color,image_url,row_version,specification,unit,unit_cost,quantity,available_quantity,warning_threshold,status,created_at,updated_at) VALUES
(1,'FG-CABINET-001','标准控制柜','FINISHED_GOOD','电气设备','CAB-01','标准设备系列','冷轧钢板','工业灰',NULL,0,'800 x 600 x 1800 mm','台',2680.00,45,40,5,'NORMAL',NOW(),NOW()),
(2,'FG-PUMP-001','循环泵组','FINISHED_GOOD','流体设备','PUMP-01','泵组系列','铸铁','深灰',NULL,0,'额定流量 50 m3/h','套',1860.00,68,65,8,'NORMAL',NOW(),NOW()),
(3,'FG-MODULE-001','输送模块','FINISHED_GOOD','输送设备','MODULE-01','模块化设备系列','碳钢','设备蓝',NULL,0,'2000 x 800 mm','套',2380.00,25,20,5,'NORMAL',NOW(),NOW()),
(4,'RM-STEEL-001','冷轧钢板','RAW_MATERIAL','金属材料',NULL,NULL,'SPCC',NULL,NULL,0,'2000 x 1000 x 2 mm','张',320.00,120,115,20,'NORMAL',NOW(),NOW()),
(5,'CP-MOTOR-001','三相电机','COMPONENT','动力部件',NULL,NULL,'铸铁',NULL,NULL,0,'7.5 kW','台',480.00,80,76,15,'NORMAL',NOW(),NOW()),
(6,'CP-BEARING-001','深沟球轴承','COMPONENT','传动部件',NULL,NULL,'轴承钢',NULL,NULL,0,'6205-2RS','套',48.00,160,150,30,'NORMAL',NOW(),NOW()),
(7,'CS-CABLE-001','阻燃控制线','CONSUMABLE','电气辅料',NULL,NULL,'铜芯 PVC',NULL,NULL,0,'KVVR 10x1.5','米',12.00,500,460,80,'NORMAL',NOW(),NOW()),
(8,'CS-COATING-001','防护涂层','CONSUMABLE','表面处理',NULL,NULL,'环氧树脂',NULL,NULL,0,'20 kg/桶','桶',360.00,40,36,8,'NORMAL',NOW(),NOW()),
(9,'PK-CASE-001','加固包装箱','PACKAGING','包装材料',NULL,NULL,'复合板',NULL,NULL,0,'1200 x 900 x 1100 mm','只',220.00,35,30,10,'NORMAL',NOW(),NOW());
INSERT IGNORE INTO sales_order(id,order_no,customer_id,total_amount,order_date,delivery_date,status,remark,created_by,created_at,updated_at) VALUES
(1,'SO2024060001',1,23456.00,'2024-06-01','2024-06-15','PENDING_REVIEW','',1,NOW(),NOW()),(2,'SO2024060002',2,45678.00,'2024-06-02','2024-06-20','PENDING_SHIP','',1,NOW(),NOW()),(3,'SO2024060003',3,12345.00,'2024-06-03','2024-06-18','SHIPPED','',1,NOW(),NOW()),(4,'SO2024060004',4,67890.00,'2024-06-04','2024-06-10','COMPLETED','',1,NOW(),NOW()),(5,'SO2024060005',5,34567.00,'2024-06-05','2024-06-12','APPROVED','',1,NOW(),NOW());
INSERT IGNORE INTO sales_order_item(order_id,item_id,product_name_snapshot,sku_snapshot,model_code_snapshot,series_name_snapshot,material_snapshot,color_snapshot,specification_snapshot,image_url_snapshot,quantity,unit_price,discount,amount,created_at,updated_at)
SELECT seed.order_id,seed.item_id,item.product_name,item.sku,item.model_code,item.series_name,item.material,item.color,item.specification,item.image_url,seed.quantity,seed.unit_price,seed.discount,seed.amount,so.created_at,so.updated_at
FROM (
  SELECT 1 AS order_id,1 AS item_id,20 AS quantity,680 AS unit_price,100 AS discount,13600 AS amount
  UNION ALL SELECT 1,3,10,985.6,100,9856
  UNION ALL SELECT 2,2,30,1200,100,36000
  UNION ALL SELECT 2,5,12,806.5,100,9678
  UNION ALL SELECT 3,4,2,6172.5,100,12345
  UNION ALL SELECT 4,1,50,800,100,40000
  UNION ALL SELECT 4,2,20,1394.5,100,27890
) seed
JOIN sales_order so ON so.id=seed.order_id
JOIN inventory_item item ON item.id=seed.item_id;
INSERT IGNORE INTO purchase_order(id,order_no,supplier_id,total_amount,order_date,expected_arrival_date,status,remark,created_by,created_at,updated_at) VALUES (1,'PO2024060001',1,34567.00,'2024-06-01','2024-06-10','PENDING_REVIEW','',1,NOW(),NOW()),(2,'PO2024060002',2,56789.00,'2024-06-02','2024-06-12','PENDING_RECEIVE','',1,NOW(),NOW()),(3,'PO2024060003',3,23456.00,'2024-06-03','2024-06-08','RECEIVED','',1,NOW(),NOW());
INSERT IGNORE INTO production_order(id,order_no,product_name,planned_quantity,planned_start_date,planned_end_date,status,remark,created_by,created_at,updated_at) VALUES (1,'MO2024060001','产品A',1000,'2024-06-01','2024-06-10','PENDING','',1,NOW(),NOW()),(2,'MO2024060002','产品B',2000,'2024-06-01','2024-06-12','IN_PROGRESS','',1,NOW(),NOW()),(3,'MO2024060003','产品C',1500,'2024-05-31','2024-06-10','COMPLETED','',1,NOW(),NOW());
INSERT IGNORE INTO receivable(id,bill_no,customer_id,receivable_amount,received_amount,outstanding_amount,due_date,status,created_at,updated_at) VALUES (1,'AR2024060001',1,23456,0,23456,'2024-06-20','UNPAID',NOW(),NOW()),(2,'AR2024060002',2,45678,22000,23678,'2024-06-25','PARTIAL',NOW(),NOW()),(3,'AR2024060003',3,12345,12345,0,'2024-06-18','PAID',NOW(),NOW());
-- BCrypt for development password 123456; production must force a password change on first login.
INSERT IGNORE INTO sys_user(id,username,real_name,phone,password_hash,dept_id,status,last_login_at,created_at,updated_at) VALUES (1,'admin','张管理员','13800000000','$2a$10$ffxHFo9LVm67jFL..kcV0.Cs.kTjSE3699lNgzJQ0f4GO9.9RBpn6',1,'ACTIVE',NULL,NOW(),NOW());
INSERT IGNORE INTO sys_user_role(user_id,role_id) SELECT 1,id FROM sys_role WHERE role_code='SUPER_ADMIN';

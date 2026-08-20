INSERT INTO sys_department VALUES(1,'管理部',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),(2,'销售部',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),(3,'仓储部',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO sys_user VALUES
(1,'admin','张管理员','13800000000','$2a$10$ffxHFo9LVm67jFL..kcV0.Cs.kTjSE3699lNgzJQ0f4GO9.9RBpn6',1,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
(2,'report_viewer','报表查看员','13800000001','$2a$10$ffxHFo9LVm67jFL..kcV0.Cs.kTjSE3699lNgzJQ0f4GO9.9RBpn6',2,'ACTIVE',NULL,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO sys_role VALUES
(1,'SUPER_ADMIN','系统管理员','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
(2,'REPORT_VIEWER','报表查看员','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO sys_permission(id,permission_code,permission_name,created_at) VALUES
(1,'sales:order:list','销售查看',CURRENT_TIMESTAMP),(2,'sales:order:create','销售新增',CURRENT_TIMESTAMP),(3,'sales:order:update','销售编辑',CURRENT_TIMESTAMP),(4,'sales:order:delete','销售删除',CURRENT_TIMESTAMP),(5,'sales:order:approve','销售审核',CURRENT_TIMESTAMP),(6,'sales:order:ship','销售发货',CURRENT_TIMESTAMP),
(7,'purchase:order:list','采购查看',CURRENT_TIMESTAMP),(8,'purchase:order:create','采购新增',CURRENT_TIMESTAMP),(9,'purchase:order:update','采购编辑',CURRENT_TIMESTAMP),(10,'purchase:order:delete','采购删除',CURRENT_TIMESTAMP),(11,'purchase:order:approve','采购审核',CURRENT_TIMESTAMP),(12,'purchase:order:receive','采购收货',CURRENT_TIMESTAMP),
(13,'inventory:item:list','库存查看',CURRENT_TIMESTAMP),(14,'inventory:stock:in','入库',CURRENT_TIMESTAMP),(15,'inventory:stock:out','出库',CURRENT_TIMESTAMP),(16,'production:order:list','生产查看',CURRENT_TIMESTAMP),(17,'production:order:create','生产新增',CURRENT_TIMESTAMP),(18,'production:order:update','生产编辑',CURRENT_TIMESTAMP),(19,'production:order:delete','生产删除',CURRENT_TIMESTAMP),
(20,'finance:receivable:list','应收查看',CURRENT_TIMESTAMP),(21,'finance:receivable:receive','收款',CURRENT_TIMESTAMP),(22,'reports:sales:view','报表',CURRENT_TIMESTAMP),(23,'customer:list','客户查看',CURRENT_TIMESTAMP),(24,'customer:create','客户新增',CURRENT_TIMESTAMP),(25,'customer:update','客户编辑',CURRENT_TIMESTAMP),(26,'customer:delete','客户删除',CURRENT_TIMESTAMP),(27,'supplier:list','供应商查看',CURRENT_TIMESTAMP),(28,'supplier:create','供应商新增',CURRENT_TIMESTAMP),(29,'supplier:update','供应商编辑',CURRENT_TIMESTAMP),(30,'supplier:delete','供应商删除',CURRENT_TIMESTAMP),(31,'system:user:list','用户查看',CURRENT_TIMESTAMP),(32,'system:user:create','用户新增',CURRENT_TIMESTAMP),(33,'system:user:update','用户编辑',CURRENT_TIMESTAMP),(34,'system:user:delete','用户删除',CURRENT_TIMESTAMP),(35,'system:user:reset-password','密码重置',CURRENT_TIMESTAMP);
INSERT INTO sys_user_role VALUES(1,1),(2,2);
INSERT INTO sys_role_permission SELECT 1,id FROM sys_permission;
INSERT INTO sys_role_permission VALUES(2,22);
INSERT INTO customer VALUES(1,'C0001','北京科技有限公司','科技企业','张三','13800001001','ACTIVE','北京','',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),(2,'C0002','上海贸易有限公司','贸易企业','李四','13800001002','ACTIVE','上海','',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO supplier VALUES(1,'S0001','广州恒源贸易有限公司','原材料供应商','王五','13600002001','ACTIVE','广州','',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO inventory_item VALUES(1,'P1001','电子元器件A','电子产品','A-01','个',120,45,40,45,'WARNING',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),(2,'P1002','机械零部件B','机械设备','B-02','个',260,68,65,20,'NORMAL',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO sales_order VALUES(1,'SO2024060001',1,23456,'2024-06-01','2024-06-15','PENDING_REVIEW','',1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),(2,'SO2024060002',2,45678,'2024-06-02','2024-06-20','PENDING_SHIP','',1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO sales_order_item VALUES(1,1,1,20,680,100,13600),(2,2,2,30,1200,100,36000);
INSERT INTO purchase_order VALUES(1,'PO2024060001',1,34567,'2024-06-01','2024-06-10','PENDING_REVIEW','',1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO production_order VALUES(1,'MO2024060001','产品A',1000,'2024-06-01','2024-06-10','PENDING','',1,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
INSERT INTO receivable VALUES(1,'AR2024060001',1,23456,0,23456,DATEADD('DAY',10,CURRENT_DATE),'UNPAID',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

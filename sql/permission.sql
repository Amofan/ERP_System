SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

USE erp;
INSERT IGNORE INTO sys_role(role_code,role_name,status,created_at,updated_at) VALUES
('SUPER_ADMIN','系统管理员','ACTIVE',NOW(),NOW()),('SALES_MANAGER','销售经理','ACTIVE',NOW(),NOW()),('PURCHASE_MANAGER','采购经理','ACTIVE',NOW(),NOW()),('WAREHOUSE_MANAGER','仓库主管','ACTIVE',NOW(),NOW()),('PRODUCTION_MANAGER','生产主管','ACTIVE',NOW(),NOW()),('FINANCE_MANAGER','财务主管','ACTIVE',NOW(),NOW()),('REPORT_VIEWER','报表查看员','ACTIVE',NOW(),NOW());
INSERT IGNORE INTO sys_permission(permission_code,permission_name,created_at) VALUES
('sales:order:list','销售订单查看',NOW()),('sales:order:create','销售订单新增',NOW()),('sales:order:update','销售订单编辑',NOW()),('sales:order:delete','销售订单删除',NOW()),('sales:order:approve','销售订单审核',NOW()),('sales:order:ship','销售订单发货',NOW()),
('purchase:order:list','采购订单查看',NOW()),('purchase:order:create','采购订单新增',NOW()),('purchase:order:update','采购订单编辑',NOW()),('purchase:order:delete','采购订单删除',NOW()),('purchase:order:approve','采购订单审核',NOW()),('purchase:order:receive','采购订单收货',NOW()),
('inventory:item:list','库存查看',NOW()),('inventory:item:create','产品物料新增',NOW()),('inventory:item:update','产品物料编辑',NOW()),('inventory:stock:in','库存入库',NOW()),('inventory:stock:out','库存出库',NOW()),
('bom:list','BOM 查看',NOW()),('bom:create','BOM 新增',NOW()),('bom:update','BOM 编辑',NOW()),('bom:activate','BOM 启用',NOW()),('bom:archive','BOM 归档',NOW()),
('production:order:list','生产订单查看',NOW()),('production:order:create','生产订单新增',NOW()),('production:order:update','生产订单编辑',NOW()),('production:order:delete','生产订单删除',NOW()),
('finance:receivable:list','应收账款查看',NOW()),('finance:receivable:receive','收款登记',NOW()),('reports:sales:view','销售报表查看',NOW()),
('customer:list','客户查看',NOW()),('customer:create','客户新增',NOW()),('customer:update','客户编辑',NOW()),('customer:delete','客户删除',NOW()),
('supplier:list','供应商查看',NOW()),('supplier:create','供应商新增',NOW()),('supplier:update','供应商编辑',NOW()),('supplier:delete','供应商删除',NOW()),
('system:user:list','用户查看',NOW()),('system:user:create','用户新增',NOW()),('system:user:update','用户编辑',NOW()),('system:user:delete','用户删除',NOW()),('system:user:reset-password','重置用户密码',NOW());
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE r.role_code='SUPER_ADMIN';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'sales:%' WHERE r.role_code='SALES_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'purchase:%' WHERE r.role_code='PURCHASE_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'inventory:%' WHERE r.role_code='WAREHOUSE_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'production:%' WHERE r.role_code='PRODUCTION_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'bom:%' WHERE r.role_code='PRODUCTION_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code LIKE 'finance:%' OR p.permission_code='reports:sales:view' WHERE r.role_code='FINANCE_MANAGER';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.permission_code='reports:sales:view' WHERE r.role_code='REPORT_VIEWER';

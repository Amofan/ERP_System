-- Backfill BOM permissions for databases initialized before the product/BOM module.
INSERT IGNORE INTO sys_permission (permission_code, permission_name, created_at) VALUES
('bom:list', 'BOM 查看', NOW()),
('bom:create', 'BOM 新增', NOW()),
('bom:update', 'BOM 编辑', NOW()),
('bom:activate', 'BOM 启用', NOW()),
('bom:archive', 'BOM 归档', NOW());

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code LIKE 'bom:%'
WHERE role.role_code = 'SUPER_ADMIN';

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code LIKE 'bom:%'
WHERE role.role_code = 'PRODUCTION_MANAGER';

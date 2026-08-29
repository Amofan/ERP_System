# 通用产品/BOM迁移历史决策

## 查询目标

- 目标环境：本机 Docker Compose 开发 MySQL（当前未运行）
- 脱敏 JDBC URL：`jdbc:mysql://localhost:3306/erp?...`
- 数据库名：`erp`
- 查询账号：Compose 开发账号（仓库未配置专用只读账号；本次只执行获批的 SELECT）
- 查询时间：2026-08-20（Asia/Shanghai）

## 当前门禁状态

- 迁移分支：`V3_NOT_APPLIED`
- 查询结果：0 行；目标库不存在成功或失败的 Flyway V3 历史记录。
- 决策依据：V3 未在该持久开发库执行，可直接将现有 V3 文件改为通用产品/BOM迁移；不得额外创建用于已执行 V3 的兼容迁移。
- 风险说明：启动 Compose MySQL 会挂载现有命名卷 `mysql_data_utf8`；若该卷不存在，MySQL 会按当前初始化脚本创建新开发库。
- 查询限制：批准后仅查询 Flyway 版本 3 历史，不执行 migration、repair、DDL、DML、数据修复、部署或远程操作。

## 已批准查询

```sql
SELECT version, description, script, checksum, success
FROM flyway_schema_history
WHERE version = '3';
```

## 未执行操作

- 除启动 Docker Desktop 与 Compose `mysql` 服务外，未启动其他 Compose 服务。
- 除上述 SELECT 外，未执行其他数据库语句。
- 未执行 migration、repair、DDL、DML、数据修复或备份恢复。
- 未修改任何持久数据库数据或结构。

## 决策记录

实施路径固定为修改尚未应用的 V3；后续代码与测试不得假设目标库已经存在旧行业表。

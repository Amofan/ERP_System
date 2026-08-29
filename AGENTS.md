# ERP 项目约束

## Docker Desktop 与 Docker Compose 授权

- 用户已明确授权：在 `E:\0_all_private_project\erp-houtai-management-system` 项目内，智能执行器可自行启动 Docker Desktop，并按任务需要使用 Docker Compose，无需为这些常规本地环境操作再次请求确认。
- 允许的常规操作包括：`docker version`、`docker context`、`docker compose config`、`ps`、`images`、`logs`、`exec`、`build`、`up -d`、`stop`、`start`、`restart`、不带 `-v` 的 `down`，以及依赖当前 Compose 服务的本地验收命令。
- `npm run test:e2e:compose` 已获本项目授权。该测试会登录持久 Compose 系统，允许其更新测试管理员的 `last_login_at`、`updated_at` 并写入一条 `auth.login` 审计记录；不得借此执行业务创建、修改、删除或迁移操作。
- 每次改变 Compose 服务状态前后，记录 `docker compose ps`；构建、启动或停止失败时先读取相关日志并定位原因，再作最小修复。

## 保留的高风险门禁

- 仍须在操作前展示影响、回滚方案并获得本轮单独明确确认：`docker compose down -v`、任何 volume 删除或重建、`docker system prune`、持久 MySQL 的 DDL/migration、手工或批量 DML、备份恢复、以及远程部署。
- `AtomicUpdateMySqlRegressionTest` 虽然会回滚，也会对持久 MySQL 发起测试写入；运行前仍须获得本轮明确确认，并且不得输出 `MYSQL_TEST_*` 环境变量值。
- 不将 Docker Desktop 或 Compose 的本地授权扩展到其他项目、远程环境或生产环境。

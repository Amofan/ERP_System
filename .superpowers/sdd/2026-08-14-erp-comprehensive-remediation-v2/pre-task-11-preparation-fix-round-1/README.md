# ERP 管理系统

根据仓库内 10 页 ERP 高保真原型与架构文档实现的企业级进销存、生产、财务和主数据管理系统。前端默认使用本地 Mock 适配器，可在不启动后端时完整体验；将 `VITE_USE_MOCK=false` 后，同一套页面组件连接 Spring Boot API。

## 技术栈

- 前端：Vue 3、Vite、TypeScript、Pinia、Vue Router、Element Plus、ECharts、Axios
- 后端：Java 17、Spring Boot 3.5、Spring Security、JWT、MyBatis-Plus、MySQL 8、Redis
- 文档与导出：Springdoc OpenAPI / Swagger UI、Apache POI
- 验证：Vitest、Playwright、JUnit 5、MockMvc、H2

## 项目结构

```text
erp-web/       Vue 前端、Mock Adapter、单元与 Playwright 测试
erp-server/    Spring Boot API、JWT/RBAC、业务服务、集成测试
sql/           MySQL schema、权限与业务初始化数据
docker-compose.yml
```

## 环境要求

- Node.js 22+ 与 npm 10+
- JDK 17+ 与 Maven 3.9+
- 真实 API 模式：MySQL 8.4、Redis 7.4，或 Docker Compose

## 前端启动

默认 Mock 模式，无需数据库：

```powershell
cd erp-web
npm install
npm run dev
```

访问 `http://localhost:5173`，默认账号 `admin`，默认密码 `123456`。Mock 数据只存在于浏览器运行期，刷新开发服务器会恢复初始化数据。

连接真实后端：

```powershell
$env:VITE_USE_MOCK='false'
npm run dev
```

## 数据库初始化

MySQL 空库依次执行：

```text
sql/schema.sql
sql/permission.sql
sql/data.sql
```

脚本创建 `erp` 数据库、业务表、索引、RBAC 与原型业务数据。默认开发密码仅用于本地环境；后端默认通过 `FORCE_INITIAL_PASSWORD_CHANGE=true` 强制初始密码账号先改密，Compose 演示环境显式关闭该门禁以便直接验收。生产环境必须替换所有密码和 JWT Secret，并保持首次改密门禁开启。

## 后端启动

先启动 MySQL 与 Redis，然后设置本地环境变量：

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='erp'
$env:DB_PASSWORD='your-local-password'
$env:JWT_SECRET='at-least-32-random-bytes-for-local-development'
cd erp-server
mvn spring-boot:run
```

API 根地址：`http://localhost:8080/api`  
Swagger UI：`http://localhost:8080/swagger-ui.html`  
健康检查：`http://localhost:8080/actuator/health`

## 权限说明

后端使用 `User -> Role -> Permission` RBAC。JWT 包含角色和权限声明；业务接口通过 `@PreAuthorize` 校验。初始化角色包括系统管理员、销售、采购、仓库、生产、财务与报表查看员，前端按钮可通过同名权限码控制。

## 业务能力

- Dashboard：6 个 KPI、销售趋势、产品占比、待办、最新订单和库存预警
- 销售：分页查询、CRUD、审核、发货、导出
- 采购：分页查询、CRUD、审核、收货、导出
- 库存：查询、预警、事务性入库/出库、库存流水、导出
- 生产：创建、编辑、下达、开工、暂停、完成
- 财务：应收统计、逾期刷新、登记收款、导出
- 报表：销售汇总、趋势、分类、客户排行、明细和导出
- 客户/供应商：CRUD、启用/停用、导出
- 用户：CRUD、角色分配、启用/停用、重置密码、导出
- 横向能力：统一响应与异常、JWT/RBAC、Redis 缓存、操作审计、Swagger

## 验证命令

```powershell
cd erp-web
npm test
npm run build
npm run test:e2e
npm run test:e2e:real

cd ../erp-server
mvn test
```

`npm run test:e2e` 使用 Mock Adapter，验证 10 个路由、销售查询、Drawer 校验，并为 10 个页面生成 1600x900 与 390x844 视觉矩阵截图；Dashboard 额外生成 1920x1080 截图。`npm run test:e2e:real` 会自动启动使用 H2 内存库的 Spring Boot 测试实例和真实 API 前端，验证登录、10 个路由、销售订单持久化、报表筛选与 Excel 下载、RBAC 和浏览器错误监控，不依赖本机 MySQL/Redis。

## Docker Compose

`.env.example` 仅为变量清单。填入本地安全值后可使用；Compose 默认仅绑定 `127.0.0.1`，不会把数据库、Redis 或应用端口暴露到局域网：

```powershell
Copy-Item .env.example .env
docker compose up --build
```

该命令会创建持久化 MySQL/Redis 卷并执行数据库初始化，属于有状态操作；执行前确认本地卷和端口不会影响已有环境。前端地址为 `http://localhost:5173`。

## 生产部署

- 替换数据库密码、JWT Secret，限制 CORS 域名，不使用默认管理员密码。
- 将 MySQL/Redis 放在私有网络并启用备份、TLS/认证与监控。
- 在网关终止 HTTPS，限制 Swagger 与健康检查的外网访问。
- 审核并按岗位分配 RBAC 权限，定期归档 `sys_audit_log`。

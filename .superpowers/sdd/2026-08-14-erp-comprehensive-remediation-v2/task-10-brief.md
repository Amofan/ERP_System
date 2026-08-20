### Task 10: 将统一状态 enum 扩展到主数据并加固审计记录

**Files:**
- Modify: `erp-server/src/main/java/com/example/erp/customer/dto/CustomerRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/dto/SupplierRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/dto/SysUserRequest.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/service/impl/CustomerServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/service/impl/SupplierServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/service/impl/SysUserServiceImpl.java`
- Modify: `erp-server/src/main/java/com/example/erp/customer/controller/CustomerController.java`
- Modify: `erp-server/src/main/java/com/example/erp/supplier/controller/SupplierController.java`
- Modify: `erp-server/src/main/java/com/example/erp/system/controller/SysUserController.java`
- Modify: `erp-server/src/main/java/com/example/erp/sales/controller/SalesOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/purchase/controller/PurchaseOrderController.java`
- Modify: `erp-server/src/main/java/com/example/erp/production/controller/ProductionOrderController.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditAction.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditTargetResolver.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditContext.java`
- Create: `erp-server/src/main/java/com/example/erp/audit/AuditLogWriter.java`
- Modify: `erp-server/src/main/java/com/example/erp/audit/AuditLogFilter.java`
- Modify: `erp-server/src/main/java/com/example/erp/config/SecurityConfig.java`
- Modify: `erp-server/src/main/java/com/example/erp/common/GlobalExceptionHandler.java`
- Create: `erp-server/src/test/java/com/example/erp/audit/AuditAndStatusIntegrationTest.java`

**Audit action codes:**

```text
sales.create sales.update sales.delete sales.approve sales.ship
purchase.create purchase.update purchase.delete purchase.approve purchase.receive
inventory.stock_in inventory.stock_out
production.create production.update production.delete production.release
production.start production.pause production.complete
finance.receive
customer.create customer.update customer.delete customer.status_change
supplier.create supplier.update supplier.delete supplier.status_change
user.create user.update user.delete user.status_change user.role_change user.password_reset
auth.login auth.change_password
```

`ActiveStatus` 是 enum：

```java
public enum ActiveStatus { ACTIVE, DISABLED }
```

DTO 中 status 允许省略并由 Service 默认成 `ACTIVE`；提供值时 Jackson 只接受两个 enum 名称。Service 持久化使用 `status.name()`。

客户、供应商、用户手机号 DTO 使用与前端一致的正则：大陆手机号 `^1[3-9]\d{9}$` 或座机 `^0\d{2,3}-?\d{7,8}$`。`GlobalExceptionHandler` 将无效 enum 的 `HttpMessageNotReadableException` 归一为 HTTP 400，并给出允许值，不落入 500 fallback。

- [ ] **Step 1: 写非法状态失败测试**

客户、供应商、用户的 create/update 请求分别提交 `UNKNOWN`，断言 HTTP 400、中文错误、数据库记录未改变；enable/disable 路由继续使用服务端固定 enum，不接收任意状态请求体。

- [ ] **Step 2: 写审计失败测试**

覆盖成功更新 target ID、创建后 target ID、校验失败 400、权限失败 403、登录失败 401；断言 action 稳定、detail 有状态码且不含密码、Authorization、JWT。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=AuditAndStatusIntegrationTest test
```

Expected: FAIL，当前状态是任意字符串，audit target_id 为空且 action 为原始 HTTP 文本。

- [ ] **Step 4: 实现类型化状态**

`CustomerRequest`、`SupplierRequest` 和 `SysUserRequest` 统一使用 Task 4 创建的 `ActiveStatus`；Service 只持久化 `status.name()`。JSON 错误必须指明允许值 `ACTIVE, DISABLED`。

- [ ] **Step 5: 将 Audit filter 改为 try/catch/finally 记录**

保存原始异常并继续抛出，不吞掉业务错误；审计写入失败只记录脱敏 warn，不阻断原请求。

- [ ] **Step 6: 实现显式路由表和 target 解析**

`AuditTargetResolver` 用 HTTP method + PathPattern 映射 action；路径中的数字 ID 写入 target_id。`AuditContext` 提供 `setTargetId(Long)`、`getTargetId()`、`clear()`；销售、采购、生产、客户、供应商、用户的 create Controller 在 Service 返回后调用 `setTargetId(created.id())`，库存 stock-in/stock-out Controller 使用返回商品的 ID，filter 的 finally 中读取并清理，禁止 ThreadLocal 泄漏到下一请求。全计划只使用 `AuditContext`，不再并存 request attribute 方案。

- [ ] **Step 7: 固定过滤器顺序和独立写入事务**

在 `SecurityConfig` 明确审计过滤器相对于 JWT/认证过滤器的顺序，使登录失败、JWT 认证失败、403、校验异常和业务异常都进入审计出口。`AuditLogWriter` 使用 `REQUIRES_NEW`，审计失败不得回滚原业务事务，也不得覆盖原响应状态。

`AuditLogFilter` 只通过 Spring Security filter chain 注册；为同一个 bean 增加 disabled 的 `FilterRegistrationBean`，避免 Servlet 容器自动注册后又在 Security chain 中执行第二次。测试断言每个请求最多新增一条审计记录。

- [ ] **Step 8: 实现结构化脱敏策略**

审计 detail 只保存状态码、异常类别、业务错误码和不含请求体的摘要；禁止存储 password、Authorization、Cookie、token、完整 SQL。

- [ ] **Step 9: 验证状态和审计**

```powershell
cd erp-server
mvn -Dtest=AuditAndStatusIntegrationTest test
```

Expected: PASS；成功和失败写操作均可追踪，敏感信息为零匹配。


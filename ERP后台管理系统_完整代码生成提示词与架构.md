# ERP 后台管理系统｜高保真前后端代码生成完整提示词与架构说明

> 本文档用于将参考 ERP 高保真原型图直接转化为一套可运行、可扩展、可维护的企业级 ERP 管理后台。
>
> 目标：根据参考原型图，生成 **10 个独立高保真页面 + 完整前端代码 + 完整后端接口代码 + 数据库设计 + 权限体系 + Mock/真实接口适配层**。
>
> 推荐技术栈：
>
> - 前端：Vue 3 + Vite + TypeScript + Pinia + Vue Router + Element Plus + ECharts + Axios
> - 后端：Java 17 + Spring Boot 3.x + Spring Web + Spring Validation + MyBatis-Plus + MySQL 8 + Redis + JWT
> - 文档：Swagger
> - 工具：Maven、ESLint、Prettier、Docker Compose
>
> 如果目标项目已有 RuoYi / Spring Boot / Vue 体系，可保持本文档的页面、接口、数据模型不变，只适配现有目录规范。

---

# 1. 总体产品定义

产品名称：**ERP 管理系统**

产品定位：

现代企业级 ERP / 进销存 / 生产 / 财务 / 客户供应商管理一体化后台。

核心用户：

- 系统管理员
- 销售人员
- 采购人员
- 仓库人员
- 生产人员
- 财务人员
- 企业管理层

核心设计原则：

1. 严格还原参考原型图的布局、信息密度和视觉层级。
2. 所有页面使用统一的 Sidebar、Header、表格、筛选栏、分页、Badge、Modal、Drawer、Form 规范。
3. 页面必须是真正可开发的 Web UI，而不是静态图片。
4. 所有按钮都必须具有真实交互逻辑。
5. 所有列表必须支持查询、重置、分页。
6. 所有编辑类功能必须支持表单校验。
7. 所有删除类功能必须二次确认。
8. 所有状态都使用统一的状态字典。
9. 所有接口必须考虑分页、权限、错误处理、日志和审计。
10. 前端先支持 Mock 数据，切换到真实后端时不修改页面组件，只修改 API Adapter。

---

# 2. 页面总览

原型图对应 10 个主要页面：

| 编号 | 一级菜单 | 页面 | 建议路由 |
|---|---|---|---|
| 1 | 首页 | 工作台 Dashboard | `/dashboard` |
| 2 | 销售管理 | 销售订单 | `/sales/orders` |
| 3 | 采购管理 | 采购订单 | `/purchase/orders` |
| 4 | 库存管理 | 库存列表 | `/inventory/list` |
| 5 | 生产管理 | 生产订单 | `/production/orders` |
| 6 | 财务管理 | 应收账款 | `/finance/receivables` |
| 7 | 报表中心 | 销售报表 | `/reports/sales` |
| 8 | 客户管理 | 客户列表 | `/customers` |
| 9 | 供应商管理 | 供应商列表 | `/suppliers` |
| 10 | 系统管理 | 用户管理 | `/system/users` |

一级菜单：

- 首页
- 销售管理
- 采购管理
- 库存管理
- 生产管理
- 财务管理
- 报表中心
- 客户管理
- 供应商管理
- 系统管理

---

# 3. 全局 UI 规范

## 3.1 布局

- Sidebar：208px
- Header：64px
- 内容区背景：`#F5F7FA`
- 页面内边距：20px
- 卡片间距：16px
- Card radius：8px
- 主要圆角：6~8px
- Header 与主内容之间存在明确层级，不做浮夸阴影

## 3.2 色彩

```text
Primary      #1677FF
Sidebar      #172B3D
Page BG      #F5F7FA
White        #FFFFFF
Text         #1F2937
Secondary    #667085
Muted        #98A2B3
Border       #E5E7EB
Success      #22C55E
Warning      #F59E0B
Danger       #EF4444
Purple       #7C5CFC
Teal         #21B890
```

## 3.3 字体

```text
PingFang SC
Microsoft YaHei
Inter
SF Pro Display
```

## 3.4 图标

优先使用 Element Plus Icons / Lucide 风格线性图标。

禁止使用：

- Emoji
- 3D 图标
- 插画图标
- 大面积渐变
- 玻璃拟态

---

# 4. 推荐前端目录结构

```text
src/
├─ api/
│  ├─ auth.ts
│  ├─ dashboard.ts
│  ├─ sales.ts
│  ├─ purchase.ts
│  ├─ inventory.ts
│  ├─ production.ts
│  ├─ finance.ts
│  ├─ reports.ts
│  ├─ customer.ts
│  ├─ supplier.ts
│  └─ systemUser.ts
│
├─ assets/
├─ components/
│  ├─ AppHeader.vue
│  ├─ AppSidebar.vue
│  ├─ PageContainer.vue
│  ├─ SearchToolbar.vue
│  ├─ StatusTag.vue
│  ├─ DataTable.vue
│  ├─ PaginationBar.vue
│  ├─ EmptyState.vue
│  ├─ ConfirmDialog.vue
│  └─ FormDrawer.vue
│
├─ layouts/
│  └─ DefaultLayout.vue
│
├─ router/
│  └─ index.ts
│
├─ stores/
│  ├─ app.ts
│  ├─ auth.ts
│  └─ user.ts
│
├─ types/
│  ├─ common.ts
│  ├─ dashboard.ts
│  ├─ sales.ts
│  ├─ purchase.ts
│  ├─ inventory.ts
│  ├─ production.ts
│  ├─ finance.ts
│  ├─ reports.ts
│  ├─ customer.ts
│  ├─ supplier.ts
│  └─ system.ts
│
├─ utils/
│  ├─ request.ts
│  ├─ auth.ts
│  ├─ format.ts
│  ├─ constants.ts
│  └─ permission.ts
│
├─ views/
│  ├─ dashboard/index.vue
│  ├─ sales/orders.vue
│  ├─ purchase/orders.vue
│  ├─ inventory/list.vue
│  ├─ production/orders.vue
│  ├─ finance/receivables.vue
│  ├─ reports/sales.vue
│  ├─ customers/index.vue
│  ├─ suppliers/index.vue
│  └─ system/users.vue
│
├─ App.vue
└─ main.ts
```

---

# 5. 全局布局代码生成要求

## 5.1 AppHeader

必须包含：

- 左侧汉堡折叠按钮
- 面包屑：`首页 / 工作台` 或当前页面层级
- 搜索
- 全屏
- 通知
- 红色通知 Badge `12`
- 用户头像
- 用户名 `张管理员`
- 用户下拉菜单

用户下拉菜单至少包含：

- 个人资料
- 修改密码
- 退出登录

## 5.2 AppSidebar

菜单按以下顺序严格生成：

```text
首页
销售管理
采购管理
库存管理
生产管理
财务管理
报表中心
客户管理
供应商管理
系统管理
```

当前激活菜单采用 `#1677FF`。

Sidebar 底部增加：

`收起菜单`

折叠后只显示图标，主内容自动扩展。

---

# 6. 页面 1：工作台 Dashboard

## 6.1 页面目的

让管理层打开系统后快速看到：

销售、采购、库存、应收应付、生产订单和待办事项。

## 6.2 页面结构

第一行：6 个 KPI Card。

```text
销售订单金额       ¥ 1,234,567    ↑ 12.5%
采购订单金额       ¥ 890,123      ↓ 3.2%
库存总价值         ¥ 2,345,678    ↑ 8.1%
应收账款           ¥ 456,789      ↑ 15.3%
应付账款           ¥ 321,456      ↓ 2.1%
生产订单数         156            ↓ 5.4%
```

第二行：

- 销售额趋势
- 销售额占比（按产品类别）
- 待办事项

第三行：

- 最新业务单据
- 库存预警

## 6.3 ECharts

销售趋势使用 LineChart。

分类销售额使用 DoughnutChart。

## 6.4 API

```http
GET /api/dashboard/summary
GET /api/dashboard/sales-trend?range=6m
GET /api/dashboard/product-sales-ratio
GET /api/dashboard/todo-list
GET /api/dashboard/recent-documents
GET /api/dashboard/inventory-alerts
```

## 6.5 Dashboard DTO

```java
public record DashboardSummary(
    BigDecimal salesOrderAmount,
    BigDecimal purchaseOrderAmount,
    BigDecimal inventoryValue,
    BigDecimal receivableAmount,
    BigDecimal payableAmount,
    Integer productionOrderCount,
    BigDecimal salesMoM,
    BigDecimal purchaseMoM,
    BigDecimal inventoryMoM,
    BigDecimal receivableMoM,
    BigDecimal payableMoM,
    BigDecimal productionMoM
) {}
```

---

# 7. 页面 2：销售管理 / 销售订单

## 7.1 页面结构

页面标题：

`销售订单`

筛选区：

- 订单编号
- 客户名称
- 订单状态
- 订单日期范围
- 查询
- 重置
- 新增
- 导出

## 7.2 表格字段

```text
订单编号
客户名称
订单金额
订单日期
交货日期
状态
操作
```

操作：

- 查看
- 编辑
- 删除

## 7.3 状态

```text
PENDING_REVIEW  待审核
APPROVED        已审核
PENDING_SHIP    待发货
SHIPPED         已发货
COMPLETED       已完成
CANCELLED       已取消
```

## 7.4 API

```http
GET    /api/sales/orders
GET    /api/sales/orders/{id}
POST   /api/sales/orders
PUT    /api/sales/orders/{id}
DELETE /api/sales/orders/{id}
POST   /api/sales/orders/{id}/approve
POST   /api/sales/orders/{id}/ship
```

## 7.5 Java Entity

```java
@TableName("sales_order")
public class SalesOrder {
    private Long id;
    private String orderNo;
    private Long customerId;
    private BigDecimal totalAmount;
    private LocalDate orderDate;
    private LocalDate deliveryDate;
    private String status;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

## 7.6 新增 / 编辑 Drawer

字段：

- 客户
- 订单日期
- 交货日期
- 商品明细
- 数量
- 单价
- 折扣
- 备注

底部：

`取消` `保存`

表单使用 Element Plus Form + Validation。

---

# 8. 页面 3：采购管理 / 采购订单

## 8.1 页面结构

筛选：

- 订单编号
- 供应商
- 订单状态
- 日期范围
- 查询
- 重置
- 新增
- 导出

表格：

```text
订单编号
供应商
采购金额
采购日期
预计到货日
状态
操作
```

## 8.2 API

```http
GET    /api/purchase/orders
GET    /api/purchase/orders/{id}
POST   /api/purchase/orders
PUT    /api/purchase/orders/{id}
DELETE /api/purchase/orders/{id}
POST   /api/purchase/orders/{id}/approve
POST   /api/purchase/orders/{id}/receive
```

## 8.3 Entity

```java
@TableName("purchase_order")
public class PurchaseOrder {
    private Long id;
    private String orderNo;
    private Long supplierId;
    private BigDecimal totalAmount;
    private LocalDate orderDate;
    private LocalDate expectedArrivalDate;
    private String status;
    private String remark;
}
```

---

# 9. 页面 4：库存管理 / 库存列表

## 9.1 页面结构

筛选区：

- 商品编号
- 商品名称
- 商品分类
- 库存状态
- 查询
- 重置

表格字段严格对应原型视觉：

```text
商品编号
商品名称
商品分类
规格型号
单位
库存数量
可用库存
库存状态
操作
```

## 9.2 状态

```text
正常
预警
缺货
```

## 9.3 API

```http
GET /api/inventory/items
GET /api/inventory/items/{id}
GET /api/inventory/alerts
POST /api/inventory/stock-in
POST /api/inventory/stock-out
```

## 9.4 Entity

```java
@TableName("inventory_item")
public class InventoryItem {
    private Long id;
    private String sku;
    private String productName;
    private String category;
    private String specification;
    private String unit;
    private Integer quantity;
    private Integer availableQuantity;
    private Integer warningThreshold;
    private String status;
}
```

库存状态由服务端统一计算：

```java
if (availableQuantity <= 0) {
    status = "OUT_OF_STOCK";
} else if (availableQuantity <= warningThreshold) {
    status = "WARNING";
} else {
    status = "NORMAL";
}
```

---

# 10. 页面 5：生产管理 / 生产订单

## 10.1 页面结构

筛选：

- 订单编号
- 产品名称
- 订单状态
- 计划日期范围
- 查询
- 重置
- 新增

表格：

```text
生产订单号
产品名称
计划数量
计划开始日期
计划结束日期
状态
操作
```

状态示例：

```text
待下达
生产中
已完成
已暂停
已取消
```

## 10.2 API

```http
GET    /api/production/orders
GET    /api/production/orders/{id}
POST   /api/production/orders
PUT    /api/production/orders/{id}
DELETE /api/production/orders/{id}
POST   /api/production/orders/{id}/start
POST   /api/production/orders/{id}/complete
```

## 10.3 Entity

```java
@TableName("production_order")
public class ProductionOrder {
    private Long id;
    private String orderNo;
    private String productName;
    private Integer plannedQuantity;
    private LocalDate plannedStartDate;
    private LocalDate plannedEndDate;
    private String status;
    private String remark;
}
```

---

# 11. 页面 6：财务管理 / 应收账款

## 11.1 页面结构

顶部统计卡片可显示：

```text
应收总额
本月新增
已回款
逾期金额
```

筛选：

- 客户
- 单据编号
- 状态
- 日期范围

表格：

```text
客户名称
应收单号
应收金额
已收金额
剩余金额
到期日期
状态
操作
```

## 11.2 API

```http
GET  /api/finance/receivables
GET  /api/finance/receivables/{id}
POST /api/finance/receivables/{id}/receive
GET  /api/finance/receivables/statistics
```

## 11.3 Entity

```java
@TableName("receivable")
public class Receivable {
    private Long id;
    private String billNo;
    private Long customerId;
    private BigDecimal receivableAmount;
    private BigDecimal receivedAmount;
    private BigDecimal outstandingAmount;
    private LocalDate dueDate;
    private String status;
}
```

状态：

```text
未收款
部分收款
已收款
已逾期
```

---

# 12. 页面 7：报表中心 / 销售报表

## 12.1 页面结构

筛选栏：

- 日期范围
- 客户
- 产品分类
- 销售人员
- 查询
- 重置
- 导出

顶部 KPI：

- 销售总额
- 毛利额
- 订单数
- 客单价

图表：

1. 月度销售趋势折线图
2. 产品分类销售柱状图
3. 产品类别销售占比环形图
4. 客户销售 Top10 横向柱状图

数据表：

```text
月份
销售订单数
销售金额
成本金额
毛利额
毛利率
```

## 12.2 API

```http
GET /api/reports/sales/summary
GET /api/reports/sales/trend
GET /api/reports/sales/category
GET /api/reports/sales/customer-top
GET /api/reports/sales/details
GET /api/reports/sales/export
```

## 12.3 报表服务

```java
public interface SalesReportService {
    SalesReportSummary getSummary(SalesReportQuery query);
    List<SalesTrendPoint> getTrend(SalesReportQuery query);
    List<CategorySalesItem> getCategorySales(SalesReportQuery query);
    List<CustomerSalesRank> getCustomerTop(SalesReportQuery query);
    PageResult<SalesReportDetail> getDetails(SalesReportQuery query);
}
```

---

# 13. 页面 8：客户管理 / 客户列表

## 13.1 页面结构

筛选：

- 客户名称
- 客户编码
- 客户类型
- 客户状态
- 查询
- 重置
- 新增
- 导出

表格：

```text
客户编码
客户名称
客户类型
联系人
联系电话
状态
操作
```

## 13.2 API

```http
GET    /api/customers
GET    /api/customers/{id}
POST   /api/customers
PUT    /api/customers/{id}
DELETE /api/customers/{id}
POST   /api/customers/{id}/enable
POST   /api/customers/{id}/disable
```

## 13.3 Entity

```java
@TableName("customer")
public class Customer {
    private Long id;
    private String customerCode;
    private String customerName;
    private String customerType;
    private String contactName;
    private String phone;
    private String status;
    private String address;
    private String remark;
}
```

---

# 14. 页面 9：供应商管理 / 供应商列表

## 14.1 页面结构

筛选：

- 供应商名称
- 供应商编码
- 供应商类型
- 状态
- 查询
- 重置
- 新增
- 导出

表格：

```text
供应商编码
供应商名称
供应商类型
联系人
联系电话
状态
操作
```

## 14.2 API

```http
GET    /api/suppliers
GET    /api/suppliers/{id}
POST   /api/suppliers
PUT    /api/suppliers/{id}
DELETE /api/suppliers/{id}
POST   /api/suppliers/{id}/enable
POST   /api/suppliers/{id}/disable
```

## 14.3 Entity

```java
@TableName("supplier")
public class Supplier {
    private Long id;
    private String supplierCode;
    private String supplierName;
    private String supplierType;
    private String contactName;
    private String phone;
    private String status;
    private String address;
    private String remark;
}
```

---

# 15. 页面 10：系统管理 / 用户管理

## 15.1 页面结构

筛选：

- 用户名
- 姓名
- 手机号
- 状态
- 查询
- 重置
- 新增

表格：

```text
用户名
姓名
角色
手机号
部门
状态
操作
```

状态：

```text
正常
停用
```

## 15.2 API

```http
GET    /api/system/users
GET    /api/system/users/{id}
POST   /api/system/users
PUT    /api/system/users/{id}
DELETE /api/system/users/{id}
POST   /api/system/users/{id}/reset-password
POST   /api/system/users/{id}/enable
POST   /api/system/users/{id}/disable
```

## 15.3 Entity

```java
@TableName("sys_user")
public class SysUser {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private Long deptId;
    private String status;
    private String passwordHash;
    private LocalDateTime lastLoginAt;
}
```

---

# 16. 后端整体工程结构

```text
erp-server/
├─ src/main/java/com/example/erp/
│  ├─ common/
│  │  ├─ Result.java
│  │  ├─ PageResult.java
│  │  ├─ BusinessException.java
│  │  ├─ GlobalExceptionHandler.java
│  │  └─ CurrentUser.java
│  │
│  ├─ config/
│  │  ├─ SecurityConfig.java
│  │  ├─ MybatisPlusConfig.java
│  │  ├─ RedisConfig.java
│  │  └─ OpenApiConfig.java
│  │
│  ├─ security/
│  │  ├─ JwtTokenProvider.java
│  │  ├─ JwtAuthenticationFilter.java
│  │  └─ PermissionService.java
│  │
│  ├─ auth/
│  │  ├─ AuthController.java
│  │  ├─ AuthService.java
│  │  └─ dto/
│  │
│  ├─ dashboard/
│  ├─ sales/
│  ├─ purchase/
│  ├─ inventory/
│  ├─ production/
│  ├─ finance/
│  ├─ reports/
│  ├─ customer/
│  ├─ supplier/
│  └─ system/
│
└─ src/main/resources/
   ├─ application.yml
   └─ mapper/
```

每个业务模块统一结构：

```text
module/
├─ controller/
├─ service/
├─ service/impl/
├─ mapper/
├─ entity/
├─ dto/
├─ vo/
└─ enums/
```

---

# 17. 统一 API 响应结构

```java
public class Result<T> {
    private Integer code;
    private String message;
    private T data;

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.code = 200;
        result.message = "success";
        result.data = data;
        return result;
    }
}
```

分页返回：

```java
public class PageResult<T> {
    private Long total;
    private List<T> records;
    private Integer page;
    private Integer pageSize;
}
```

---

# 18. 统一分页请求

所有列表 API 必须支持：

```json
{
  "page": 1,
  "pageSize": 10,
  "keyword": "",
  "status": "",
  "startDate": null,
  "endDate": null
}
```

后端统一使用 MyBatis-Plus Page。

---

# 19. 数据库设计

## 19.1 用户表

```sql
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    real_name VARCHAR(50) NOT NULL,
    phone VARCHAR(20),
    password_hash VARCHAR(255) NOT NULL,
    dept_id BIGINT,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    last_login_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.2 客户表

```sql
CREATE TABLE customer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_code VARCHAR(50) NOT NULL UNIQUE,
    customer_name VARCHAR(200) NOT NULL,
    customer_type VARCHAR(50),
    contact_name VARCHAR(50),
    phone VARCHAR(20),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    address VARCHAR(255),
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.3 供应商表

```sql
CREATE TABLE supplier (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    supplier_code VARCHAR(50) NOT NULL UNIQUE,
    supplier_name VARCHAR(200) NOT NULL,
    supplier_type VARCHAR(50),
    contact_name VARCHAR(50),
    phone VARCHAR(20),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    address VARCHAR(255),
    remark VARCHAR(500),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.4 商品 / 库存表

```sql
CREATE TABLE inventory_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sku VARCHAR(100) NOT NULL UNIQUE,
    product_name VARCHAR(200) NOT NULL,
    category VARCHAR(100),
    specification VARCHAR(200),
    unit VARCHAR(20),
    quantity INT DEFAULT 0,
    available_quantity INT DEFAULT 0,
    warning_threshold INT DEFAULT 0,
    status VARCHAR(30),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.5 销售订单

```sql
CREATE TABLE sales_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    total_amount DECIMAL(18,2) DEFAULT 0,
    order_date DATE NOT NULL,
    delivery_date DATE,
    status VARCHAR(30) NOT NULL,
    remark VARCHAR(500),
    created_by BIGINT,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.6 采购订单

```sql
CREATE TABLE purchase_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL,
    total_amount DECIMAL(18,2) DEFAULT 0,
    order_date DATE NOT NULL,
    expected_arrival_date DATE,
    status VARCHAR(30) NOT NULL,
    remark VARCHAR(500),
    created_by BIGINT,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.7 生产订单

```sql
CREATE TABLE production_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    product_name VARCHAR(200) NOT NULL,
    planned_quantity INT NOT NULL,
    planned_start_date DATE,
    planned_end_date DATE,
    status VARCHAR(30) NOT NULL,
    remark VARCHAR(500),
    created_by BIGINT,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

## 19.8 应收账款

```sql
CREATE TABLE receivable (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    bill_no VARCHAR(50) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    receivable_amount DECIMAL(18,2) NOT NULL,
    received_amount DECIMAL(18,2) DEFAULT 0,
    outstanding_amount DECIMAL(18,2) DEFAULT 0,
    due_date DATE,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
```

---

# 20. 权限模型

推荐 RBAC：

```text
User
  ↓
Role
  ↓
Permission
```

角色建议：

```text
SUPER_ADMIN
SALES_MANAGER
PURCHASE_MANAGER
WAREHOUSE_MANAGER
PRODUCTION_MANAGER
FINANCE_MANAGER
REPORT_VIEWER
```

权限示例：

```text
sales:order:list
sales:order:create
sales:order:update
sales:order:delete
sales:order:approve
purchase:order:list
inventory:item:list
inventory:stock:in
inventory:stock:out
production:order:list
finance:receivable:list
reports:sales:view
customer:list
supplier:list
system:user:list
system:user:create
system:user:update
system:user:delete
```

前端按钮根据权限动态显示：

```vue
<el-button v-if="hasPermission('sales:order:create')">
  新增订单
</el-button>
```

---

# 21. 登录与鉴权

## 登录接口

```http
POST /api/auth/login
```

请求：

```json
{
  "username": "admin",
  "password": "123456"
}
```

响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "JWT_TOKEN",
    "expiresIn": 7200,
    "user": {
      "id": 1,
      "username": "admin",
      "realName": "张管理员"
    }
  }
}
```

Axios 自动加入：

```http
Authorization: Bearer ${token}
```

后端使用 Spring Security + JWT。

---

# 22. 前端 Axios 封装

```ts
import axios from 'axios'

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

service.interceptors.request.use(config => {
  const token = localStorage.getItem('erp_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  response => {
    const result = response.data
    if (result.code !== 200) {
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return result.data
  },
  error => Promise.reject(error)
)

export default service
```

---

# 23. 前端页面生成统一规范

所有业务页面必须按照以下结构：

```vue
<template>
  <PageContainer title="页面名称">
    <template #toolbar>
      <!-- 查询条件 -->
    </template>

    <el-card shadow="never" class="table-card">
      <!-- table -->
    </el-card>
  </PageContainer>
</template>
```

查询区：

- Element Plus `el-form`
- 行布局使用 `el-row / el-col`
- 输入框高度 32~36px
- 查询按钮蓝色
- 重置按钮白底

表格：

- `el-table`
- 行高保持 46~52px
- hover 有浅色背景
- 状态使用 `el-tag`
- 操作列右侧对齐
- 默认分页 10 条

---

# 24. 表格操作规范

操作列统一：

```text
查看 | 编辑 | 删除
```

按钮不使用大面积 Button，优先使用：

```vue
<el-link type="primary">查看</el-link>
<el-link type="primary">编辑</el-link>
<el-link type="danger">删除</el-link>
```

删除：

```ts
await ElMessageBox.confirm(
  '确定删除该记录吗？',
  '操作确认',
  { type: 'warning' }
)
```

---

# 25. Mock 数据要求

初次开发必须支持 Mock 数据，使所有页面无需后端即可展示完整原型。

推荐使用 MSW 或本地 Mock 模块。

Mock 数据必须使用原型图中的业务感数据，例如：

```text
SO2024060001
SO2024060002
PO2024060001
P1001
P1002
北京科技有限公司
上海贸易有限公司
广州电子有限公司
深圳创新科技有限公司
杭州软件有限公司
```

金额与数量必须合理，不要出现明显随机乱码。

---

# 26. API 数据格式示例

销售订单列表：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 25,
    "page": 1,
    "pageSize": 10,
    "records": [
      {
        "id": 1,
        "orderNo": "SO2024060001",
        "customerName": "北京科技有限公司",
        "totalAmount": 23456.00,
        "orderDate": "2024-06-01",
        "deliveryDate": "2024-06-15",
        "status": "PENDING_REVIEW"
      }
    ]
  }
}
```

---

# 27. 路由配置生成

```ts
const routes = [
  {
    path: '/dashboard',
    component: () => import('@/views/dashboard/index.vue')
  },
  {
    path: '/sales/orders',
    component: () => import('@/views/sales/orders.vue')
  },
  {
    path: '/purchase/orders',
    component: () => import('@/views/purchase/orders.vue')
  },
  {
    path: '/inventory/list',
    component: () => import('@/views/inventory/list.vue')
  },
  {
    path: '/production/orders',
    component: () => import('@/views/production/orders.vue')
  },
  {
    path: '/finance/receivables',
    component: () => import('@/views/finance/receivables.vue')
  },
  {
    path: '/reports/sales',
    component: () => import('@/views/reports/sales.vue')
  },
  {
    path: '/customers',
    component: () => import('@/views/customers/index.vue')
  },
  {
    path: '/suppliers',
    component: () => import('@/views/suppliers/index.vue')
  },
  {
    path: '/system/users',
    component: () => import('@/views/system/users.vue')
  }
]
```

---

# 28. 一键代码生成主提示词

将以下内容直接复制给 Cursor / Claude Code / GPT / Gemini / Copilot Coding Agent：

```text
你是一名资深企业级 ERP 全栈架构师、Vue 3 高级前端工程师、Spring Boot 高级后端工程师和 B 端产品设计工程师。

我会提供一张 ERP 后台管理系统高保真参考原型图。
请不要自行重新设计产品，而是严格按照参考图完成 UI、交互、页面结构和数据层设计。

技术栈：
前端 Vue 3 + Vite + TypeScript + Pinia + Vue Router + Element Plus + ECharts + Axios。
后端 Java 17 + Spring Boot 3.x + MyBatis-Plus + MySQL 8 + Redis + Spring Security + JWT。

必须生成以下 10 个页面：
1. Dashboard 工作台
2. 销售管理 / 销售订单
3. 采购管理 / 采购订单
4. 库存管理 / 库存列表
5. 生产管理 / 生产订单
6. 财务管理 / 应收账款
7. 报表中心 / 销售报表
8. 客户管理 / 客户列表
9. 供应商管理 / 供应商列表
10. 系统管理 / 用户管理

严格遵守以下 UI 参数：
Sidebar 208px；Header 64px；页面背景 #F5F7FA；卡片 #FFFFFF；主色 #1677FF；导航 #172B3D；8px 圆角；20px 页面边距；16px 卡片间距；现代中文企业级 SaaS 风格；不要渐变、不要玻璃拟态、不要插画、不要营销 Banner。

必须完整实现：
- 登录
- JWT
- RBAC 权限
- 用户信息
- 左侧菜单
- Header
- Breadcrumb
- Search
- Notification
- Fullscreen
- 表格
- 查询
- 重置
- 新增
- 编辑
- 删除
- 查看
- 状态 Tag
- 分页
- Drawer/Form
- Confirm Dialog
- Excel 导出
- ECharts 图表
- Loading
- Empty state
- Error state

所有列表页面必须支持：
- 分页
- 条件查询
- 重置
- 后端分页
- 前端 loading
- 删除确认
- 表单校验

所有接口统一返回：
{ code, message, data }

所有实体必须包含：
- id
- createdAt
- updatedAt

业务实体至少包含：
SysUser
Customer
Supplier
InventoryItem
SalesOrder
PurchaseOrder
ProductionOrder
Receivable

请严格生成：
1. 前端完整目录
2. Vue 页面
3. TypeScript 类型
4. API 文件
5. Pinia store
6. Router
7. Axios 封装
8. 统一 Layout
9. 统一状态组件
10. 后端 Controller
11. Service
12. ServiceImpl
13. Mapper
14. Entity
15. DTO
16. VO
17. MySQL 建表 SQL
18. 初始化数据 SQL
19. JWT 安全配置
20. RBAC 权限配置
21. Swagger
22. Docker Compose
23. README

不要省略代码，不要只给伪代码，不要出现“此处省略”。
如果单次输出长度不足，请按模块分批输出，但每一批必须是可直接复制进项目的完整文件内容。

最终目标：运行 npm install && npm run dev 后可以看到与参考图高度一致的 ERP 前端；运行 Spring Boot 后可以连接 MySQL，并真实提供全部列表、统计、CRUD、审批、收款、出入库和报表 API。
```

---

# 29. 前端页面逐页生成 Prompt 模板

## Dashboard Prompt

```text
严格参考 ERP 原型图生成 Dashboard 工作台 Vue 页面。
必须包含：
1. 六个 KPI 卡片
2. 销售额趋势折线图
3. 产品分类销售额占比环形图
4. 待办事项
5. 最新业务单据
6. 库存预警

要求 ECharts 真实渲染，不要图片占位。
所有数据从 API 获取。
页面首次加载显示 Skeleton。
API 失败显示 Error State。
所有数字、金额、日期格式化。
```

## Sales Prompt

```text
严格参考原型图生成销售订单页面。
实现：
搜索条件、查询、重置、新增、导出、分页、表格、状态 Tag、查看、编辑、删除、审核、发货。
新增和编辑使用 Drawer 表单。
订单明细支持动态增加/删除商品行。
所有字段做校验。
API 使用 /api/sales/orders。
```

## Purchase Prompt

```text
严格参考原型图生成采购订单页面。
实现采购订单 CRUD、审核、收货、分页、查询、导出和 Drawer 表单。
API 使用 /api/purchase/orders。
```

## Inventory Prompt

```text
严格参考原型图生成库存列表页面。
实现商品库存查询、状态筛选、库存预警、入库、出库、库存明细。
库存状态由后端统一计算。
API 使用 /api/inventory/*。
```

## Production Prompt

```text
严格参考原型图生成生产订单页面。
实现生产订单创建、编辑、删除、下达、开始生产、完成生产、暂停。
实现状态流转校验。
API 使用 /api/production/orders。
```

## Finance Prompt

```text
严格参考原型图生成应收账款页面。
实现应收统计、应收明细、收款登记、逾期判断、查询、分页。
API 使用 /api/finance/receivables。
```

## Reports Prompt

```text
严格参考原型图生成销售报表页面。
使用 ECharts 绘制趋势、柱状图、环形图和客户 Top10。
支持时间范围、客户、分类、销售人员筛选。
支持导出 Excel。
```

## Customer Prompt

```text
严格参考原型图生成客户管理页面。
实现客户 CRUD、启用、停用、搜索、分页、导出。
新增和编辑使用 Drawer。
```

## Supplier Prompt

```text
严格参考原型图生成供应商管理页面。
实现供应商 CRUD、启用、停用、搜索、分页、导出。
```

## System User Prompt

```text
严格参考原型图生成系统用户管理页面。
实现用户查询、创建、编辑、删除、角色分配、重置密码、启用、停用、分页。
必须接入 RBAC。
```

---

# 30. 推荐 Service 设计

销售：

```java
SalesOrderService
```

采购：

```java
PurchaseOrderService
```

库存：

```java
InventoryService
```

生产：

```java
ProductionOrderService
```

财务：

```java
ReceivableService
```

客户：

```java
CustomerService
```

供应商：

```java
SupplierService
```

用户：

```java
SysUserService
```

报表：

```java
SalesReportService
```

Dashboard：

```java
DashboardService
```

---

# 31. 业务关系推测

## 销售

```text
Customer
   ↓
SalesOrder
   ↓
Receivable
   ↓
Payment
```

## 采购

```text
Supplier
   ↓
PurchaseOrder
   ↓
Inventory Inbound
```

## 生产

```text
SalesOrder
   ↓
ProductionOrder
   ↓
Inventory Outbound
```

## 库存

```text
InventoryItem
   ↓
InventoryTransaction
   ├─ IN
   └─ OUT
```

---

# 32. 建议追加库存流水表

```sql
CREATE TABLE inventory_transaction (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sku VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    business_no VARCHAR(100),
    remark VARCHAR(500),
    operator_id BIGINT,
    created_at DATETIME NOT NULL
);
```

类型：

```text
IN
OUT
ADJUST
RETURN
```

---

# 33. 建议追加角色权限表

```sql
CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(50) NOT NULL UNIQUE,
    role_name VARCHAR(100) NOT NULL,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(100) NOT NULL UNIQUE,
    permission_name VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL
);

CREATE TABLE sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE sys_role_permission (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id)
);
```

---

# 34. 业务审计日志

ERP 属于高价值业务系统，建议所有关键操作记录日志：

```text
新增订单
修改订单
删除订单
审核订单
发货
收货
出入库
收款
用户权限变化
密码重置
```

表：

```sql
CREATE TABLE sys_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    module VARCHAR(50),
    action VARCHAR(100),
    target_id BIGINT,
    request_method VARCHAR(20),
    request_uri VARCHAR(255),
    ip VARCHAR(64),
    detail TEXT,
    created_at DATETIME NOT NULL
);
```

---

# 35. 导出功能

所有以下页面支持 Excel 导出：

- 销售订单
- 采购订单
- 库存列表
- 应收账款
- 销售报表
- 客户列表
- 供应商列表
- 用户列表

后端接口建议：

```http
GET /api/{module}/export
```

使用 Apache POI。

---

# 36. 全局异常处理

后端必须实现：

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(...) {
        return Result.error(400, "参数校验失败");
    }

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(...) {
        return Result.error(400, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(...) {
        return Result.error(500, "服务器内部错误");
    }
}
```

---

# 37. Docker Compose

推荐：

```yaml
version: '3.9'
services:
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: erp
    ports:
      - "3306:3306"

  redis:
    image: redis:7
    ports:
      - "6379:6379"

  backend:
    build: ./erp-server
    ports:
      - "8080:8080"
    depends_on:
      - mysql
      - redis

  frontend:
    build: ./erp-web
    ports:
      - "5173:80"
    depends_on:
      - backend
```

---

# 38. README 必须包含

```text
项目简介
技术栈
项目结构
环境要求
数据库初始化
启动 MySQL
启动 Redis
启动后端
启动前端
默认账号
默认密码
API 文档地址
权限说明
Mock 模式说明
生产环境部署说明
```

默认开发账号建议：

```text
admin
123456
```

生产环境必须要求首次登录修改密码。

---

# 39. 最终验收标准

## UI

- [ ] 10 个页面结构与原型一致
- [ ] 左侧菜单一致
- [ ] Header 一致
- [ ] 字体层级一致
- [ ] 卡片尺寸一致
- [ ] 表格信息密度一致
- [ ] 图表真实渲染
- [ ] 中文无乱码
- [ ] 1600×900 下布局稳定
- [ ] 1920×1080 下布局稳定

## 前端

- [ ] Vue 3 + TypeScript
- [ ] 路由正常
- [ ] Pinia 正常
- [ ] Axios 正常
- [ ] Mock 正常
- [ ] Loading 正常
- [ ] Empty 正常
- [ ] Error 正常
- [ ] CRUD 正常
- [ ] 分页正常
- [ ] 导出正常

## 后端

- [ ] Spring Boot 正常启动
- [ ] MySQL 可连接
- [ ] Redis 可连接
- [ ] JWT 正常
- [ ] RBAC 正常
- [ ] API 可访问
- [ ] Swagger 正常
- [ ] 参数校验正常
- [ ] 异常处理正常
- [ ] 审计日志正常

## 业务

- [ ] 销售订单可以新增、编辑、审核、发货
- [ ] 采购订单可以新增、编辑、审核、收货
- [ ] 库存可以入库、出库
- [ ] 生产订单可以开始、暂停、完成
- [ ] 应收账款可以登记收款
- [ ] 报表可以查询和导出
- [ ] 客户可以 CRUD
- [ ] 供应商可以 CRUD
- [ ] 用户可以 CRUD 和授权

---

# 40. 给代码生成模型的最终强约束

```text
不要只生成页面截图对应的静态 HTML。
不要用假图表图片替代 ECharts。
不要用静态数组长期代替 API。
不要把所有业务写在一个 Vue 文件里。
不要把所有后端代码写在 Controller 中。
不要省略 DTO、VO、Service、Mapper、Entity。
不要出现“TODO”“此处省略”“自行实现”。
不要改变原型中的布局结构。
不要新增原型中没有的视觉模块。
不要删除原型中的数据模块。
不要使用低质量随机文案。
不要使用 Lorem Ipsum。
不要使用 emoji。

优先保证：
1. 原型视觉还原度
2. 页面真实可用
3. API 与数据模型完整
4. 前后端真正可联调
5. 代码结构清晰
6. 可继续扩展
```

---

# 41. 推荐最终项目形态

```text
ERP-System/
├─ erp-web/                  # Vue 前端
│  ├─ src/
│  ├─ public/
│  ├─ package.json
│  └─ vite.config.ts
│
├─ erp-server/               # Spring Boot 后端
│  ├─ src/main/java/
│  ├─ src/main/resources/
│  └─ pom.xml
│
├─ sql/
│  ├─ schema.sql
│  ├─ data.sql
│  └─ permission.sql
│
├─ docker-compose.yml
└─ README.md
```

---

# 42. 结论

这套 ERP 原型可以直接按照以下顺序实施：

```text
1. 搭建 Vue + Element Plus Layout
2. 完成 Sidebar / Header
3. 完成 Dashboard
4. 完成销售订单
5. 完成采购订单
6. 完成库存列表
7. 完成生产订单
8. 完成应收账款
9. 完成销售报表
10. 完成客户管理
11. 完成供应商管理
12. 完成用户管理
13. 接入 JWT
14. 接入 RBAC
15. 接入 MySQL
16. 接入 Redis
17. 接入真实 API
18. 接入导出
19. 接入审计日志
20. Docker 部署
```

最终系统应达到：

**“参考原型图 → Vue 高保真页面 → Spring Boot API → MySQL 数据 → Redis → JWT/RBAC → 可运行 ERP 产品”** 的完整闭环。

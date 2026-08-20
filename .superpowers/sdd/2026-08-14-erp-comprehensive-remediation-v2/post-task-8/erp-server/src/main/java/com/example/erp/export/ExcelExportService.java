package com.example.erp.export;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.reports.service.SalesReportService;
import com.example.erp.reports.vo.SalesReportDetailVO;
import com.example.erp.sales.service.SalesOrderService;
import com.example.erp.purchase.service.PurchaseOrderService;
import com.example.erp.inventory.service.InventoryService;
import com.example.erp.finance.service.ReceivableService;
import com.example.erp.customer.service.CustomerService;
import com.example.erp.supplier.service.SupplierService;
import com.example.erp.system.service.SysUserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class ExcelExportService {
    private final SalesReportService salesReportService;
    private final SalesOrderService salesOrderService;
    private final PurchaseOrderService purchaseOrderService;
    private final InventoryService inventoryService;
    private final ReceivableService receivableService;
    private final CustomerService customerService;
    private final SupplierService supplierService;
    private final SysUserService sysUserService;
    private final ObjectMapper objectMapper;

    public byte[] export(String module, PageQuery query) {
        ExportSpec spec = spec(module);
        List<Map<String,Object>> records = "reports".equals(module) ? reportRecords(query) : moduleRecords(module, query);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(spec.sheetName());
            Row header = sheet.createRow(0);
            for (int i=0;i<spec.headers().length;i++) { header.createCell(i).setCellValue(spec.headers()[i]); sheet.setColumnWidth(i, 18 * 256); }
            for (int rowIndex=0;rowIndex<records.size();rowIndex++) {
                Row row = sheet.createRow(rowIndex+1); Map<String,Object> record = records.get(rowIndex);
                for (int column=0;column<spec.columns().length;column++) row.createCell(column).setCellValue(cellValue(record, spec.columns()[column]));
            }
            sheet.createFreezePane(0,1); workbook.write(output); return output.toByteArray();
        } catch (java.io.IOException exception) { throw new IllegalStateException("Excel 导出失败", exception); }
    }

    private ExportSpec spec(String module) {
        return switch (module) {
            case "sales" -> new ExportSpec("销售订单", new String[]{"订单编号","客户名称","订单金额","订单日期","交货日期","状态"}, new String[]{"orderNo","customerName","totalAmount","orderDate","deliveryDate","status"});
            case "purchase" -> new ExportSpec("采购订单", new String[]{"订单编号","供应商","采购金额","采购日期","预计到货日","状态"}, new String[]{"orderNo","supplierName","totalAmount","orderDate","expectedArrivalDate","status"});
            case "inventory" -> new ExportSpec("库存列表", new String[]{"商品编号","商品名称","分类","规格型号","单位","库存数量","可用库存","状态"}, new String[]{"sku","productName","category","specification","unit","quantity","availableQuantity","status"});
            case "receivables" -> new ExportSpec("应收账款", new String[]{"客户名称","应收单号","应收金额","已收金额","未收金额","到期日","状态"}, new String[]{"customerName","billNo","receivableAmount","receivedAmount","outstandingAmount","dueDate","status"});
            case "customers" -> new ExportSpec("客户列表", new String[]{"客户编码","客户名称","客户类型","联系人","联系电话","状态"}, new String[]{"customerCode","customerName","customerType","contactName","phone","status"});
            case "suppliers" -> new ExportSpec("供应商列表", new String[]{"供应商编码","供应商名称","供应商类型","联系人","联系电话","状态"}, new String[]{"supplierCode","supplierName","supplierType","contactName","phone","status"});
            case "users" -> new ExportSpec("用户列表", new String[]{"用户名","姓名","手机号","状态","最后登录"}, new String[]{"username","realName","phone","status","lastLoginAt"});
            case "reports" -> new ExportSpec("销售报表", new String[]{"月份","订单数","销售金额","成本金额","毛利额","毛利率(%)"}, new String[]{"month","orderCount","salesAmount","costAmount","grossProfit","grossMargin"});
            default -> throw new com.example.erp.common.BusinessException("不支持的导出模块");
        };
    }

    private String cellValue(Map<String,Object> record, String column) {
        return String.valueOf(record.getOrDefault(column, ""));
    }

    private List<Map<String, Object>> reportRecords(PageQuery source) {
        PageQuery query = objectMapper.convertValue(source, PageQuery.class);
        query.setPage(1);
        query.setPageSize(100);
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        while (true) {
            PageResult<SalesReportDetailVO> page = salesReportService.details(query);
            for (SalesReportDetailVO record : page.records()) {
                result.add(objectMapper.convertValue(
                    record,
                    new TypeReference<java.util.LinkedHashMap<String, Object>>() {}
                ));
            }
            if (result.size() >= page.total()) return result;
            if (page.records().isEmpty()) throw new IllegalStateException("销售报表导出分页数据不完整");
            query.setPage(query.getPage() + 1);
        }
    }

    private List<Map<String,Object>> moduleRecords(String module, PageQuery source) {
        return switch (module) {
            case "sales" -> typedRecords(source, salesOrderService::list);
            case "purchase" -> typedRecords(source, purchaseOrderService::list);
            case "inventory" -> typedRecords(source, inventoryService::list);
            case "receivables" -> typedRecords(source, receivableService::list);
            case "customers" -> typedRecords(source, customerService::list);
            case "suppliers" -> typedRecords(source, supplierService::list);
            case "users" -> typedRecords(source, sysUserService::list);
            default -> throw new com.example.erp.common.BusinessException("不支持的导出模块");
        };
    }

    private <T> List<Map<String, Object>> typedRecords(PageQuery source, Function<PageQuery, PageResult<T>> fetcher) {
        PageQuery query = objectMapper.convertValue(source, PageQuery.class);
        query.setPage(1);
        query.setPageSize(100);
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        long total;
        do {
            PageResult<T> page = fetcher.apply(query);
            total = page.total();
            for (T record : page.records()) {
                result.add(objectMapper.convertValue(record, new TypeReference<java.util.LinkedHashMap<String, Object>>() {}));
            }
            query.setPage(query.getPage() + 1);
        } while (result.size() < total);
        return result;
    }

    private record ExportSpec(String sheetName,String[] headers,String[] columns) {}
}

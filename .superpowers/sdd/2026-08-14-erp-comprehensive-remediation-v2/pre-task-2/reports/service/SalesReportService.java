package com.example.erp.reports.service;
import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import java.util.List; import java.util.Map;
public interface SalesReportService { Map<String,Object> summary(PageQuery query); List<Map<String,Object>> trend(PageQuery query); List<Map<String,Object>> category(PageQuery query); List<Map<String,Object>> customerTop(PageQuery query); PageResult<Map<String,Object>> details(PageQuery query); }

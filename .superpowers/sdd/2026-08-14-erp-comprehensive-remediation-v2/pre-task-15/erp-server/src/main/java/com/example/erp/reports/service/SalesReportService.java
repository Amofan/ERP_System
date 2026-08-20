package com.example.erp.reports.service;

import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.reports.vo.CategorySalesVO;
import com.example.erp.reports.vo.CustomerSalesRankVO;
import com.example.erp.reports.vo.SalesReportDetailVO;
import com.example.erp.reports.vo.SalesReportSummaryVO;
import com.example.erp.reports.vo.SalesTrendPointVO;

import java.util.List;

public interface SalesReportService {
    SalesReportSummaryVO summary(PageQuery query);
    List<SalesTrendPointVO> trend(PageQuery query);
    List<CategorySalesVO> category(PageQuery query);
    List<CustomerSalesRankVO> customerTop(PageQuery query);
    PageResult<SalesReportDetailVO> details(PageQuery query);
}

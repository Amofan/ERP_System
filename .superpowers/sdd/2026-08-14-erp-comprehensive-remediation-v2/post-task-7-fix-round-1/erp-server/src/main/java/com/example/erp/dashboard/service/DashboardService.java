package com.example.erp.dashboard.service;

import com.example.erp.dashboard.vo.DashboardSummaryVO;
import com.example.erp.dashboard.vo.DashboardRange;
import com.example.erp.dashboard.vo.DashboardTodoVO;
import com.example.erp.dashboard.vo.DashboardTrendPointVO;
import com.example.erp.dashboard.vo.InventoryAlertVO;
import com.example.erp.dashboard.vo.ProductSalesRatioVO;
import com.example.erp.dashboard.vo.RecentDocumentVO;

import java.util.List;

public interface DashboardService {
    DashboardSummaryVO summary();
    List<DashboardTrendPointVO> salesTrend(DashboardRange range);
    List<ProductSalesRatioVO> productSalesRatio();
    List<DashboardTodoVO> todoList();
    List<RecentDocumentVO> recentDocuments();
    List<InventoryAlertVO> inventoryAlerts();
}

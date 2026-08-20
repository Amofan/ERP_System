package com.example.erp.dashboard.service;
import java.util.List; import java.util.Map;
public interface DashboardService { Map<String,Object> summary(); List<Map<String,Object>> salesTrend(String range); List<Map<String,Object>> productSalesRatio(); List<Map<String,Object>> todoList(); List<Map<String,Object>> recentDocuments(); List<Map<String,Object>> inventoryAlerts(); }

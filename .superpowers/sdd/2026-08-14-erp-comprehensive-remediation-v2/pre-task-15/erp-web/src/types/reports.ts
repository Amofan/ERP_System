import type { PageResult } from './common'

export interface SalesReportSummary {
  salesAmount: number
  costAmount: number
  grossProfit: number
  grossMargin: number
  orderCount: number
  averageOrderValue: number
}

export interface SalesTrendPoint {
  month: string
  orderCount: number
  salesAmount: number
  costAmount: number
}

export interface CategorySales {
  name: string
  value: number
}

export interface CustomerSalesRank {
  name: string
  value: number
}

export interface SalesReportDetail {
  month: string
  orderCount: number
  salesAmount: number
  costAmount: number
  grossProfit: number
  grossMargin: number
}

export type SalesReportDetailPage = PageResult<SalesReportDetail>

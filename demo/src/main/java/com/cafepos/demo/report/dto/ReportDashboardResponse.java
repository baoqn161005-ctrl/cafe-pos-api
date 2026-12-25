package com.cafepos.demo.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportDashboardResponse(
    LocalDate fromDate,
    LocalDate toDate,
    boolean closedOnly,
    long totalOrders,
    long cancelledOrders,
    long totalCups,
    long totalToppings,
    BigDecimal subtotalRevenue,
    BigDecimal totalDiscount,
    BigDecimal cashRevenue,
    BigDecimal transferRevenue,
    BigDecimal totalRevenue,
    BigDecimal averageOrderValue,
    Integer peakHour,
    BigDecimal peakHourRevenue,
    List<HourlySalesPoint> hourlySales,
    List<DailySalesPoint> dailySales,
    List<ChannelReportItem> channelBreakdown,
    List<TopDrinkReportItem> topDrinks,
    List<TopToppingReportItem> topToppings
) {}

package com.cafepos.demo.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySalesPoint(
    LocalDate date,
    long orderCount,
    long cancelledOrders,
    BigDecimal subtotalRevenue,
    BigDecimal discountAmount,
    BigDecimal cashRevenue,
    BigDecimal transferRevenue,
    BigDecimal totalRevenue
) {}

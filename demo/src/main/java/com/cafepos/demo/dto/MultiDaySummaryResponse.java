package com.cafepos.demo.dto;

// File: dto/MultiDaySummaryResponse.java
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MultiDaySummaryResponse(
    LocalDate fromDate,
    LocalDate toDate,
    int totalShifts,
    int totalOrders,
    int cancelledOrders,
    BigDecimal cashRevenue,
    BigDecimal transferRevenue,
    BigDecimal totalRevenue,
    List<ShiftResponse> shifts
) {}

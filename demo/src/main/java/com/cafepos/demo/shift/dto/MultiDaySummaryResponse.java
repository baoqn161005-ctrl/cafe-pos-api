package com.cafepos.demo.shift.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// File: dto/MultiDaySummaryResponse.java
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

package com.cafepos.demo.shift.dto;

import java.math.BigDecimal;
import java.util.List;

// File: dto/ShiftReportResponse.java
public record ShiftReportResponse(
    ShiftResponse shift,
    long totalCups,
    List<DrinkSalesSummary> drinkSummaries,
    long totalToppings,
    List<ToppingSalesSummary> toppingSummaries,
    BigDecimal subtotalRevenue,
    BigDecimal totalDiscount,
    List<ChannelSalesSummary> channelSummaries
) {}

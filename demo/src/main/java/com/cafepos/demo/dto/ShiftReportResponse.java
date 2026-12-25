package com.cafepos.demo.dto;

// File: dto/ShiftReportResponse.java
import java.util.List;

public record ShiftReportResponse(
    ShiftResponse shift,
    long totalCups,
    List<DrinkSalesSummary> drinkSummaries,
    long totalToppings,
    List<ToppingSalesSummary> toppingSummaries
) {}

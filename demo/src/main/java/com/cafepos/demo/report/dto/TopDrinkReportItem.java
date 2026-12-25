package com.cafepos.demo.report.dto;

import java.math.BigDecimal;

public record TopDrinkReportItem(
    Long drinkId,
    String drinkName,
    String sizeName,
    long quantitySold,
    BigDecimal drinkRevenue,
    BigDecimal revenueSharePercent
) {}

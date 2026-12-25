package com.cafepos.demo.report.dto;

import java.math.BigDecimal;

public record TopToppingReportItem(
    Long toppingId,
    String toppingName,
    long quantitySold,
    BigDecimal toppingRevenue
) {}

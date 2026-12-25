package com.cafepos.demo.report.dto;

import java.math.BigDecimal;

public record HourlySalesPoint(
    int hour,
    long orderCount,
    BigDecimal revenue
) {}

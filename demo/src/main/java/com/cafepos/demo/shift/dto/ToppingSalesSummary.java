package com.cafepos.demo.shift.dto;

import java.math.BigDecimal;

// File: dto/ToppingSalesSummary.java
public record ToppingSalesSummary(
    Long toppingId,
    String toppingName,
    BigDecimal unitPrice,
    long quantitySold,
    BigDecimal totalAmount
) {}

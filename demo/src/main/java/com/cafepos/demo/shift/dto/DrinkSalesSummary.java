package com.cafepos.demo.shift.dto;

import java.math.BigDecimal;

// File: dto/DrinkSalesSummary.java
public record DrinkSalesSummary(
    Long drinkId,
    String drinkName,
    String sizeName,
    BigDecimal unitPrice,
    long quantitySold,
    BigDecimal totalAmount
) {}

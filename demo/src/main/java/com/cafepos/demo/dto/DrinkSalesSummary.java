package com.cafepos.demo.dto;

// File: dto/DrinkSalesSummary.java
import java.math.BigDecimal;

public record DrinkSalesSummary(
    Long drinkId,
    String drinkName,
    String sizeName,
    BigDecimal unitPrice,
    long quantitySold,
    BigDecimal totalAmount
) {}

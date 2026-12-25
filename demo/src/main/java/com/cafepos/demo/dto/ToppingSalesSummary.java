package com.cafepos.demo.dto;

// File: dto/ToppingSalesSummary.java
import java.math.BigDecimal;

public record ToppingSalesSummary(
    Long toppingId,
    String toppingName,
    BigDecimal unitPrice,
    long quantitySold,
    BigDecimal totalAmount
) {}

package com.cafepos.demo.dto;

// File: dto/DrinkSizeResponse.java
import java.math.BigDecimal;

import com.cafepos.demo.entity.DrinkSize;

public record DrinkSizeResponse(
    Long id,
    Long drinkId,
    String drinkName,
    String name,
    BigDecimal price,
    int sortOrder,
    boolean active
) {
    public static DrinkSizeResponse from(DrinkSize s) {
        return new DrinkSizeResponse(
            s.getId(),
            s.getDrink().getId(),
            s.getDrink().getName(),
            s.getName(),
            s.getPrice(),
            s.getSortOrder(),
            s.isActive()
        );
    }
}

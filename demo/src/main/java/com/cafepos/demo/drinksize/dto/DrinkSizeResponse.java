package com.cafepos.demo.drinksize.dto;

import com.cafepos.demo.drinksize.entity.DrinkSize;
import java.math.BigDecimal;

// File: dto/DrinkSizeResponse.java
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

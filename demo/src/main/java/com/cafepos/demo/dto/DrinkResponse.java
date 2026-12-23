package com.cafepos.demo.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.cafepos.demo.entity.Drink;

public record DrinkResponse(
    Long id,
    Long categoryId,
    String categoryName,
    String name,
    BigDecimal price,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
    public static DrinkResponse from(Drink d) {
        return new DrinkResponse(
            d.getId(),
            d.getCategory().getId(),
            d.getCategory().getName(),
            d.getName(),
            d.getPrice(),
            d.isActive(),
            d.getCreatedAt(),
            d.getUpdatedAt()
        );
    }
}

package com.cafepos.demo.topping.dto;

import com.cafepos.demo.topping.entity.Topping;
import java.math.BigDecimal;

// File: dto/ToppingResponse.java
public record ToppingResponse(Long id, String name, BigDecimal price, boolean active) {
    public static ToppingResponse from(Topping t) {
        return new ToppingResponse(t.getId(), t.getName(), t.getPrice(), t.isActive());
    }
}

package com.cafepos.demo.dto;

// File: dto/ToppingResponse.java
import java.math.BigDecimal;

import com.cafepos.demo.entity.Topping;

public record ToppingResponse(Long id, String name, BigDecimal price, boolean active) {
    public static ToppingResponse from(Topping t) {
        return new ToppingResponse(t.getId(), t.getName(), t.getPrice(), t.isActive());
    }
}

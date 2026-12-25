package com.cafepos.demo.dto;

// File: dto/OrderItemToppingResponse.java
import java.math.BigDecimal;

import com.cafepos.demo.entity.OrderItemTopping;

public record OrderItemToppingResponse(Long toppingId, String toppingName, BigDecimal unitPrice) {
    public static OrderItemToppingResponse from(OrderItemTopping oit) {
        return new OrderItemToppingResponse(
            oit.getTopping().getId(),
            oit.getToppingNameSnapshot(),
            oit.getUnitPriceSnapshot()
        );
    }
}

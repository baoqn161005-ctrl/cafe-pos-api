package com.cafepos.demo.order.dto;

import com.cafepos.demo.order.entity.OrderItemTopping;
import java.math.BigDecimal;

// File: dto/OrderItemToppingResponse.java
public record OrderItemToppingResponse(Long toppingId, String toppingName, BigDecimal unitPrice) {
    public static OrderItemToppingResponse from(OrderItemTopping oit) {
        return new OrderItemToppingResponse(
            oit.getTopping().getId(),
            oit.getToppingNameSnapshot(),
            oit.getUnitPriceSnapshot()
        );
    }
}

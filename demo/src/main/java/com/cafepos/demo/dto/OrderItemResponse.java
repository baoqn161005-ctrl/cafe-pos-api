package com.cafepos.demo.dto;

// File: dto/OrderItemResponse.java
import java.math.BigDecimal;

import com.cafepos.demo.entity.OrderItem;

public record OrderItemResponse(
    Long id,
    Long drinkId,
    String drinkName,
    BigDecimal unitPrice,
    int quantity,
    BigDecimal lineTotal,
    String note
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
            item.getId(),
            item.getDrink().getId(),
            item.getDrinkNameSnapshot(),
            item.getUnitPriceSnapshot(),
            item.getQuantity(),
            item.getLineTotal(),
            item.getNote()
        );
    }
}

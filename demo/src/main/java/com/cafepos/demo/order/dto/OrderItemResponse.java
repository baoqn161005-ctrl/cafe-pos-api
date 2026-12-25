package com.cafepos.demo.order.dto;

import com.cafepos.demo.order.entity.OrderItem;
import java.math.BigDecimal;
import java.util.List;

// File: dto/OrderItemResponse.java
public record OrderItemResponse(
    Long drinkId,
    String drinkName,
    Long sizeId,
    String sizeName,
    BigDecimal unitPrice,
    BigDecimal toppingUnitTotal,
    int quantity,
    BigDecimal lineTotal,
    String note,
    List<OrderItemToppingResponse> toppings
) {
    public static OrderItemResponse from(OrderItem oi) {
        return new OrderItemResponse(
            oi.getDrink().getId(),
            oi.getDrinkNameSnapshot(),
            oi.getSize() != null ? oi.getSize().getId() : null,
            oi.getSizeNameSnapshot(),
            oi.getUnitPriceSnapshot(),
            oi.getToppingUnitTotal(),
            oi.getQuantity(),
            oi.getLineTotal(),
            oi.getNote(),
            oi.getToppings().stream().map(OrderItemToppingResponse::from).toList()
        );
    }
}

package com.cafepos.demo.dto;

// File: dto/OrderResponse.java
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.cafepos.demo.entity.Order;
import com.cafepos.demo.entity.OrderStatus;
import com.cafepos.demo.entity.PaymentMethod;
import com.cafepos.demo.entity.ShiftType;

public record OrderResponse(
    Long id,
    String orderCode,
    Long shiftId,
    LocalDate shiftDate,
    ShiftType shiftType,
    String createdByUsername,
    String createdByName,
    PaymentMethod paymentMethod,
    OrderStatus status,
    BigDecimal totalAmount,
    String note,
    Instant createdAt,
    Instant cancelledAt,
    List<OrderItemResponse> items,
    int shiftSessionNumber
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
            order.getId(),
            order.getOrderCode(),
            order.getShift().getId(),
            order.getShift().getShiftDate(),
            order.getShift().getShiftType(),
            order.getCreatedBy().getUsername(),
            order.getCreatedBy().getFullName(),
            order.getPaymentMethod(),
            order.getStatus(),
            order.getTotalAmount(),
            order.getNote(),
            order.getCreatedAt(),
            order.getCancelledAt(),
            order.getItems().stream().map(OrderItemResponse::from).toList(),
            order.getShift().getSessionNumber()
        );
    }
}

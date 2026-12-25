package com.cafepos.demo.order.dto;

import com.cafepos.demo.order.entity.DiscountType;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.shift.entity.ShiftType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// File: dto/OrderResponse.java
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
    int shiftSessionNumber,
    SalesChannel salesChannel,
    BigDecimal subtotalAmount,
    DiscountType discountType,
    BigDecimal discountValue,
    BigDecimal discountAmount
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
            order.getShift().getSessionNumber(),
            order.getSalesChannel(),
            order.getSubtotalAmount(),
            order.getDiscountType(),
            order.getDiscountValue(),
            order.getDiscountAmount()
        );
    }
}

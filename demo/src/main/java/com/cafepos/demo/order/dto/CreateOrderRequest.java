package com.cafepos.demo.order.dto;

import com.cafepos.demo.order.entity.DiscountType;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.entity.SalesChannel;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

// File: dto/CreateOrderRequest.java
public record CreateOrderRequest(

    @NotNull(message = "Vui lòng chọn hình thức thanh toán (CASH hoặc TRANSFER)")
    PaymentMethod paymentMethod,

    @NotEmpty(message = "Hóa đơn phải có ít nhất 1 món")
    List<@Valid OrderItemRequest> items,

    @Size(max = 255)
    String note,
    
    SalesChannel salesChannel,
    DiscountType discountType,

    @DecimalMin(value = "0", message = "Giá trị giảm giá không được âm")
    BigDecimal discountValue
) {}

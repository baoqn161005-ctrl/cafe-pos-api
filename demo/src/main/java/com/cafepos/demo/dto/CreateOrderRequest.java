package com.cafepos.demo.dto;

// File: dto/CreateOrderRequest.java
import java.util.List;

import com.cafepos.demo.entity.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
    // Tạm truyền để test; sang Chặng 4 sẽ tự lấy từ JWT
    @NotNull(message = "Thiếu mã người dùng")
    Long userId,

    @NotNull(message = "Vui lòng chọn hình thức thanh toán (CASH hoặc TRANSFER)")
    PaymentMethod paymentMethod,

    @NotEmpty(message = "Hóa đơn phải có ít nhất 1 món")
    List<@Valid OrderItemRequest> items,

    @Size(max = 255)
    String note
) {}

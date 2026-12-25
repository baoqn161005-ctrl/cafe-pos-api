package com.cafepos.demo.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

// File: dto/OrderItemRequest.java
public record OrderItemRequest(
    @NotNull(message = "Thiếu mã món nước")
    Long drinkId,

    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    @Max(value = 100, message = "Số lượng tối đa cho mỗi dòng là 100")
    int quantity,

    @Size(max = 150)
    String note,
    Long sizeId,
    List<@NotNull Long> toppingIds
) {}

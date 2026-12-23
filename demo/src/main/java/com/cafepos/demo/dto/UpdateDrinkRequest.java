package com.cafepos.demo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Trường nào bỏ trống (null) sẽ giữ nguyên giá trị cũ
public record UpdateDrinkRequest(
    Long categoryId,

    @Size(max = 120)
    String name,

    @Positive(message = "Giá bán phải lớn hơn 0")
    BigDecimal price,

    Boolean active
) {}

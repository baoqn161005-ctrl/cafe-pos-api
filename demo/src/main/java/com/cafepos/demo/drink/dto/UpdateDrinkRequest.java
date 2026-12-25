package com.cafepos.demo.drink.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Trường nào bỏ trống (null) sẽ giữ nguyên giá trị cũ
public record UpdateDrinkRequest(
    Long categoryId,

    @Size(max = 120)
    String name,

    @Positive(message = "Giá bán phải lớn hơn 0")
    BigDecimal price,

    Boolean active
) {}

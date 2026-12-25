package com.cafepos.demo.drink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateDrinkRequest(
    @NotNull(message = "Vui lòng chọn nhóm món")
    Long categoryId,

    @NotBlank(message = "Tên món không được để trống")
    @Size(max = 120)
    String name,

    @NotNull(message = "Vui lòng nhập giá bán")
    @Positive(message = "Giá bán phải lớn hơn 0")
    BigDecimal price
) {}

package com.cafepos.demo.drinksize.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record DrinkSizeRequest(
    @NotNull(message = "Vui lòng chọn món nước") Long drinkId,
    @NotBlank(message = "Vui lòng nhập tên size") @Size(max = 50) String name,
    @NotNull(message = "Vui lòng nhập giá size") @DecimalMin(value = "1000", message = "Giá size tối thiểu 1.000đ") BigDecimal price,
    @Min(0) Integer sortOrder
) {}

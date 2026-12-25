package com.cafepos.demo.dto;

// File: dto/ToppingRequest.java
import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ToppingRequest(
    @NotBlank(message = "Vui lòng nhập tên topping") @Size(max = 100) String name,
    @NotNull(message = "Vui lòng nhập giá topping") @DecimalMin(value = "0", message = "Giá topping không được âm") BigDecimal price
) {}

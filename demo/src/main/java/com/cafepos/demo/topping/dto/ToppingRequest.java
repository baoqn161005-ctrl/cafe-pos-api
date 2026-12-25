package com.cafepos.demo.topping.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// File: dto/ToppingRequest.java
public record ToppingRequest(
    @NotBlank(message = "Vui lòng nhập tên topping") @Size(max = 100) String name,
    @NotNull(message = "Vui lòng nhập giá topping") @DecimalMin(value = "0", message = "Giá topping không được âm") BigDecimal price
) {}

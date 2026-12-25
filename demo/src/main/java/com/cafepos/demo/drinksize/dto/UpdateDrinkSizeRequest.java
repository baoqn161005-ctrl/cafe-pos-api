package com.cafepos.demo.drinksize.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// File: dto/UpdateDrinkSizeRequest.java
public record UpdateDrinkSizeRequest(
    @Size(max = 50) String name,
    @DecimalMin(value = "1000", message = "Giá size tối thiểu 1.000đ") BigDecimal price,
    @Min(0) Integer sortOrder,
    Boolean active
) {}

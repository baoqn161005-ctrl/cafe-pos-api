package com.cafepos.demo.dto;

// File: dto/UpdateDrinkSizeRequest.java
import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateDrinkSizeRequest(
    @Size(max = 50) String name,
    @DecimalMin(value = "1000", message = "Giá size tối thiểu 1.000đ") BigDecimal price,
    @Min(0) Integer sortOrder,
    Boolean active
) {}

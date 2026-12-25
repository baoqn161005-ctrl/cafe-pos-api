package com.cafepos.demo.dto;

// File: dto/UpdateToppingRequest.java
import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record UpdateToppingRequest(
    @Size(max = 100) String name,
    @DecimalMin(value = "0", message = "Giá topping không được âm") BigDecimal price,
    Boolean active
) {}

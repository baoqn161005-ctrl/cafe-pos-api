package com.cafepos.demo.topping.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// File: dto/UpdateToppingRequest.java
public record UpdateToppingRequest(
    @Size(max = 100) String name,
    @DecimalMin(value = "0", message = "Giá topping không được âm") BigDecimal price,
    Boolean active
) {}

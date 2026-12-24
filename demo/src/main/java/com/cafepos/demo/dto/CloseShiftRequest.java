package com.cafepos.demo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CloseShiftRequest(
    @NotNull(message = "Vui lòng nhập số tiền mặt thực đếm trong két")
    @DecimalMin(value = "0", message = "Tiền mặt thực đếm không được âm")
    BigDecimal actualCash,
    @Size(max = 255)
    String note
) {}

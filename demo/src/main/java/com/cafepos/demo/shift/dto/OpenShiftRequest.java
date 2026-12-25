package com.cafepos.demo.shift.dto;

import com.cafepos.demo.shift.entity.ShiftType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OpenShiftRequest(

    ShiftType shiftType,
    @DecimalMin(value = "0", message = "Tiền lẻ đầu ca không được âm")
    BigDecimal openingCash,
    @Size(max = 255)
    String note
) {}

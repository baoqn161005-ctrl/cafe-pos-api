package com.cafepos.demo.dto;

import java.math.BigDecimal;

import com.cafepos.demo.entity.ShiftType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record OpenShiftRequest(

    ShiftType shiftType,
    @DecimalMin(value = "0", message = "Tiền lẻ đầu ca không được âm")
    BigDecimal openingCash,
    @Size(max = 255)
    String note
) {}

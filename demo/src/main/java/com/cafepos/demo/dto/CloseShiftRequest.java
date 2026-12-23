package com.cafepos.demo.dto;

// File: dto/CloseShiftRequest.java
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CloseShiftRequest(
    @NotNull(message = "Thiếu mã người dùng")
    Long userId,

    @Size(max = 255)
    String note
) {}

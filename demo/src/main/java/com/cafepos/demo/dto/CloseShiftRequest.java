package com.cafepos.demo.dto;

// File: dto/CloseShiftRequest.java
import jakarta.validation.constraints.Size;

public record CloseShiftRequest(

    @Size(max = 255)
    String note
) {}

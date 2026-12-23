package com.cafepos.demo.dto;

// File: dto/OpenShiftRequest.java
import com.cafepos.demo.entity.ShiftType;

import jakarta.validation.constraints.Size;

public record OpenShiftRequest(

    ShiftType shiftType,
    @Size(max = 255)
    String note
) {}

package com.cafepos.demo.dto;

// File: dto/OpenShiftRequest.java
import com.cafepos.demo.entity.ShiftType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OpenShiftRequest(
    // Tạm truyền để test; sang Chặng 4 sẽ tự lấy từ JWT
    @NotNull(message = "Thiếu mã người dùng")
    Long userId,

    // Nhân viên có thể bỏ trống (tự lấy theo assignedShift của tài khoản); Admin bắt buộc chọn
    ShiftType shiftType,

    @Size(max = 255)
    String note
) {}

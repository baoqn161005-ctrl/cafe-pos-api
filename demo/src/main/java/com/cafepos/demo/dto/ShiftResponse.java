package com.cafepos.demo.dto;

// File: dto/ShiftResponse.java
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.cafepos.demo.entity.Shift;
import com.cafepos.demo.entity.ShiftStatus;
import com.cafepos.demo.entity.ShiftType;

public record ShiftResponse(
    Long id,
    LocalDate shiftDate,
    ShiftType shiftType,
    Long userId,
    String staffUsername,
    String staffName,
    ShiftStatus status,
    Instant openedAt,
    Instant closedAt,
    int totalOrders,
    int cancelledOrders,
    BigDecimal cashRevenue,
    BigDecimal transferRevenue,
    BigDecimal totalRevenue,
    String note
) {
    public static ShiftResponse from(Shift s) {
        return new ShiftResponse(
            s.getId(),
            s.getShiftDate(),
            s.getShiftType(),
            s.getUser().getId(),
            s.getUser().getUsername(),
            s.getUser().getFullName(),
            s.getStatus(),
            s.getOpenedAt(),
            s.getClosedAt(),
            s.getTotalOrders(),
            s.getCancelledOrders(),
            s.getCashRevenue(),
            s.getTransferRevenue(),
            s.getTotalRevenue(),
            s.getNote()
        );
    }

    // Dùng khi ca đang OPEN để hiện doanh thu tạm tính theo thời gian thực
    public static ShiftResponse fromWithLiveTotals(
            Shift s,
            int totalOrders,
            int cancelledOrders,
            BigDecimal cashRevenue,
            BigDecimal transferRevenue,
            BigDecimal totalRevenue) {
        return new ShiftResponse(
            s.getId(),
            s.getShiftDate(),
            s.getShiftType(),
            s.getUser().getId(),
            s.getUser().getUsername(),
            s.getUser().getFullName(),
            s.getStatus(),
            s.getOpenedAt(),
            s.getClosedAt(),
            totalOrders,
            cancelledOrders,
            cashRevenue,
            transferRevenue,
            totalRevenue,
            s.getNote()
        );
    }
}

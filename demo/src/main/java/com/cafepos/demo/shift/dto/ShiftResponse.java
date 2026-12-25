package com.cafepos.demo.shift.dto;

import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.entity.ShiftType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// File: dto/ShiftResponse.java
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
    String note,
    BigDecimal openingCash,
    BigDecimal expectedCash,
    BigDecimal actualCash,
    BigDecimal cashDiff,
    int sessionNumber
) {
    public static ShiftResponse from(Shift s) {
        return fromWithLiveTotals(
            s,
            s.getTotalOrders(),
            s.getCancelledOrders(),
            s.getCashRevenue(),
            s.getTransferRevenue(),
            s.getTotalRevenue()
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
        BigDecimal opening = orZero(s.getOpeningCash());
        BigDecimal cashRev = orZero(cashRevenue);
        BigDecimal transferRev = orZero(transferRevenue);
        BigDecimal totalRev = orZero(totalRevenue);
        BigDecimal expected = opening.add(cashRev);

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
            cashRev,
            transferRev,
            totalRev,
            s.getNote(),
            opening,
            expected,
            s.getActualCash(),
            s.getCashDiff(),
            s.getSessionNumber()
        );
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}

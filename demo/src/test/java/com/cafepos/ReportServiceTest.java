package com.cafepos;

import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.report.ReportService;
import com.cafepos.demo.report.dto.ReportDashboardResponse;
import com.cafepos.demo.report.repository.ReportRepository;
import com.cafepos.demo.shift.entity.ShiftStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private ReportRepository reportRepository;
    @InjectMocks private ReportService reportService;

    @Test
    void dashboardAggregatesDailyHourlyAndChannelReports() {
        LocalDate date = LocalDate.of(2026, 12, 25);
        when(reportRepository.summarizeDailyOrders(date, date, List.of("OPEN", "CLOSED")))
            .thenReturn(List.<Object[]>of(new Object[] {
                date, 2L, 1L, new BigDecimal("30000"), new BigDecimal("5000"),
                new BigDecimal("15000"), new BigDecimal("10000"), new BigDecimal("25000")
            }));
        when(reportRepository.summarizeHourlyOrders(date, date, List.of("OPEN", "CLOSED")))
            .thenReturn(List.<Object[]>of(new Object[] {10, 2L, new BigDecimal("25000")}));

        ReportRepository.ChannelProjection channel = org.mockito.Mockito.mock(ReportRepository.ChannelProjection.class);
        when(channel.getSalesChannel()).thenReturn(SalesChannel.DINE_IN);
        when(channel.getOrderCount()).thenReturn(2L);
        when(channel.getTotalRevenue()).thenReturn(new BigDecimal("25000"));
        when(reportRepository.summarizeChannels(date, date, OrderStatus.PAID, List.of(ShiftStatus.OPEN, ShiftStatus.CLOSED)))
            .thenReturn(List.of(channel));
        when(reportRepository.countCupsSold(date, date, OrderStatus.PAID, List.of(ShiftStatus.OPEN, ShiftStatus.CLOSED)))
            .thenReturn(2L);
        when(reportRepository.countToppingsSold(date, date, OrderStatus.PAID, List.of(ShiftStatus.OPEN, ShiftStatus.CLOSED)))
            .thenReturn(1L);
        when(reportRepository.summarizeTopDrinks(eq(date), eq(date), eq(OrderStatus.PAID), any(), any()))
            .thenReturn(List.of());
        when(reportRepository.summarizeTopToppings(eq(date), eq(date), eq(OrderStatus.PAID), any(), any()))
            .thenReturn(List.of());

        ReportDashboardResponse dashboard = reportService.getDashboard(date, date, false, 10);

        assertEquals(2L, dashboard.totalOrders());
        assertEquals(1L, dashboard.cancelledOrders());
        assertEquals(2L, dashboard.totalCups());
        assertEquals(1L, dashboard.totalToppings());
        assertEquals(new BigDecimal("25000"), dashboard.totalRevenue());
        assertEquals(new BigDecimal("12500"), dashboard.averageOrderValue());
        assertEquals(10, dashboard.peakHour());
        assertEquals(24, dashboard.hourlySales().size());
        assertEquals(1, dashboard.dailySales().size());
        assertEquals(new BigDecimal("100.0"), dashboard.channelBreakdown().get(0).sharePercent());
    }

    @Test
    void dashboardRejectsReversedDateRange() {
        LocalDate from = LocalDate.of(2026, 12, 26);
        LocalDate to = LocalDate.of(2026, 12, 25);

        assertThrows(BadRequestException.class, () -> reportService.getDashboard(from, to, false, 10));
        org.mockito.Mockito.verifyNoInteractions(reportRepository);
    }

    @Test
    void dashboardRejectsRangeLongerThan366Days() {
        LocalDate from = LocalDate.of(2025, 12, 24);
        LocalDate to = LocalDate.of(2026, 12, 25);

        assertThrows(BadRequestException.class, () -> reportService.getDashboard(from, to, false, 10));
        verify(reportRepository, org.mockito.Mockito.never()).summarizeDailyOrders(any(), any(), any());
    }
}

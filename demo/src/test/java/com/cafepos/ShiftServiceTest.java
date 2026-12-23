package com.cafepos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import com.cafepos.demo.dto.CloseShiftRequest;
import com.cafepos.demo.dto.ShiftReportResponse;
import com.cafepos.demo.entity.*;
import com.cafepos.demo.repository.OrderItemRepository;
import com.cafepos.demo.repository.OrderRepository;
import com.cafepos.demo.repository.ShiftRepository;
import com.cafepos.demo.repository.UserRepository;
import com.cafepos.demo.service.ShiftService;

@ExtendWith(MockitoExtension.class)
class ShiftServiceTest {

    @Mock private ShiftRepository shiftRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderItemRepository orderItemRepository;

    @InjectMocks private ShiftService shiftService;

    @Test
    void closeShift_shouldCalculateCashTransferAndIgnoreCancelledOrders() {
        User staff = new User("ca_sang", "Nhân viên Ca Sáng", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);

        Shift shift = new Shift();
        ReflectionTestUtils.setField(shift, "id", 1L);
        shift.setUser(staff);
        shift.setShiftType(ShiftType.MORNING);
        shift.setShiftDate(LocalDate.of(2026, 12, 23));
        shift.setStatus(ShiftStatus.OPEN);

        Order paidCash = new Order();
        paidCash.setStatus(OrderStatus.PAID);
        paidCash.setPaymentMethod(PaymentMethod.CASH);
        paidCash.setTotalAmount(new BigDecimal("80000"));

        Order paidTransfer = new Order();
        paidTransfer.setStatus(OrderStatus.PAID);
        paidTransfer.setPaymentMethod(PaymentMethod.TRANSFER);
        paidTransfer.setTotalAmount(new BigDecimal("35000"));

        Order cancelledCash = new Order();
        cancelledCash.setStatus(OrderStatus.CANCELLED);
        cancelledCash.setPaymentMethod(PaymentMethod.CASH);
        cancelledCash.setTotalAmount(new BigDecimal("50000"));

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(shift));
        when(orderRepository.findByShiftId(1L)).thenReturn(List.of(paidCash, paidTransfer, cancelledCash));
        when(shiftRepository.save(any(Shift.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderItemRepository.summarizeDrinkSalesByShift(1L, OrderStatus.PAID)).thenReturn(List.of(
            projection(2L, "Cà phê sữa đá", new BigDecimal("25000"), 2L, new BigDecimal("50000")),
            projection(4L, "Trà sữa truyền thống", new BigDecimal("30000"), 1L, new BigDecimal("30000")),
            projection(8L, "Trà đào cam sả", new BigDecimal("35000"), 1L, new BigDecimal("35000"))
        ));

        ShiftReportResponse report = shiftService.closeShift(1L, 2L, new CloseShiftRequest("Giao ca"));

        assertEquals(ShiftStatus.CLOSED, report.shift().status());
        assertEquals(2, report.shift().totalOrders());
        assertEquals(1, report.shift().cancelledOrders());
        assertEquals(0, new BigDecimal("80000").compareTo(report.shift().cashRevenue()));
        assertEquals(0, new BigDecimal("35000").compareTo(report.shift().transferRevenue()));
        assertEquals(0, new BigDecimal("115000").compareTo(report.shift().totalRevenue()));
        assertEquals(4L, report.totalCups());
        assertEquals(3, report.drinkSummaries().size());
    }

    private OrderItemRepository.DrinkSalesProjection projection(
            Long drinkId, String name, BigDecimal price, Long qty, BigDecimal total) {
        return new OrderItemRepository.DrinkSalesProjection() {
            @Override public Long getDrinkId() { return drinkId; }
            @Override public String getDrinkName() { return name; }
            @Override public BigDecimal getUnitPrice() { return price; }
            @Override public Long getQuantitySold() { return qty; }
            @Override public BigDecimal getTotalAmount() { return total; }
        };
    }
}

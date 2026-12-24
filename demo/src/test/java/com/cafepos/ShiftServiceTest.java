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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.cafepos.demo.dto.CloseShiftRequest;
import com.cafepos.demo.dto.ShiftReportResponse;
import com.cafepos.demo.entity.Order;
import com.cafepos.demo.entity.OrderStatus;
import com.cafepos.demo.entity.PaymentMethod;
import com.cafepos.demo.entity.Role;
import com.cafepos.demo.entity.Shift;
import com.cafepos.demo.entity.ShiftStatus;
import com.cafepos.demo.entity.ShiftType;
import com.cafepos.demo.entity.User;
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

    private Shift setupShiftWithMixedOrders(BigDecimal openingCash) {
        User staff = new User("ca_sang", "Nhan vien Ca Sang", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);

        Shift shift = new Shift();
        ReflectionTestUtils.setField(shift, "id", 1L);
        shift.setUser(staff);
        shift.setShiftType(ShiftType.MORNING);
        shift.setShiftDate(LocalDate.of(2026, 12, 23));
        shift.setStatus(ShiftStatus.OPEN);
        shift.setOpeningCash(openingCash);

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
            projection(2L, "Cafe sua da", new BigDecimal("25000"), 2L, new BigDecimal("50000")),
            projection(4L, "Tra sua truyen thong", new BigDecimal("30000"), 1L, new BigDecimal("30000")),
            projection(8L, "Tra dao cam sa", new BigDecimal("35000"), 1L, new BigDecimal("35000"))
        ));
        return shift;
    }

    @Test
    void closeShift_shouldMatchCashWhenActualEqualsExpected() {
        setupShiftWithMixedOrders(new BigDecimal("200000"));

        ShiftReportResponse report = shiftService.closeShift(
            1L, 2L, new CloseShiftRequest(new BigDecimal("280000"), "Giao ca"));

        assertEquals(ShiftStatus.CLOSED, report.shift().status());
        assertEquals(2, report.shift().totalOrders());
        assertEquals(1, report.shift().cancelledOrders());
        assertEquals(0, new BigDecimal("80000").compareTo(report.shift().cashRevenue()));
        assertEquals(0, new BigDecimal("35000").compareTo(report.shift().transferRevenue()));
        assertEquals(0, new BigDecimal("115000").compareTo(report.shift().totalRevenue()));
        assertEquals(0, new BigDecimal("280000").compareTo(report.shift().expectedCash()));
        assertEquals(0, BigDecimal.ZERO.compareTo(report.shift().cashDiff()));
        assertEquals(4L, report.totalCups());
    }

    @Test
    void closeShift_shouldCalculatePositiveDiffWhenCashOver() {
        setupShiftWithMixedOrders(new BigDecimal("200000"));

        ShiftReportResponse report = shiftService.closeShift(
            1L, 2L, new CloseShiftRequest(new BigDecimal("300000"), "Thua 20k"));

        assertEquals(0, new BigDecimal("20000").compareTo(report.shift().cashDiff()));
    }

    @Test
    void closeShift_shouldCalculateNegativeDiffWhenCashShort() {
        setupShiftWithMixedOrders(new BigDecimal("200000"));

        ShiftReportResponse report = shiftService.closeShift(
            1L, 2L, new CloseShiftRequest(new BigDecimal("265000"), "Thieu 15k"));

        assertEquals(0, new BigDecimal("-15000").compareTo(report.shift().cashDiff()));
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

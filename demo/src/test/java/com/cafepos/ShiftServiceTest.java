package com.cafepos;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.entity.DiscountType;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.order.repository.OrderItemRepository;
import com.cafepos.demo.order.repository.OrderItemToppingRepository;
import com.cafepos.demo.order.repository.OrderRepository;
import com.cafepos.demo.shift.ShiftService;
import com.cafepos.demo.shift.dto.CloseShiftRequest;
import com.cafepos.demo.shift.dto.OpenShiftRequest;
import com.cafepos.demo.shift.dto.ShiftReportResponse;
import com.cafepos.demo.shift.dto.ShiftResponse;
import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.shift.repository.ShiftRepository;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShiftServiceTest {

    @Mock private ShiftRepository shiftRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private OrderItemToppingRepository orderItemToppingRepository;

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
        paidCash.setSalesChannel(SalesChannel.DINE_IN);
        paidCash.setSubtotalAmount(new BigDecimal("90000"));
        paidCash.setDiscountType(DiscountType.FIXED);
        paidCash.setDiscountValue(new BigDecimal("10000"));
        paidCash.setDiscountAmount(new BigDecimal("10000"));
        paidCash.setTotalAmount(new BigDecimal("80000"));

        Order paidTransfer = new Order();
        paidTransfer.setStatus(OrderStatus.PAID);
        paidTransfer.setPaymentMethod(PaymentMethod.TRANSFER);
        paidTransfer.setSalesChannel(SalesChannel.APP);
        paidTransfer.setSubtotalAmount(new BigDecimal("35000"));
        paidTransfer.setDiscountAmount(BigDecimal.ZERO);
        paidTransfer.setTotalAmount(new BigDecimal("35000"));

        Order cancelledCash = new Order();
        cancelledCash.setStatus(OrderStatus.CANCELLED);
        cancelledCash.setPaymentMethod(PaymentMethod.CASH);
        cancelledCash.setSalesChannel(SalesChannel.TAKEAWAY);
        cancelledCash.setSubtotalAmount(new BigDecimal("50000"));
        cancelledCash.setDiscountType(DiscountType.FIXED);
        cancelledCash.setDiscountValue(new BigDecimal("10000"));
        cancelledCash.setDiscountAmount(new BigDecimal("10000"));
        cancelledCash.setTotalAmount(new BigDecimal("40000"));

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(shift));
        when(orderRepository.findByShiftId(1L)).thenReturn(List.of(paidCash, paidTransfer, cancelledCash));
        when(shiftRepository.save(any(Shift.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderItemRepository.summarizeDrinkSalesByShift(1L, OrderStatus.PAID)).thenReturn(List.of(
            projection(2L, "Cafe sua da", null, new BigDecimal("25000"), 2L, new BigDecimal("50000")),
            projection(4L, "Tra sua truyen thong", "L", new BigDecimal("30000"), 1L, new BigDecimal("30000")),
            projection(8L, "Tra dao cam sa", "M", new BigDecimal("25000"), 1L, new BigDecimal("25000"))
        ));
        when(orderItemToppingRepository.summarizeToppingSalesByShift(1L, OrderStatus.PAID)).thenReturn(List.of(
            toppingProjection(1L, "Tran chau den", new BigDecimal("5000"), 4L, new BigDecimal("20000"))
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
        assertEquals(4L, report.totalToppings());
        assertEquals(3, report.drinkSummaries().size());
        assertEquals(1, report.toppingSummaries().size());
        assertEquals(0, new BigDecimal("105000").compareTo(report.drinkSummaries().stream()
            .map(summary -> summary.totalAmount()).reduce(BigDecimal.ZERO, BigDecimal::add)));
        assertEquals(0, new BigDecimal("20000").compareTo(report.toppingSummaries().get(0).totalAmount()));
        assertEquals(0, new BigDecimal("125000").compareTo(report.subtotalRevenue()));
        assertEquals(0, new BigDecimal("10000").compareTo(report.totalDiscount()));
        assertEquals(2, report.channelSummaries().size());
        assertEquals(SalesChannel.DINE_IN, report.channelSummaries().get(0).salesChannel());
        assertEquals(SalesChannel.APP, report.channelSummaries().get(1).salesChannel());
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

    @Test
    void openShift_shouldAllowReopeningSameShiftTypeWithIncrementedSessionNumber() {
        User staff = new User("ca_sang", "Nhân viên Ca Sáng", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN)).thenReturn(Optional.empty());
        when(shiftRepository.findMaxSessionNumber(any(LocalDate.class), eq(ShiftType.MORNING))).thenReturn(1);
        when(shiftRepository.save(any(Shift.class))).thenAnswer(inv -> {
            Shift shift = inv.getArgument(0);
            ReflectionTestUtils.setField(shift, "id", 2L);
            return shift;
        });

        ShiftResponse response = shiftService.openShift(
            2L, new OpenShiftRequest(null, new BigDecimal("200000"), "Mở lại sau khi đóng nhầm"));

        assertEquals(ShiftType.MORNING, response.shiftType());
        assertEquals(2, response.sessionNumber());
        assertEquals(ShiftStatus.OPEN, response.status());
    }

    @Test
    void openShift_shouldStillRejectWhenAnotherShiftIsCurrentlyOpen() {
        User staff = new User("ca_sang", "Nhân viên Ca Sáng", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);

        Shift active = new Shift();
        active.setShiftType(ShiftType.MORNING);
        active.setShiftDate(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        active.setStatus(ShiftStatus.OPEN);

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN)).thenReturn(Optional.of(active));

        assertThrows(ConflictException.class, () ->
            shiftService.openShift(2L, new OpenShiftRequest(null, BigDecimal.ZERO, null)));
        verify(shiftRepository, never()).save(any());
    }

    private OrderItemRepository.DrinkSalesProjection projection(
            Long drinkId, String name, String sizeName, BigDecimal price, Long qty, BigDecimal total) {
        return new OrderItemRepository.DrinkSalesProjection() {
            @Override public Long getDrinkId() { return drinkId; }
            @Override public String getDrinkName() { return name; }
            @Override public String getSizeName() { return sizeName; }
            @Override public BigDecimal getUnitPrice() { return price; }
            @Override public Long getQuantitySold() { return qty; }
            @Override public BigDecimal getTotalAmount() { return total; }
        };
    }

    private OrderItemToppingRepository.ToppingSalesProjection toppingProjection(
            Long toppingId, String name, BigDecimal price, Long qty, BigDecimal total) {
        return new OrderItemToppingRepository.ToppingSalesProjection() {
            @Override public Long getToppingId() { return toppingId; }
            @Override public String getToppingName() { return name; }
            @Override public BigDecimal getUnitPrice() { return price; }
            @Override public Long getQuantitySold() { return qty; }
            @Override public BigDecimal getTotalAmount() { return total; }
        };
    }
}

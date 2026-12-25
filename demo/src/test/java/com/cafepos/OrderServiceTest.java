package com.cafepos;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.category.entity.Category;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import com.cafepos.demo.drinksize.repository.DrinkSizeRepository;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.order.OrderService;
import com.cafepos.demo.order.dto.CreateOrderRequest;
import com.cafepos.demo.order.dto.OrderItemRequest;
import com.cafepos.demo.order.dto.OrderResponse;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderItem;
import com.cafepos.demo.order.entity.OrderItemTopping;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.entity.DiscountType;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.order.repository.OrderRepository;
import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.shift.repository.ShiftRepository;
import com.cafepos.demo.topping.entity.Topping;
import com.cafepos.demo.topping.repository.ToppingRepository;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ShiftRepository shiftRepository;
    @Mock private DrinkRepository drinkRepository;
    @Mock private DrinkSizeRepository drinkSizeRepository;
    @Mock private ToppingRepository toppingRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private OrderService orderService;

    private User staff;
    private Shift openShift;
    private Drink milkCoffee;

    @BeforeEach
    void setUp() {
        staff = new User("ca_sang", "Nhân viên Ca Sáng", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);

        openShift = new Shift();
        ReflectionTestUtils.setField(openShift, "id", 1L);
        openShift.setUser(staff);
        openShift.setShiftType(ShiftType.MORNING);
        openShift.setShiftDate(LocalDate.of(2026, 12, 23));
        openShift.setStatus(ShiftStatus.OPEN);

        Category cat = new Category("Cà phê", 1);
        ReflectionTestUtils.setField(cat, "id", 1L);

        milkCoffee = new Drink(cat, "Cà phê sữa đá", new BigDecimal("25000"), true);
        ReflectionTestUtils.setField(milkCoffee, "id", 2L);
    }

    @Test
    void createOrder_shouldSnapshotPriceEvenAfterDrinkPriceChanges() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH, List.of(new OrderItemRequest(2L, 2, null, null, List.of())), null, null, null, null);
        OrderResponse res = orderService.createOrder(2L, req, null);

        // Đổi giá món sau khi bán xong
        milkCoffee.setPrice(new BigDecimal("30000"));

        assertEquals(0, new BigDecimal("50000").compareTo(res.totalAmount()));
        assertEquals(0, new BigDecimal("25000").compareTo(res.items().get(0).unitPrice()));
    }

    @Test
    void createOrder_shouldReturnExistingOrderForDuplicateIdempotencyKey() {
        Order existing = new Order();
        ReflectionTestUtils.setField(existing, "id", 99L);
        existing.setOrderCode("HD-20261223-ABC123");
        existing.setShift(openShift);
        existing.setCreatedBy(staff);
        existing.setPaymentMethod(PaymentMethod.CASH);
        existing.setStatus(OrderStatus.PAID);
        existing.setTotalAmount(new BigDecimal("25000"));

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(orderRepository.findByIdempotencyKeyWithDetails("dup-key-1")).thenReturn(Optional.of(existing));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH, List.of(new OrderItemRequest(2L, 1, null, null, List.of())), null, null, null, null);
        OrderResponse res = orderService.createOrder(2L, req, "dup-key-1");

        assertEquals(99L, res.id());
        assertEquals("HD-20261223-ABC123", res.orderCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_shouldSnapshotSizeAndToppingsWhenPricesChangeLater() {
        DrinkSize sizeL = new DrinkSize(milkCoffee, "L", new BigDecimal("35000"), 2, true);
        ReflectionTestUtils.setField(sizeL, "id", 10L);
        Topping pearl = new Topping("Tran chau den", new BigDecimal("5000"), true);
        ReflectionTestUtils.setField(pearl, "id", 20L);

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of(sizeL));
        when(drinkSizeRepository.findAllByIdInWithDrink(any())).thenReturn(List.of(sizeL));
        when(toppingRepository.findAllById(any())).thenReturn(List.of(pearl));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH,
            List.of(new OrderItemRequest(2L, 2, null, 10L, List.of(20L))),
            null, null, null, null
        );
        OrderResponse res = orderService.createOrder(2L, req, null);

        sizeL.setPrice(new BigDecimal("42000"));
        pearl.setPrice(new BigDecimal("8000"));

        assertEquals(0, new BigDecimal("80000").compareTo(res.totalAmount()));
        assertEquals("L", res.items().get(0).sizeName());
        assertEquals(0, new BigDecimal("35000").compareTo(res.items().get(0).unitPrice()));
        assertEquals(0, new BigDecimal("5000").compareTo(res.items().get(0).toppingUnitTotal()));
        assertEquals(0, new BigDecimal("5000").compareTo(res.items().get(0).toppings().get(0).unitPrice()));
    }

    @Test
    void createOrder_shouldRejectMissingSizeWhenDrinkHasActiveSizes() {
        DrinkSize sizeM = new DrinkSize(milkCoffee, "M", new BigDecimal("25000"), 1, true);
        ReflectionTestUtils.setField(sizeM, "id", 11L);

        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of(sizeM));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH,
            List.of(new OrderItemRequest(2L, 1, null, null, List.of())),
            null, null, null, null
        );

        assertThrows(BadRequestException.class, () -> orderService.createOrder(2L, req, null));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_shouldRejectWhenShiftIsClosed() {
        openShift.setStatus(ShiftStatus.CLOSED);
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(orderRepository.findShiftIdByOrderId(10L)).thenReturn(Optional.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));

        assertThrows(ConflictException.class, () -> orderService.cancelOrder(10L, 2L));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_shouldApplyPercentDiscountAndStoreGrossSubtotal() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH,
            List.of(new OrderItemRequest(2L, 2, null, null, List.of())),
            null,
            SalesChannel.TAKEAWAY,
            DiscountType.PERCENT,
            new BigDecimal("10")
        );
        OrderResponse res = orderService.createOrder(2L, req, null);

        assertEquals(SalesChannel.TAKEAWAY, res.salesChannel());
        assertEquals(0, new BigDecimal("50000").compareTo(res.subtotalAmount()));
        assertEquals(0, new BigDecimal("5000").compareTo(res.discountAmount()));
        assertEquals(0, new BigDecimal("45000").compareTo(res.totalAmount()));
    }

    @Test
    void createOrder_shouldApplyFixedDiscountWithAppChannel() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.TRANSFER,
            List.of(new OrderItemRequest(2L, 2, null, null, List.of())),
            "Voucher App",
            SalesChannel.APP,
            DiscountType.FIXED,
            new BigDecimal("15000")
        );
        OrderResponse res = orderService.createOrder(2L, req, null);

        assertEquals(SalesChannel.APP, res.salesChannel());
        assertEquals(0, new BigDecimal("50000").compareTo(res.subtotalAmount()));
        assertEquals(0, new BigDecimal("15000").compareTo(res.discountAmount()));
        assertEquals(0, new BigDecimal("35000").compareTo(res.totalAmount()));
    }

    @Test
    void createOrder_shouldAllowHundredPercentDiscountWithZeroTotal() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH,
            List.of(new OrderItemRequest(2L, 1, null, null, List.of())),
            "Mời khách",
            SalesChannel.DINE_IN,
            DiscountType.PERCENT,
            new BigDecimal("100")
        );
        OrderResponse res = orderService.createOrder(2L, req, null);

        assertEquals(0, new BigDecimal("25000").compareTo(res.discountAmount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res.totalAmount()));
    }

    @Test
    void createOrder_shouldRejectInvalidDiscounts() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(shiftRepository.findIdsByStatus(ShiftStatus.OPEN)).thenReturn(List.of(1L));
        when(shiftRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(openShift));
        when(drinkRepository.findAllByIdInWithCategory(any())).thenReturn(List.of(milkCoffee));
        when(drinkSizeRepository.findActiveByDrinkIdIn(any())).thenReturn(List.of());

        List<OrderItemRequest> items = List.of(new OrderItemRequest(2L, 1, null, null, List.of()));

        assertThrows(BadRequestException.class, () -> orderService.createOrder(
            2L, new CreateOrderRequest(PaymentMethod.CASH, items, null, null, DiscountType.PERCENT,
                new BigDecimal("105")), null));
        assertThrows(BadRequestException.class, () -> orderService.createOrder(
            2L, new CreateOrderRequest(PaymentMethod.CASH, items, null, null, DiscountType.FIXED,
                new BigDecimal("30000")), null));
        assertThrows(BadRequestException.class, () -> orderService.createOrder(
            2L, new CreateOrderRequest(PaymentMethod.CASH, items, null, null, null,
                new BigDecimal("5000")), null));
        assertThrows(BadRequestException.class, () -> orderService.createOrder(
            2L, new CreateOrderRequest(PaymentMethod.CASH, items, null, null, DiscountType.FIXED,
                null), null));

        verify(orderRepository, never()).save(any());
    }
}

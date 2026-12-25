package com.cafepos;

import com.cafepos.demo.DemoApplication;
import com.cafepos.demo.category.entity.Category;
import com.cafepos.demo.category.repository.CategoryRepository;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import com.cafepos.demo.drinksize.repository.DrinkSizeRepository;
import com.cafepos.demo.order.OrderService;
import com.cafepos.demo.order.dto.CreateOrderRequest;
import com.cafepos.demo.order.dto.OrderItemRequest;
import com.cafepos.demo.order.dto.OrderResponse;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderItem;
import com.cafepos.demo.order.entity.OrderItemTopping;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.repository.OrderRepository;
import com.cafepos.demo.shift.ShiftService;
import com.cafepos.demo.shift.dto.CloseShiftRequest;
import com.cafepos.demo.shift.dto.ShiftReportResponse;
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
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = DemoApplication.class)
class OrderConcurrencyTest {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    static {
        // PostgreSQL rejects the JVM's legacy Asia/Saigon timezone ID.
        TimeZone.setDefault(TimeZone.getTimeZone(VN));
    }

    @Autowired private OrderService orderService;
    @Autowired private ShiftService shiftService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ShiftRepository shiftRepository;
    @Autowired private DrinkRepository drinkRepository;
    @Autowired private DrinkSizeRepository drinkSizeRepository;
    @Autowired private ToppingRepository toppingRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;

    private Long testUserId;
    private Long testCategoryId;
    private Long testDrinkId;
    private Long testShiftId;

    @BeforeEach
    void setUp() {
        if (shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN).isPresent()) {
            fail("Đang có ca OPEN trong cafe_pos_db — hãy đóng ca hiện tại trước khi chạy OrderConcurrencyTest.");
        }

        User user = userRepository.save(new User(
            "test_" + UUID.randomUUID().toString().substring(0, 8),
            "Test Staff",
            "encoded-hash",
            Role.STAFF,
            ShiftType.MORNING
        ));
        Category category = categoryRepository.save(new Category(
            "Cat_" + UUID.randomUUID().toString().substring(0, 8), 99));
        Drink drink = drinkRepository.save(new Drink(
            category, "Test Coffee", new BigDecimal("25000"), true));

        Shift shift = new Shift();
        shift.setUser(user);
        shift.setShiftType(ShiftType.MORNING);
        shift.setShiftDate(LocalDate.now(VN).plusYears(10));
        shift.setStatus(ShiftStatus.OPEN);
        shift = shiftRepository.save(shift);

        testUserId = user.getId();
        testCategoryId = category.getId();
        testDrinkId = drink.getId();
        testShiftId = shift.getId();
    }

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll(orderRepository.findByShiftId(testShiftId));
        shiftRepository.deleteById(testShiftId);
        drinkRepository.deleteById(testDrinkId);
        categoryRepository.deleteById(testCategoryId);
        userRepository.deleteById(testUserId);
    }

    @Test
    void fiveConcurrentRequestsWithSameIdempotencyKey_shouldCreateOnlyOneOrder() throws InterruptedException {
        int threads = 5;
        String sharedKey = "idem-" + UUID.randomUUID();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        Set<Long> returnedOrderIds = ConcurrentHashMap.newKeySet();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH, List.of(new OrderItemRequest(testDrinkId, 1, null, null, List.of())), null,
            null, null, null);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    OrderResponse res = orderService.createOrder(testUserId, req, sharedKey);
                    returnedOrderIds.add(res.id());
                } catch (Throwable ex) {
                    errors.add(ex);
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        boolean finished = done.await(15, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertTrue(finished, "Các luồng test bị quá thời gian chờ");
        assertTrue(errors.isEmpty(), "Có lỗi ngoài dự kiến: " + errors);
        assertEquals(1, returnedOrderIds.size(), "Cả 5 request cùng key phải trả về đúng 1 mã hóa đơn");
        assertEquals(1, orderRepository.findByShiftId(testShiftId).size());
    }

    @Test
    void priceChangeMidShift_shouldKeepOldBillSnapshotAndSplitReportRows() {
        CreateOrderRequest req = new CreateOrderRequest(
            PaymentMethod.CASH, List.of(new OrderItemRequest(testDrinkId, 2, null, null, List.of())), null,
            null, null, null);
        OrderResponse first = orderService.createOrder(testUserId, req, null);

        Drink drink = drinkRepository.findById(testDrinkId).orElseThrow();
        drink.setPrice(new BigDecimal("30000"));
        drinkRepository.save(drink);

        CreateOrderRequest req2 = new CreateOrderRequest(
            PaymentMethod.TRANSFER, List.of(new OrderItemRequest(testDrinkId, 1, null, null, List.of())), null,
            null, null, null);
        OrderResponse second = orderService.createOrder(testUserId, req2, null);

        assertEquals(0, new BigDecimal("50000").compareTo(first.totalAmount()));
        assertEquals(0, new BigDecimal("30000").compareTo(second.totalAmount()));

        ShiftReportResponse report = shiftService.closeShift(
            testShiftId, testUserId, new CloseShiftRequest(new BigDecimal("50000"), "End"));
        assertEquals(0, BigDecimal.ZERO.compareTo(report.shift().cashDiff()));
        assertEquals(0, new BigDecimal("80000").compareTo(report.shift().totalRevenue()));
        assertEquals(3L, report.totalCups());
        assertEquals(2, report.drinkSummaries().size());
    }

    @Test
    void sizeAndToppingPriceChangeMidShift_shouldKeepOldBillAndReconcileReportTotals() {
        Drink drink = drinkRepository.findById(testDrinkId).orElseThrow();
        DrinkSize sizeL = drinkSizeRepository.save(
            new DrinkSize(drink, "L", new BigDecimal("35000"), 1, true));
        Topping topping = toppingRepository.save(new Topping(
            "Top_" + UUID.randomUUID().toString().substring(0, 6), new BigDecimal("5000"), true));

        try {
            OrderResponse first = orderService.createOrder(
                testUserId,
                new CreateOrderRequest(PaymentMethod.CASH, List.of(new OrderItemRequest(
                    testDrinkId, 1, null, sizeL.getId(), List.of(topping.getId()))), null, null, null, null),
                null
            );

            sizeL.setPrice(new BigDecimal("40000"));
            drinkSizeRepository.save(sizeL);
            topping.setPrice(new BigDecimal("8000"));
            toppingRepository.save(topping);

            OrderResponse second = orderService.createOrder(
                testUserId,
                new CreateOrderRequest(PaymentMethod.TRANSFER, List.of(new OrderItemRequest(
                    testDrinkId, 1, null, sizeL.getId(), List.of(topping.getId()))), null, null, null, null),
                null
            );

            assertEquals(0, new BigDecimal("40000").compareTo(first.totalAmount()));
            assertEquals(0, new BigDecimal("48000").compareTo(second.totalAmount()));

            ShiftReportResponse report = shiftService.closeShift(
                testShiftId, testUserId, new CloseShiftRequest(new BigDecimal("40000"), "End"));
            assertEquals(0, new BigDecimal("88000").compareTo(report.shift().totalRevenue()));
            assertEquals(2L, report.totalCups());
            assertEquals(2L, report.totalToppings());
            assertEquals(2, report.drinkSummaries().size());
            assertEquals(2, report.toppingSummaries().size());
        } finally {
            orderRepository.deleteAll(orderRepository.findByShiftId(testShiftId));
            drinkSizeRepository.deleteById(sizeL.getId());
            toppingRepository.deleteById(topping.getId());
        }
    }
}

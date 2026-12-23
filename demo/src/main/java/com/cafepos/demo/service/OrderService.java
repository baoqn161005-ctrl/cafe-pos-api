package com.cafepos.demo.service;

// File: service/OrderService.java
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cafepos.demo.dto.CreateOrderRequest;
import com.cafepos.demo.dto.OrderItemRequest;
import com.cafepos.demo.dto.OrderResponse;
import com.cafepos.demo.entity.Drink;
import com.cafepos.demo.entity.Order;
import com.cafepos.demo.entity.OrderItem;
import com.cafepos.demo.entity.OrderStatus;
import com.cafepos.demo.entity.Role;
import com.cafepos.demo.entity.Shift;
import com.cafepos.demo.entity.ShiftStatus;
import com.cafepos.demo.entity.User;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.repository.DrinkRepository;
import com.cafepos.demo.repository.OrderRepository;
import com.cafepos.demo.repository.ShiftRepository;
import com.cafepos.demo.repository.UserRepository;

@Service
public class OrderService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;
    private final ShiftRepository shiftRepository;
    private final DrinkRepository drinkRepository;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            ShiftRepository shiftRepository,
            DrinkRepository drinkRepository,
            UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.shiftRepository = shiftRepository;
        this.drinkRepository = drinkRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest req) {
        User user = userRepository.findById(req.userId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng id: " + req.userId()));
        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản đã bị vô hiệu hóa");
        }

        Shift openShift = shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN)
            .orElseThrow(() -> new ConflictException("Hiện chưa có ca nào đang mở. Vui lòng mở ca trước khi bán hàng"));

        if (user.getRole() != Role.ADMIN && !openShift.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException(
                "Chỉ tài khoản đang giữ ca " + openShift.getShiftType() + " (hoặc Quản lý) mới được tạo đơn"
            );
        }

        Set<Long> drinkIds = req.items().stream()
            .map(OrderItemRequest::drinkId)
            .collect(Collectors.toSet());

        Map<Long, Drink> drinkMap = drinkRepository.findAllByIdInWithCategory(drinkIds).stream()
            .collect(Collectors.toMap(Drink::getId, Function.identity()));

        Order order = new Order();
        order.setOrderCode(generateOrderCode());
        order.setShift(openShift);
        order.setCreatedBy(user);
        order.setPaymentMethod(req.paymentMethod());
        order.setStatus(OrderStatus.PAID); // Bấm thanh toán là lưu thẳng Đã thanh toán
        order.setNote(trimToNull(req.note()));

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemReq : req.items()) {
            Drink drink = drinkMap.get(itemReq.drinkId());
            if (drink == null) {
                throw new NotFoundException("Không tìm thấy món nước id: " + itemReq.drinkId());
            }
            if (!drink.isActive()) {
                throw new ConflictException("Món '" + drink.getName() + "' đang tạm ngưng bán");
            }
            if (!drink.getCategory().isActive()) {
                throw new ConflictException("Nhóm món '" + drink.getCategory().getName() + "' đang tạm ngưng bán");
            }

            BigDecimal unitPrice = drink.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity()));

            OrderItem item = new OrderItem();
            item.setDrink(drink);
            item.setDrinkNameSnapshot(drink.getName());   // Chốt cứng tên món lúc bán
            item.setUnitPriceSnapshot(unitPrice);         // Chốt cứng giá món lúc bán
            item.setQuantity(itemReq.quantity());
            item.setLineTotal(lineTotal);
            item.setNote(trimToNull(itemReq.note()));

            order.addItem(item);
            totalAmount = totalAmount.add(lineTotal);
        }

        order.setTotalAmount(totalAmount);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(Long shiftId) {
        Long targetShiftId = shiftId;
        if (targetShiftId == null) {
            Shift openShift = shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN)
                .orElseThrow(() -> new NotFoundException("Hiện chưa có ca nào đang mở. Vui lòng truyền shiftId để xem ca cũ"));
            targetShiftId = openShift.getId();
        } else if (!shiftRepository.existsById(targetShiftId)) {
            throw new NotFoundException("Không tìm thấy ca làm id: " + targetShiftId);
        }

        return orderRepository.findByShiftIdWithDetails(targetShiftId).stream()
            .map(OrderResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long orderId) {
        Order order = orderRepository.findByIdWithDetails(orderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn id: " + orderId));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng id: " + userId));

        Order order = orderRepository.findByIdWithDetails(orderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn id: " + orderId));

        if (order.getShift().getStatus() == ShiftStatus.CLOSED) {
            throw new ConflictException("Ca làm việc đã đóng, không thể hủy hóa đơn thuộc ca này");
        }
        if (user.getRole() != Role.ADMIN && !order.getShift().getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Bạn không có quyền hủy hóa đơn của ca khác");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Hóa đơn này đã bị hủy trước đó");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        return OrderResponse.from(orderRepository.save(order));
    }

    private String generateOrderCode() {
        String datePart = LocalDate.now(SHOP_ZONE).format(ORDER_DATE_FORMAT);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        return "HD-" + datePart + "-" + randomPart;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

package com.cafepos.demo.order;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import com.cafepos.demo.drinksize.repository.DrinkSizeRepository;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.order.dto.CreateOrderRequest;
import com.cafepos.demo.order.dto.OrderItemRequest;
import com.cafepos.demo.order.dto.OrderResponse;
import com.cafepos.demo.order.entity.DiscountType;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderItem;
import com.cafepos.demo.order.entity.OrderItemTopping;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.order.repository.OrderRepository;
import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.repository.ShiftRepository;
import com.cafepos.demo.topping.entity.Topping;
import com.cafepos.demo.topping.repository.ToppingRepository;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// File: service/OrderService.java
@Service
public class OrderService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal HIGH_DISCOUNT_AMOUNT = new BigDecimal("50000");

    private final OrderRepository orderRepository;
    private final ShiftRepository shiftRepository;
    private final DrinkRepository drinkRepository;
    private final DrinkSizeRepository drinkSizeRepository;
    private final ToppingRepository toppingRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public OrderService(
            OrderRepository orderRepository,
            ShiftRepository shiftRepository,
            DrinkRepository drinkRepository,
            DrinkSizeRepository drinkSizeRepository,
            ToppingRepository toppingRepository,
            UserRepository userRepository,
            AuditLogService auditLogService) {
        this.orderRepository = orderRepository;
        this.shiftRepository = shiftRepository;
        this.drinkRepository = drinkRepository;
        this.drinkSizeRepository = drinkSizeRepository;
        this.toppingRepository = toppingRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest req, String idempotencyKey) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng id: " + userId));
        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản đã bị vô hiệu hóa");
        }

        String normalizedKey = trimToNull(idempotencyKey);
        if (normalizedKey != null && normalizedKey.length() > 64) {
            throw new BadRequestException("Idempotency-Key tối đa 64 ký tự");
        }

        // Lần 1: chặn request gửi lại muộn (kể cả khi ca đó đã đóng)
        if (normalizedKey != null) {
            Optional<OrderResponse> existing = findExistingByIdempotencyKey(normalizedKey, user);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        Long openShiftId = shiftRepository.findIdsByStatus(ShiftStatus.OPEN).stream()
            .findFirst()
            .orElseThrow(() -> new ConflictException("Hiện chưa có ca nào đang mở. Vui lòng mở ca trước khi bán hàng"));

        Shift openShift = shiftRepository.findByIdForUpdate(openShiftId)
            .orElseThrow(() -> new ConflictException("Hiện chưa có ca nào đang mở"));

        if (openShift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Ca làm việc vừa được đóng, không thể tạo thêm hóa đơn");
        }

        // Lần 2: chặn trường hợp 2 request trùng key đến cùng tích tắc (request sau vừa chờ xong khóa)
        if (normalizedKey != null) {
            Optional<OrderResponse> existing = findExistingByIdempotencyKey(normalizedKey, user);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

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

        Map<Long, List<DrinkSize>> activeSizesByDrinkId = drinkSizeRepository.findActiveByDrinkIdIn(drinkIds).stream()
            .collect(Collectors.groupingBy(ds -> ds.getDrink().getId()));

        Set<Long> requestedSizeIds = req.items().stream()
            .map(OrderItemRequest::sizeId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, DrinkSize> requestedSizeMap = requestedSizeIds.isEmpty()
            ? Map.of()
            : drinkSizeRepository.findAllByIdInWithDrink(requestedSizeIds).stream()
                .collect(Collectors.toMap(DrinkSize::getId, Function.identity()));

        Set<Long> requestedToppingIds = req.items().stream()
            .filter(i -> i.toppingIds() != null)
            .flatMap(i -> i.toppingIds().stream())
            .collect(Collectors.toSet());
        Map<Long, Topping> toppingMap = requestedToppingIds.isEmpty()
            ? Map.of()
            : toppingRepository.findAllById(requestedToppingIds).stream()
                .collect(Collectors.toMap(Topping::getId, Function.identity()));

        Order order = new Order();
        order.setOrderCode(generateOrderCode());
        order.setShift(openShift);
        order.setCreatedBy(user);
        order.setPaymentMethod(req.paymentMethod());
        order.setStatus(OrderStatus.PAID);
        order.setIdempotencyKey(normalizedKey);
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

            DrinkSize selectedSize = null;
            BigDecimal baseUnitPrice = drink.getPrice();
            String sizeNameSnapshot = null;

            if (itemReq.sizeId() != null) {
                selectedSize = requestedSizeMap.get(itemReq.sizeId());
                if (selectedSize == null) {
                    throw new NotFoundException("Không tìm thấy size id: " + itemReq.sizeId());
                }
                if (!selectedSize.getDrink().getId().equals(drink.getId())) {
                    throw new BadRequestException("Size '" + selectedSize.getName() + "' không thuộc món '" + drink.getName() + "'");
                }
                if (!selectedSize.isActive()) {
                    throw new ConflictException("Size '" + selectedSize.getName() + "' của món '" + drink.getName() + "' đang tạm ngưng bán");
                }
                baseUnitPrice = selectedSize.getPrice();
                sizeNameSnapshot = selectedSize.getName();
            } else if (!activeSizesByDrinkId.getOrDefault(drink.getId(), List.of()).isEmpty()) {
                throw new BadRequestException("Vui lòng chọn size cho món '" + drink.getName() + "'");
            }

            OrderItem item = new OrderItem();
            item.setDrink(drink);
            item.setDrinkNameSnapshot(drink.getName());
            item.setSize(selectedSize);
            item.setSizeNameSnapshot(sizeNameSnapshot);
            item.setUnitPriceSnapshot(baseUnitPrice);
            item.setQuantity(itemReq.quantity());
            item.setNote(trimToNull(itemReq.note()));

            BigDecimal toppingUnitTotal = BigDecimal.ZERO;
            List<Long> toppingIds = itemReq.toppingIds() != null ? itemReq.toppingIds() : List.of();
            Set<Long> seenToppingIds = new HashSet<>();
            for (Long toppingId : toppingIds) {
                if (!seenToppingIds.add(toppingId)) {
                    throw new BadRequestException("Topping bị chọn trùng lặp trong cùng một món");
                }
                Topping topping = toppingMap.get(toppingId);
                if (topping == null) {
                    throw new NotFoundException("Không tìm thấy topping id: " + toppingId);
                }
                if (!topping.isActive()) {
                    throw new ConflictException("Topping '" + topping.getName() + "' đang tạm ngưng bán");
                }
                OrderItemTopping orderItemTopping = new OrderItemTopping();
                orderItemTopping.setTopping(topping);
                orderItemTopping.setToppingNameSnapshot(topping.getName());
                orderItemTopping.setUnitPriceSnapshot(topping.getPrice());
                item.addTopping(orderItemTopping);
                toppingUnitTotal = toppingUnitTotal.add(topping.getPrice());
            }

            item.setToppingUnitTotal(toppingUnitTotal);
            BigDecimal lineTotal = baseUnitPrice.add(toppingUnitTotal)
                .multiply(BigDecimal.valueOf(itemReq.quantity()));
            item.setLineTotal(lineTotal);

            order.addItem(item);
            totalAmount = totalAmount.add(lineTotal);
        }

        BigDecimal subtotalAmount = totalAmount;
        SalesChannel salesChannel = req.salesChannel() != null ? req.salesChannel() : SalesChannel.DINE_IN;
        DiscountResult discount = calculateDiscount(subtotalAmount, req.discountType(), req.discountValue());
        BigDecimal netTotal = subtotalAmount.subtract(discount.amount());

        order.setSalesChannel(salesChannel);
        order.setSubtotalAmount(subtotalAmount);
        order.setDiscountType(discount.type());
        order.setDiscountValue(discount.value());
        order.setDiscountAmount(discount.amount());
        order.setTotalAmount(netTotal);
        Order saved = orderRepository.save(order);
        if (discount.amount().compareTo(BigDecimal.ZERO) > 0 && subtotalAmount.compareTo(BigDecimal.ZERO) > 0) {
            boolean highPercent = discount.amount().multiply(BigDecimal.valueOf(100))
                .compareTo(subtotalAmount.multiply(BigDecimal.valueOf(20))) >= 0;
            boolean highAmount = discount.amount().compareTo(HIGH_DISCOUNT_AMOUNT) >= 0;
            if (highPercent || highAmount) {
                auditLogService.record(
                    user,
                    AuditAction.ORDER_HIGH_DISCOUNT,
                    "ORDER",
                    saved.getId(),
                    saved.getOrderCode(),
                    null,
                    AuditLogService.snapshot(
                        "subtotal", saved.getSubtotalAmount(),
                        "discountType", saved.getDiscountType().name(),
                        "discountValue", saved.getDiscountValue(),
                        "discountAmount", saved.getDiscountAmount(),
                        "netTotal", saved.getTotalAmount()
                    ),
                    "Đơn " + saved.getOrderCode() + " giảm giá cao: -" + saved.getDiscountAmount()
                        + "₫ / " + saved.getSubtotalAmount() + "₫"
                );
            }
        }
        return OrderResponse.from(saved);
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

        Long shiftId = orderRepository.findShiftIdByOrderId(orderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn id: " + orderId));

        // Khóa dòng ca trước khi đọc chi tiết đơn để chặn chen ngang lúc đóng ca
        Shift lockedShift = shiftRepository.findByIdForUpdate(shiftId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm của hóa đơn"));

        if (lockedShift.getStatus() == ShiftStatus.CLOSED) {
            throw new ConflictException("Ca làm việc đã đóng, không thể hủy hóa đơn thuộc ca này");
        }

        Order order = orderRepository.findByIdWithDetails(orderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn id: " + orderId));

        if (user.getRole() != Role.ADMIN && !lockedShift.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Bạn không có quyền hủy hóa đơn của ca khác");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Hóa đơn này đã bị hủy trước đó");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        Order saved = orderRepository.save(order);
        auditLogService.record(
            user,
            AuditAction.ORDER_CANCEL,
            "ORDER",
            saved.getId(),
            saved.getOrderCode(),
            AuditLogService.snapshot("status", "PAID", "totalAmount", saved.getTotalAmount()),
            AuditLogService.snapshot("status", "CANCELLED", "reason", null),
            "Hủy đơn " + saved.getOrderCode() + " (" + saved.getTotalAmount() + "₫)"
        );
        return OrderResponse.from(saved);
    }

    private Optional<OrderResponse> findExistingByIdempotencyKey(String key, User user) {
        return orderRepository.findByIdempotencyKeyWithDetails(key).map(existing -> {
            if (user.getRole() != Role.ADMIN && !existing.getCreatedBy().getId().equals(user.getId())) {
                throw new ConflictException("Idempotency-Key đã được sử dụng bởi tài khoản khác");
            }
            return OrderResponse.from(existing);
        });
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

    private record DiscountResult(DiscountType type, BigDecimal value, BigDecimal amount) {}

    private DiscountResult calculateDiscount(BigDecimal subtotal, DiscountType type, BigDecimal value) {
        if (type == null && value == null) {
            return new DiscountResult(null, null, BigDecimal.ZERO);
        }
        if (type == null) {
            throw new BadRequestException("Vui lòng chọn loại giảm giá (PERCENT hoặc FIXED)");
        }
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Giá trị giảm giá phải lớn hơn 0");
        }

        BigDecimal discountAmount;
        if (type == DiscountType.PERCENT) {
            if (value.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new BadRequestException("Phần trăm giảm giá không được vượt quá 100%");
            }
            discountAmount = subtotal
                .multiply(value)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
        } else {
            if (value.compareTo(subtotal) > 0) {
                throw new BadRequestException("Số tiền giảm giá không được lớn hơn tạm tính của hóa đơn");
            }
            discountAmount = value.setScale(0, RoundingMode.HALF_UP);
            if (discountAmount.compareTo(subtotal) > 0) {
                throw new BadRequestException("Số tiền giảm giá không được lớn hơn tạm tính của hóa đơn");
            }
        }

        return new DiscountResult(type, value, discountAmount);
    }
}

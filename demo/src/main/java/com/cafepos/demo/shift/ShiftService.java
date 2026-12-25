package com.cafepos.demo.shift;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.PaymentMethod;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.order.repository.OrderItemRepository;
import com.cafepos.demo.order.repository.OrderItemToppingRepository;
import com.cafepos.demo.order.repository.OrderRepository;
import com.cafepos.demo.shift.dto.ChannelSalesSummary;
import com.cafepos.demo.shift.dto.CloseShiftRequest;
import com.cafepos.demo.shift.dto.DrinkSalesSummary;
import com.cafepos.demo.shift.dto.MultiDaySummaryResponse;
import com.cafepos.demo.shift.dto.OpenShiftRequest;
import com.cafepos.demo.shift.dto.ShiftReportResponse;
import com.cafepos.demo.shift.dto.ShiftResponse;
import com.cafepos.demo.shift.dto.ToppingSalesSummary;
import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.shift.repository.ShiftRepository;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// File: service/ShiftService.java
@Service
public class ShiftService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemToppingRepository orderItemToppingRepository;
    private final AuditLogService auditLogService;

    public ShiftService(
            ShiftRepository shiftRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemToppingRepository orderItemToppingRepository,
            AuditLogService auditLogService) {
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderItemToppingRepository = orderItemToppingRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ShiftResponse openShift(Long userId, OpenShiftRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng id: " + userId));
        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản đã bị vô hiệu hóa");
        }

        shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN).ifPresent(open -> {
            throw new ConflictException(
                "Đang có ca " + open.getShiftType() + " ngày " + open.getShiftDate()
                + " chưa đóng. Vui lòng đóng ca trước khi mở ca mới"
            );
        });

        ShiftType shiftType = resolveShiftType(user, req.shiftType());
        LocalDate today = LocalDate.now(SHOP_ZONE);
        int nextSession = shiftRepository.findMaxSessionNumber(today, shiftType) + 1;

        Shift shift = new Shift();
        shift.setUser(user);
        shift.setShiftType(shiftType);
        shift.setShiftDate(today);
        shift.setSessionNumber(nextSession);
        shift.setStatus(ShiftStatus.OPEN);
        shift.setOpenedAt(Instant.now());
        BigDecimal openingCash = req.openingCash() != null ? req.openingCash() : BigDecimal.ZERO;
        shift.setOpeningCash(openingCash);
        shift.setNote(trimToNull(req.note()));

        Shift saved = shiftRepository.save(shift);
        if (saved.getSessionNumber() >= 2) {
            auditLogService.record(
                user,
                AuditAction.SHIFT_REOPEN,
                "SHIFT",
                saved.getId(),
                saved.getShiftType().name() + " #" + saved.getSessionNumber(),
                null,
                AuditLogService.snapshot(
                    "shiftDate", saved.getShiftDate().toString(),
                    "shiftType", saved.getShiftType().name(),
                    "sessionNumber", saved.getSessionNumber(),
                    "openingCash", saved.getOpeningCash()
                ),
                "Mở lại " + saved.getShiftType() + " (Lần " + saved.getSessionNumber() + ") ngày " + saved.getShiftDate()
            );
        }
        return ShiftResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ShiftResponse getCurrentOpenShift() {
        Shift shift = shiftRepository.findFirstByStatusWithUser(ShiftStatus.OPEN)
            .orElseThrow(() -> new NotFoundException("Hiện chưa có ca nào đang mở"));

        ShiftTotals totals = calculateTotals(shift.getId());
        return ShiftResponse.fromWithLiveTotals(
            shift,
            totals.totalOrders(),
            totals.cancelledOrders(),
            totals.cashRevenue(),
            totals.transferRevenue(),
            totals.totalRevenue()
        );
    }

    @Transactional
    public ShiftReportResponse closeShift(Long shiftId, Long userId, CloseShiftRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng id: " + userId));

        // Khóa dòng ca trước khi đọc và tính tổng để không bị chen đơn đúng lúc đóng ca
        Shift shift = shiftRepository.findByIdForUpdate(shiftId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm id: " + shiftId));

        if (user.getRole() != Role.ADMIN && !shift.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Bạn không có quyền đóng ca của tài khoản khác");
        }
        if (shift.getStatus() == ShiftStatus.CLOSED) {
            throw new ConflictException("Ca làm này đã được đóng trước đó");
        }

        ShiftTotals totals = calculateTotals(shift.getId());
        shift.setTotalOrders(totals.totalOrders());
        shift.setCancelledOrders(totals.cancelledOrders());
        shift.setCashRevenue(totals.cashRevenue());
        shift.setTransferRevenue(totals.transferRevenue());
        shift.setTotalRevenue(totals.totalRevenue());
        BigDecimal openingCash = shift.getOpeningCash() != null ? shift.getOpeningCash() : BigDecimal.ZERO;
        BigDecimal expectedCash = openingCash.add(totals.cashRevenue());
        BigDecimal cashDiff = req.actualCash().subtract(expectedCash);

        shift.setActualCash(req.actualCash());
        shift.setCashDiff(cashDiff);
        shift.setStatus(ShiftStatus.CLOSED);
        shift.setClosedAt(Instant.now());

        String note = trimToNull(req.note());
        if (note != null) {
            shift.setNote(note);
        }

        Shift saved = shiftRepository.save(shift);
        if (cashDiff.compareTo(BigDecimal.ZERO) != 0) {
            auditLogService.record(
                user,
                AuditAction.SHIFT_CLOSE_MISMATCH,
                "SHIFT",
                saved.getId(),
                saved.getShiftType().name() + " #" + saved.getSessionNumber(),
                AuditLogService.snapshot("expectedCash", expectedCash),
                AuditLogService.snapshot("actualCash", saved.getActualCash(), "difference", saved.getCashDiff()),
                "Chốt ca lệch két: dự kiến " + expectedCash + "₫, thực tế " + saved.getActualCash()
                    + "₫ (lệch " + saved.getCashDiff() + "₫)"
            );
        }
        return buildReport(saved);
    }

    @Transactional(readOnly = true)
    public MultiDaySummaryResponse getMultiDaySummary(LocalDate fromDate, LocalDate toDate) {
        if (fromDate.isAfter(toDate)) {
            throw new BadRequestException("Ngày bắt đầu không được sau ngày kết thúc");
        }

        List<Shift> closedShifts = shiftRepository.findClosedInDateRange(ShiftStatus.CLOSED, fromDate, toDate);
        int totalOrders = 0;
        int cancelledOrders = 0;
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal transfer = BigDecimal.ZERO;

        for (Shift s : closedShifts) {
            totalOrders += s.getTotalOrders();
            cancelledOrders += s.getCancelledOrders();
            cash = cash.add(s.getCashRevenue());
            transfer = transfer.add(s.getTransferRevenue());
        }

        return new MultiDaySummaryResponse(
            fromDate,
            toDate,
            closedShifts.size(),
            totalOrders,
            cancelledOrders,
            cash,
            transfer,
            cash.add(transfer),
            closedShifts.stream().map(ShiftResponse::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> getHistory(LocalDate date, ShiftType shiftType) {
        List<Shift> shifts;
        if (date != null && shiftType != null) {
            shifts = shiftRepository.findByDateAndTypeWithUser(date, shiftType);
        } else if (date != null) {
            shifts = shiftRepository.findByDateWithUser(date);
        } else if (shiftType != null) {
            shifts = shiftRepository.findByTypeWithUser(shiftType);
        } else {
            shifts = shiftRepository.findAllWithUser();
        }
        return shifts.stream().map(ShiftResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ShiftReportResponse getReport(Long shiftId) {
        Shift shift = shiftRepository.findByIdWithUser(shiftId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm id: " + shiftId));
        return buildReport(shift);
    }

    private ShiftReportResponse buildReport(Shift shift) {
        List<DrinkSalesSummary> drinkSummaries = orderItemRepository
            .summarizeDrinkSalesByShift(shift.getId(), OrderStatus.PAID)
            .stream()
            .map(p -> new DrinkSalesSummary(
                p.getDrinkId(),
                p.getDrinkName(),
                p.getSizeName(),
                p.getUnitPrice(),
                p.getQuantitySold() != null ? p.getQuantitySold() : 0L,
                p.getTotalAmount() != null ? p.getTotalAmount() : BigDecimal.ZERO
            ))
            .toList();

        long totalCups = drinkSummaries.stream().mapToLong(DrinkSalesSummary::quantitySold).sum();

        List<ToppingSalesSummary> toppingSummaries = orderItemToppingRepository
            .summarizeToppingSalesByShift(shift.getId(), OrderStatus.PAID).stream()
            .map(p -> new ToppingSalesSummary(
                p.getToppingId(),
                p.getToppingName(),
                p.getUnitPrice(),
                p.getQuantitySold() != null ? p.getQuantitySold() : 0L,
                p.getTotalAmount() != null ? p.getTotalAmount() : BigDecimal.ZERO
            ))
            .toList();

        long totalToppings = toppingSummaries.stream().mapToLong(ToppingSalesSummary::quantitySold).sum();

        List<Order> paidOrders = orderRepository.findByShiftId(shift.getId()).stream()
            .filter(o -> o.getStatus() == OrderStatus.PAID)
            .toList();

        BigDecimal subtotalRevenue = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        Map<SalesChannel, List<Order>> byChannel = new EnumMap<>(SalesChannel.class);

        for (Order order : paidOrders) {
            BigDecimal subtotal = order.getSubtotalAmount() != null
                ? order.getSubtotalAmount()
                : order.getTotalAmount();
            BigDecimal discount = order.getDiscountAmount() != null
                ? order.getDiscountAmount()
                : BigDecimal.ZERO;
            subtotalRevenue = subtotalRevenue.add(subtotal);
            totalDiscount = totalDiscount.add(discount);
            SalesChannel channel = order.getSalesChannel() != null
                ? order.getSalesChannel()
                : SalesChannel.DINE_IN;
            byChannel.computeIfAbsent(channel, ignored -> new ArrayList<>()).add(order);
        }

        List<ChannelSalesSummary> channelSummaries = byChannel.entrySet().stream()
            .map(entry -> {
                BigDecimal revenue = entry.getValue().stream()
                    .map(Order::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                return new ChannelSalesSummary(entry.getKey(), entry.getValue().size(), revenue);
            })
            .toList();

        ShiftResponse shiftInfo;
        if (shift.getStatus() == ShiftStatus.OPEN) {
            // Ca đang mở: trả số liệu tạm tính mới nhất
            ShiftTotals live = calculateTotals(shift.getId());
            shiftInfo = ShiftResponse.fromWithLiveTotals(
                shift,
                live.totalOrders(),
                live.cancelledOrders(),
                live.cashRevenue(),
                live.transferRevenue(),
                live.totalRevenue()
            );
        } else {
            // Ca đã đóng: luôn đọc đúng số liệu đã chốt cứng trên bảng shifts
            shiftInfo = ShiftResponse.from(shift);
        }

        return new ShiftReportResponse(
            shiftInfo,
            totalCups,
            drinkSummaries,
            totalToppings,
            toppingSummaries,
            subtotalRevenue,
            totalDiscount,
            channelSummaries
        );
    }

    private ShiftTotals calculateTotals(Long shiftId) {
        List<Order> orders = orderRepository.findByShiftId(shiftId);
        int totalOrders = 0;
        int cancelledOrders = 0;
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal transfer = BigDecimal.ZERO;

        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.PAID) {
                totalOrders++;
                if (order.getPaymentMethod() == PaymentMethod.CASH) {
                    cash = cash.add(order.getTotalAmount());
                } else {
                    transfer = transfer.add(order.getTotalAmount());
                }
            } else if (order.getStatus() == OrderStatus.CANCELLED) {
                cancelledOrders++;
            }
        }
        return new ShiftTotals(totalOrders, cancelledOrders, cash, transfer, cash.add(transfer));
    }

    private ShiftType resolveShiftType(User user, ShiftType requestedType) {
        if (user.getRole() == Role.STAFF) {
            if (user.getAssignedShift() == null) {
                throw new BadRequestException("Tài khoản nhân viên chưa được gán ca cố định");
            }
            if (requestedType != null && requestedType != user.getAssignedShift()) {
                throw new ForbiddenException(
                    "Tài khoản '" + user.getUsername() + "' chỉ được phép mở ca " + user.getAssignedShift()
                );
            }
            return user.getAssignedShift();
        }

        if (requestedType == null) {
            throw new BadRequestException("Tài khoản quản lý cần truyền shiftType (MORNING, AFTERNOON hoặc EVENING)");
        }
        return requestedType;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ShiftTotals(
        int totalOrders,
        int cancelledOrders,
        BigDecimal cashRevenue,
        BigDecimal transferRevenue,
        BigDecimal totalRevenue
    ) {}
}

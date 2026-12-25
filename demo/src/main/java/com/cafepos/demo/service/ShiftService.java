package com.cafepos.demo.service;

// File: service/ShiftService.java
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cafepos.demo.dto.CloseShiftRequest;
import com.cafepos.demo.dto.DrinkSalesSummary;
import com.cafepos.demo.dto.MultiDaySummaryResponse;
import com.cafepos.demo.dto.OpenShiftRequest;
import com.cafepos.demo.dto.ShiftReportResponse;
import com.cafepos.demo.dto.ShiftResponse;
import com.cafepos.demo.dto.ToppingSalesSummary;
import com.cafepos.demo.entity.Order;
import com.cafepos.demo.entity.OrderStatus;
import com.cafepos.demo.entity.PaymentMethod;
import com.cafepos.demo.entity.Role;
import com.cafepos.demo.entity.Shift;
import com.cafepos.demo.entity.ShiftStatus;
import com.cafepos.demo.entity.ShiftType;
import com.cafepos.demo.entity.User;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.repository.OrderItemRepository;
import com.cafepos.demo.repository.OrderItemToppingRepository;
import com.cafepos.demo.repository.OrderRepository;
import com.cafepos.demo.repository.ShiftRepository;
import com.cafepos.demo.repository.UserRepository;

@Service
public class ShiftService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemToppingRepository orderItemToppingRepository;

    public ShiftService(
            ShiftRepository shiftRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemToppingRepository orderItemToppingRepository) {
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderItemToppingRepository = orderItemToppingRepository;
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

        return ShiftResponse.from(shiftRepository.save(shift));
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

        return buildReport(shiftRepository.save(shift));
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

        return new ShiftReportResponse(shiftInfo, totalCups, drinkSummaries, totalToppings, toppingSummaries);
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

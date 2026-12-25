package com.cafepos.demo.report;

import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderItemTopping;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.report.dto.ChannelReportItem;
import com.cafepos.demo.report.dto.DailySalesPoint;
import com.cafepos.demo.report.dto.HourlySalesPoint;
import com.cafepos.demo.report.dto.ReportDashboardResponse;
import com.cafepos.demo.report.dto.TopDrinkReportItem;
import com.cafepos.demo.report.dto.TopToppingReportItem;
import com.cafepos.demo.report.repository.ReportRepository;
import com.cafepos.demo.shift.entity.Shift;
import com.cafepos.demo.shift.entity.ShiftStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter CSV_DT = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(SHOP_ZONE);
    private static final String UTF8_BOM = "\uFEFF";
    private static final int MAX_RANGE_DAYS = 366;
    private static final int ZERO_FILL_MAX_DAYS = 62;

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public ReportDashboardResponse getDashboard(LocalDate fromDate, LocalDate toDate, boolean closedOnly, int limit) {
        validateDateRange(fromDate, toDate);
        int safeLimit = Math.max(1, Math.min(limit, 100));

        List<ShiftStatus> shiftStatuses = closedOnly
            ? List.of(ShiftStatus.CLOSED)
            : List.of(ShiftStatus.OPEN, ShiftStatus.CLOSED);
        List<String> shiftStatusNames = shiftStatuses.stream().map(Enum::name).toList();

        Map<LocalDate, DailySalesPoint> dailyMap = new TreeMap<>();
        long totalOrders = 0;
        long cancelledOrders = 0;
        BigDecimal subtotalRevenue = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal cashRevenue = BigDecimal.ZERO;
        BigDecimal transferRevenue = BigDecimal.ZERO;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Object[] row : reportRepository.summarizeDailyOrders(fromDate, toDate, shiftStatusNames)) {
            LocalDate date = toLocalDate(row[0]);
            long paid = toLong(row[1]);
            long cancelled = toLong(row[2]);
            BigDecimal subtotal = toBigDecimal(row[3]);
            BigDecimal discount = toBigDecimal(row[4]);
            BigDecimal cash = toBigDecimal(row[5]);
            BigDecimal transfer = toBigDecimal(row[6]);
            BigDecimal total = toBigDecimal(row[7]);

            dailyMap.put(date, new DailySalesPoint(date, paid, cancelled, subtotal, discount, cash, transfer, total));
            totalOrders += paid;
            cancelledOrders += cancelled;
            subtotalRevenue = subtotalRevenue.add(subtotal);
            totalDiscount = totalDiscount.add(discount);
            cashRevenue = cashRevenue.add(cash);
            transferRevenue = transferRevenue.add(transfer);
            totalRevenue = totalRevenue.add(total);
        }

        List<DailySalesPoint> dailySales = buildDailySeries(fromDate, toDate, dailyMap);

        Map<Integer, HourlySalesPoint> hourMap = new HashMap<>();
        Integer peakHour = null;
        BigDecimal peakHourRevenue = BigDecimal.ZERO;
        for (Object[] row : reportRepository.summarizeHourlyOrders(fromDate, toDate, shiftStatusNames)) {
            int hour = toInt(row[0]);
            long count = toLong(row[1]);
            BigDecimal revenue = toBigDecimal(row[2]);
            hourMap.put(hour, new HourlySalesPoint(hour, count, revenue));

            if (revenue.compareTo(peakHourRevenue) > 0) {
                peakHourRevenue = revenue;
                peakHour = hour;
            }
        }

        List<HourlySalesPoint> hourlySales = new ArrayList<>(24);
        for (int hour = 0; hour < 24; hour++) {
            hourlySales.add(hourMap.getOrDefault(hour, new HourlySalesPoint(hour, 0, BigDecimal.ZERO)));
        }

        BigDecimal finalTotalRevenue = totalRevenue;
        List<ChannelReportItem> channelBreakdown = reportRepository
            .summarizeChannels(fromDate, toDate, OrderStatus.PAID, shiftStatuses).stream()
            .map(projection -> new ChannelReportItem(
                projection.getSalesChannel() != null ? projection.getSalesChannel() : SalesChannel.DINE_IN,
                projection.getOrderCount() != null ? projection.getOrderCount() : 0L,
                projection.getTotalRevenue() != null ? projection.getTotalRevenue() : BigDecimal.ZERO,
                calcPercent(projection.getTotalRevenue(), finalTotalRevenue)
            )).toList();

        long totalCups = Optional.ofNullable(
            reportRepository.countCupsSold(fromDate, toDate, OrderStatus.PAID, shiftStatuses)).orElse(0L);
        long totalToppings = Optional.ofNullable(
            reportRepository.countToppingsSold(fromDate, toDate, OrderStatus.PAID, shiftStatuses)).orElse(0L);

        List<ReportRepository.TopDrinkProjection> rawDrinks = reportRepository.summarizeTopDrinks(
            fromDate, toDate, OrderStatus.PAID, shiftStatuses, PageRequest.of(0, safeLimit));
        BigDecimal finalSubtotalRevenue = subtotalRevenue;
        List<TopDrinkReportItem> topDrinks = rawDrinks.stream()
            .map(projection -> {
                BigDecimal revenue = projection.getDrinkRevenue() != null
                    ? projection.getDrinkRevenue()
                    : BigDecimal.ZERO;
                return new TopDrinkReportItem(
                    projection.getDrinkId(),
                    projection.getDrinkName(),
                    projection.getSizeName(),
                    projection.getQuantitySold() != null ? projection.getQuantitySold() : 0L,
                    revenue,
                    calcPercent(revenue, finalSubtotalRevenue)
                );
            }).toList();

        List<TopToppingReportItem> topToppings = reportRepository.summarizeTopToppings(
            fromDate, toDate, OrderStatus.PAID, shiftStatuses, PageRequest.of(0, safeLimit)).stream()
            .map(projection -> new TopToppingReportItem(
                projection.getToppingId(),
                projection.getToppingName(),
                projection.getQuantitySold() != null ? projection.getQuantitySold() : 0L,
                projection.getToppingRevenue() != null ? projection.getToppingRevenue() : BigDecimal.ZERO
            )).toList();

        BigDecimal averageOrderValue = totalOrders > 0
            ? totalRevenue.divide(BigDecimal.valueOf(totalOrders), 0, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        return new ReportDashboardResponse(
            fromDate,
            toDate,
            closedOnly,
            totalOrders,
            cancelledOrders,
            totalCups,
            totalToppings,
            subtotalRevenue,
            totalDiscount,
            cashRevenue,
            transferRevenue,
            totalRevenue,
            averageOrderValue,
            peakHour,
            peakHourRevenue,
            hourlySales,
            dailySales,
            channelBreakdown,
            topDrinks,
            topToppings
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportOrdersCsv(LocalDate fromDate, LocalDate toDate, boolean closedOnly) {
        validateDateRange(fromDate, toDate);
        List<ShiftStatus> shiftStatuses = getShiftStatuses(closedOnly);
        List<Order> orders = reportRepository.findOrdersForExport(fromDate, toDate, shiftStatuses);
        StringBuilder csv = new StringBuilder(UTF8_BOM);
        csv.append("Ma don,Ngay ca,Ca lam,Lan mo,Thoi gian tao,Thu ngan,Kenh ban,Thanh toan,Trang thai,Chi tiet mon,Tam tinh,Loai giam,Gia tri giam,Tien giam,Thuc thu,Ghi chu\n");

        for (Order order : orders) {
            Shift shift = order.getShift();
            String itemsText = order.getItems().stream().map(item -> {
                String size = item.getSizeNameSnapshot() != null ? " (" + item.getSizeNameSnapshot() + ")" : "";
                String toppings = item.getToppings().isEmpty() ? "" : " [" +
                    item.getToppings().stream().map(OrderItemTopping::getToppingNameSnapshot)
                        .collect(Collectors.joining("+")) + "]";
                return item.getDrinkNameSnapshot() + size + toppings + " x" + item.getQuantity();
            }).collect(Collectors.joining("; "));

            csv.append(String.join(",",
                csvText(order.getOrderCode()),
                csvText(shift.getShiftDate().toString()),
                csvText(shift.getShiftType().name()),
                csvNumber(shift.getSessionNumber()),
                csvText(order.getCreatedAt() != null ? CSV_DT.format(order.getCreatedAt()) : ""),
                csvText(order.getCreatedBy().getFullName()),
                csvText(order.getSalesChannel() != null ? order.getSalesChannel().name() : SalesChannel.DINE_IN.name()),
                csvText(order.getPaymentMethod().name()),
                csvText(order.getStatus().name()),
                csvText(itemsText),
                csvDecimal(order.getSubtotalAmount()),
                csvText(order.getDiscountType() != null ? order.getDiscountType().name() : ""),
                csvDecimal(order.getDiscountValue()),
                csvDecimal(order.getDiscountAmount()),
                csvDecimal(order.getTotalAmount()),
                csvText(order.getNote())
            )).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] exportTopDrinksCsv(LocalDate fromDate, LocalDate toDate, boolean closedOnly) {
        validateDateRange(fromDate, toDate);
        List<ShiftStatus> shiftStatuses = getShiftStatuses(closedOnly);

        List<ReportRepository.TopDrinkProjection> drinks = reportRepository.summarizeTopDrinks(
            fromDate, toDate, OrderStatus.PAID, shiftStatuses, Pageable.unpaged());
        List<ReportRepository.TopToppingProjection> toppings = reportRepository.summarizeTopToppings(
            fromDate, toDate, OrderStatus.PAID, shiftStatuses, Pageable.unpaged());

        StringBuilder csv = new StringBuilder(UTF8_BOM);
        csv.append("Loai,Ten,Size,So luong ban,Doanh thu goc (chua gom topping)\n");
        for (var drink : drinks) {
            csv.append(String.join(",",
                csvText("DRINK"),
                csvText(drink.getDrinkName()),
                csvText(drink.getSizeName() != null ? drink.getSizeName() : ""),
                csvNumber(drink.getQuantitySold()),
                csvDecimal(drink.getDrinkRevenue())
            )).append('\n');
        }
        for (var topping : toppings) {
            csv.append(String.join(",",
                csvText("TOPPING"),
                csvText(topping.getToppingName()),
                csvText(""),
                csvNumber(topping.getQuantitySold()),
                csvDecimal(topping.getToppingRevenue())
            )).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private List<ShiftStatus> getShiftStatuses(boolean closedOnly) {
        return closedOnly
            ? List.of(ShiftStatus.CLOSED)
            : List.of(ShiftStatus.OPEN, ShiftStatus.CLOSED);
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new BadRequestException("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc");
        }
        if (fromDate.isAfter(toDate)) {
            throw new BadRequestException("Ngày bắt đầu không được sau ngày kết thúc");
        }
        if (ChronoUnit.DAYS.between(fromDate, toDate) + 1 > MAX_RANGE_DAYS) {
            throw new BadRequestException("Khoảng thời gian báo cáo tối đa 366 ngày");
        }
    }

    private List<DailySalesPoint> buildDailySeries(
            LocalDate from, LocalDate to, Map<LocalDate, DailySalesPoint> map) {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > ZERO_FILL_MAX_DAYS) {
            return new ArrayList<>(map.values());
        }
        List<DailySalesPoint> result = new ArrayList<>((int) days);
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            result.add(map.getOrDefault(date, new DailySalesPoint(
                date, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)));
        }
        return result;
    }

    private BigDecimal calcPercent(BigDecimal part, BigDecimal total) {
        if (part == null || total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }

    private String csvText(String raw) {
        String value = raw == null ? "" : raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String csvNumber(Number value) {
        return value == null ? "0" : String.valueOf(value);
    }

    private String csvDecimal(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate date) return date;
        if (value instanceof java.sql.Date date) return date.toLocalDate();
        return LocalDate.parse(String.valueOf(value));
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private int toInt(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        return new BigDecimal(String.valueOf(value));
    }
}

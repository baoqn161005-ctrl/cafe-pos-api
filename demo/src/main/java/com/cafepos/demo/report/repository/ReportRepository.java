package com.cafepos.demo.report.repository;

import com.cafepos.demo.order.entity.Order;
import com.cafepos.demo.order.entity.OrderStatus;
import com.cafepos.demo.order.entity.SalesChannel;
import com.cafepos.demo.shift.entity.ShiftStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Order, Long> {

    interface TopDrinkProjection {
        Long getDrinkId();
        String getDrinkName();
        String getSizeName();
        Long getQuantitySold();
        BigDecimal getDrinkRevenue();
    }

    interface TopToppingProjection {
        Long getToppingId();
        String getToppingName();
        Long getQuantitySold();
        BigDecimal getToppingRevenue();
    }

    interface ChannelProjection {
        SalesChannel getSalesChannel();
        Long getOrderCount();
        BigDecimal getTotalRevenue();
    }

    @Query("""
        SELECT oi.drink.id AS drinkId,
               oi.drinkNameSnapshot AS drinkName,
               oi.sizeNameSnapshot AS sizeName,
               SUM(oi.quantity) AS quantitySold,
               SUM(oi.unitPriceSnapshot * oi.quantity) AS drinkRevenue
        FROM OrderItem oi
        JOIN oi.order o
        JOIN o.shift s
        WHERE o.status = :paidStatus
          AND s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
        GROUP BY oi.drink.id, oi.drinkNameSnapshot, oi.sizeNameSnapshot
        ORDER BY SUM(oi.quantity) DESC, SUM(oi.unitPriceSnapshot * oi.quantity) DESC
    """)
    List<TopDrinkProjection> summarizeTopDrinks(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("paidStatus") OrderStatus paidStatus,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses,
        Pageable pageable
    );

    @Query("""
        SELECT oit.topping.id AS toppingId,
               oit.toppingNameSnapshot AS toppingName,
               SUM(oi.quantity) AS quantitySold,
               SUM(oit.unitPriceSnapshot * oi.quantity) AS toppingRevenue
        FROM OrderItemTopping oit
        JOIN oit.orderItem oi
        JOIN oi.order o
        JOIN o.shift s
        WHERE o.status = :paidStatus
          AND s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
        GROUP BY oit.topping.id, oit.toppingNameSnapshot
        ORDER BY SUM(oi.quantity) DESC, SUM(oit.unitPriceSnapshot * oi.quantity) DESC
    """)
    List<TopToppingProjection> summarizeTopToppings(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("paidStatus") OrderStatus paidStatus,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses,
        Pageable pageable
    );

    @Query("""
        SELECT o.salesChannel AS salesChannel,
               COUNT(o.id) AS orderCount,
               SUM(o.totalAmount) AS totalRevenue
        FROM Order o
        JOIN o.shift s
        WHERE o.status = :paidStatus
          AND s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
        GROUP BY o.salesChannel
        ORDER BY SUM(o.totalAmount) DESC
    """)
    List<ChannelProjection> summarizeChannels(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("paidStatus") OrderStatus paidStatus,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses
    );

    @Query("""
        SELECT COALESCE(SUM(oi.quantity), 0)
        FROM OrderItem oi
        JOIN oi.order o
        JOIN o.shift s
        WHERE o.status = :paidStatus
          AND s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
    """)
    Long countCupsSold(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("paidStatus") OrderStatus paidStatus,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses
    );

    @Query("""
        SELECT COALESCE(SUM(oi.quantity), 0)
        FROM OrderItemTopping oit
        JOIN oit.orderItem oi
        JOIN oi.order o
        JOIN o.shift s
        WHERE o.status = :paidStatus
          AND s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
    """)
    Long countToppingsSold(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("paidStatus") OrderStatus paidStatus,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses
    );

    @Query(value = """
        SELECT s.shift_date,
               COUNT(o.id) FILTER (WHERE o.status = 'PAID'),
               COUNT(o.id) FILTER (WHERE o.status = 'CANCELLED'),
               COALESCE(SUM(o.subtotal_amount) FILTER (WHERE o.status = 'PAID'), 0),
               COALESCE(SUM(o.discount_amount) FILTER (WHERE o.status = 'PAID'), 0),
               COALESCE(SUM(o.total_amount) FILTER (WHERE o.status = 'PAID' AND o.payment_method = 'CASH'), 0),
               COALESCE(SUM(o.total_amount) FILTER (WHERE o.status = 'PAID' AND o.payment_method = 'TRANSFER'), 0),
               COALESCE(SUM(o.total_amount) FILTER (WHERE o.status = 'PAID'), 0)
        FROM orders o
        JOIN shifts s ON s.id = o.shift_id
        WHERE s.shift_date BETWEEN :fromDate AND :toDate
          AND s.status IN (:shiftStatusNames)
        GROUP BY s.shift_date
        ORDER BY s.shift_date ASC
    """, nativeQuery = true)
    List<Object[]> summarizeDailyOrders(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("shiftStatusNames") Collection<String> shiftStatusNames
    );

    @Query(value = """
        SELECT CAST(EXTRACT(HOUR FROM (o.created_at AT TIME ZONE 'Asia/Ho_Chi_Minh')) AS INT) AS hour_of_day,
               COUNT(o.id),
               COALESCE(SUM(o.total_amount), 0)
        FROM orders o
        JOIN shifts s ON s.id = o.shift_id
        WHERE o.status = 'PAID'
          AND s.shift_date BETWEEN :fromDate AND :toDate
          AND s.status IN (:shiftStatusNames)
        GROUP BY hour_of_day
        ORDER BY hour_of_day ASC
    """, nativeQuery = true)
    List<Object[]> summarizeHourlyOrders(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("shiftStatusNames") Collection<String> shiftStatusNames
    );

    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.shift s
        JOIN FETCH s.user
        JOIN FETCH o.createdBy
        LEFT JOIN FETCH o.items oi
        LEFT JOIN FETCH oi.drink
        WHERE s.shiftDate BETWEEN :fromDate AND :toDate
          AND s.status IN :shiftStatuses
        ORDER BY o.createdAt ASC, o.id ASC
    """)
    List<Order> findOrdersForExport(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        @Param("shiftStatuses") Collection<ShiftStatus> shiftStatuses
    );
}

package com.cafepos.demo.order.repository;

import com.cafepos.demo.order.entity.OrderItemTopping;
import com.cafepos.demo.order.entity.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemToppingRepository extends JpaRepository<OrderItemTopping, Long> {

    interface ToppingSalesProjection {
        Long getToppingId();
        String getToppingName();
        BigDecimal getUnitPrice();
        Long getQuantitySold();
        BigDecimal getTotalAmount();
    }

    @Query("""
        SELECT oit.topping.id AS toppingId,
               oit.toppingNameSnapshot AS toppingName,
               oit.unitPriceSnapshot AS unitPrice,
               SUM(oi.quantity) AS quantitySold,
               SUM(oit.unitPriceSnapshot * oi.quantity) AS totalAmount
        FROM OrderItemTopping oit
        JOIN oit.orderItem oi
        JOIN oi.order o
        WHERE o.shift.id = :shiftId AND o.status = :status
        GROUP BY oit.topping.id, oit.toppingNameSnapshot, oit.unitPriceSnapshot
        ORDER BY oit.toppingNameSnapshot ASC, oit.unitPriceSnapshot ASC
    """)
    List<ToppingSalesProjection> summarizeToppingSalesByShift(
        @Param("shiftId") Long shiftId,
        @Param("status") OrderStatus status
    );
}

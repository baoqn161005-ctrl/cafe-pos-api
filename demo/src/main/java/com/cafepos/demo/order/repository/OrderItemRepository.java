package com.cafepos.demo.order.repository;

import com.cafepos.demo.order.entity.OrderItem;
import com.cafepos.demo.order.entity.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// File: repository/OrderItemRepository.java
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    interface DrinkSalesProjection {
        Long getDrinkId();
        String getDrinkName();
        String getSizeName();
        BigDecimal getUnitPrice();
        Long getQuantitySold();
        BigDecimal getTotalAmount();
    }

    @Query("""
        SELECT oi.drink.id AS drinkId,
               oi.drinkNameSnapshot AS drinkName,
               oi.sizeNameSnapshot AS sizeName,
               oi.unitPriceSnapshot AS unitPrice,
               SUM(oi.quantity) AS quantitySold,
               SUM(oi.lineTotal) AS totalAmount
        FROM OrderItem oi
        JOIN oi.order o
        WHERE o.shift.id = :shiftId
          AND o.status = :status
        GROUP BY oi.drink.id, oi.drinkNameSnapshot, oi.sizeNameSnapshot, oi.unitPriceSnapshot
        ORDER BY oi.drinkNameSnapshot ASC, oi.sizeNameSnapshot ASC, oi.unitPriceSnapshot ASC
    """)
    List<DrinkSalesProjection> summarizeDrinkSalesByShift(
        @Param("shiftId") Long shiftId,
        @Param("status") OrderStatus status
    );
}

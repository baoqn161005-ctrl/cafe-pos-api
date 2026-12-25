package com.cafepos.demo.order.repository;

import com.cafepos.demo.order.entity.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// File: repository/OrderRepository.java
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByShiftId(Long shiftId);

    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.shift s
        JOIN FETCH s.user
        JOIN FETCH o.createdBy
        LEFT JOIN FETCH o.items oi
        LEFT JOIN FETCH oi.drink
        WHERE s.id = :shiftId
        ORDER BY o.createdAt DESC
    """)
    List<Order> findByShiftIdWithDetails(@Param("shiftId") Long shiftId);

    @Query("""
        SELECT o FROM Order o
        JOIN FETCH o.shift s
        JOIN FETCH s.user
        JOIN FETCH o.createdBy
        LEFT JOIN FETCH o.items oi
        LEFT JOIN FETCH oi.drink
        WHERE o.id = :id
    """)
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT o.shift.id FROM Order o WHERE o.id = :orderId")
    Optional<Long> findShiftIdByOrderId(@Param("orderId") Long orderId);

    @Query("""
        SELECT o FROM Order o
        JOIN FETCH o.shift s
        JOIN FETCH s.user
        JOIN FETCH o.createdBy
        LEFT JOIN FETCH o.items oi
        LEFT JOIN FETCH oi.drink
        WHERE o.idempotencyKey = :key
    """)
    Optional<Order> findByIdempotencyKeyWithDetails(@Param("key") String key);
}

package com.cafepos.demo.drink.repository;

import com.cafepos.demo.drink.entity.Drink;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DrinkRepository extends JpaRepository<Drink, Long> {

    // Dùng JOIN FETCH để lấy kèm thông tin nhóm món trong 1 câu SQL gọn
    @Query("SELECT d FROM Drink d JOIN FETCH d.category c ORDER BY c.displayOrder ASC, d.name ASC")
    List<Drink> findAllWithCategory();

    @Query("SELECT d FROM Drink d JOIN FETCH d.category c WHERE d.active = true ORDER BY c.displayOrder ASC, d.name ASC")
    List<Drink> findActiveWithCategory();

    @Query("SELECT d FROM Drink d JOIN FETCH d.category c WHERE c.id = :categoryId ORDER BY d.name ASC")
    List<Drink> findByCategoryIdWithCategory(@Param("categoryId") Long categoryId);

    @Query("SELECT d FROM Drink d JOIN FETCH d.category c WHERE c.id = :categoryId AND d.active = true ORDER BY d.name ASC")
    List<Drink> findByCategoryIdAndActiveTrueWithCategory(@Param("categoryId") Long categoryId);

    @Query("SELECT d FROM Drink d JOIN FETCH d.category WHERE d.id = :id")
    Optional<Drink> findByIdWithCategory(@Param("id") Long id);

    // Import thêm: java.util.Collection;
    @Query("SELECT d FROM Drink d JOIN FETCH d.category WHERE d.id IN :ids")
    List<Drink> findAllByIdInWithCategory(@Param("ids") Collection<Long> ids);

    boolean existsByCategoryIdAndNameIgnoreCase(Long categoryId, String name);
    boolean existsByCategoryIdAndNameIgnoreCaseAndIdNot(Long categoryId, String name, Long id);
}

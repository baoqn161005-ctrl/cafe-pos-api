package com.cafepos.demo.drinksize.repository;

import com.cafepos.demo.drinksize.entity.DrinkSize;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// File: repository/DrinkSizeRepository.java
public interface DrinkSizeRepository extends JpaRepository<DrinkSize, Long> {

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.drink.id = :drinkId ORDER BY ds.sortOrder ASC, ds.price ASC")
    List<DrinkSize> findByDrinkIdOrderBySort(@Param("drinkId") Long drinkId);

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.drink.id = :drinkId AND ds.active = true ORDER BY ds.sortOrder ASC, ds.price ASC")
    List<DrinkSize> findActiveByDrinkIdOrderBySort(@Param("drinkId") Long drinkId);

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink ORDER BY ds.drink.id ASC, ds.sortOrder ASC, ds.price ASC")
    List<DrinkSize> findAllWithDrink();

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.active = true ORDER BY ds.drink.id ASC, ds.sortOrder ASC, ds.price ASC")
    List<DrinkSize> findAllActiveWithDrink();

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.drink.id IN :drinkIds AND ds.active = true")
    List<DrinkSize> findActiveByDrinkIdIn(@Param("drinkIds") Collection<Long> drinkIds);

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.id = :id")
    Optional<DrinkSize> findByIdWithDrink(@Param("id") Long id);

    @Query("SELECT ds FROM DrinkSize ds JOIN FETCH ds.drink WHERE ds.id IN :ids")
    List<DrinkSize> findAllByIdInWithDrink(@Param("ids") Collection<Long> ids);

    boolean existsByDrinkIdAndNameIgnoreCase(Long drinkId, String name);
    boolean existsByDrinkIdAndNameIgnoreCaseAndIdNot(Long drinkId, String name, Long id);
}

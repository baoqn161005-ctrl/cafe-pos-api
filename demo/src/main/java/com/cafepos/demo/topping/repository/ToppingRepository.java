package com.cafepos.demo.topping.repository;

import com.cafepos.demo.topping.entity.Topping;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToppingRepository extends JpaRepository<Topping, Long> {
    List<Topping> findAllByOrderByNameAsc();
    List<Topping> findByActiveTrueOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}

package com.cafepos.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cafepos.demo.entity.Topping;

public interface ToppingRepository extends JpaRepository<Topping, Long> {
    List<Topping> findAllByOrderByNameAsc();
    List<Topping> findByActiveTrueOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}

package com.cafepos.demo.user.repository;

import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.entity.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);
    List<User> findAllByOrderByIdAsc();
    boolean existsByUsernameIgnoreCase(String username);
    long countByRoleAndActiveTrue(Role role);
}

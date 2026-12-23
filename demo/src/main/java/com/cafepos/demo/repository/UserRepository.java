package com.cafepos.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cafepos.demo.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
}

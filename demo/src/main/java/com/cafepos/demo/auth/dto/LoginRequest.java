package com.cafepos.demo.auth.dto;

import jakarta.validation.constraints.NotBlank;

// File: dto/LoginRequest.java
public record LoginRequest(
    @NotBlank(message = "Vui lòng nhập tên đăng nhập") String username,
    @NotBlank(message = "Vui lòng nhập mật khẩu") String password
) {}

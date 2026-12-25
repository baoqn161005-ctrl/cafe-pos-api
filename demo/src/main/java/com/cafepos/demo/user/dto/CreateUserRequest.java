package com.cafepos.demo.user.dto;

import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank(message = "Vui lòng nhập tên đăng nhập")
    @Pattern(regexp = "^[a-zA-Z0-9._-]{3,50}$", message = "Username 3-50 ký tự, chỉ gồm chữ, số, ., _, -")
    String username,

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 150)
    String fullName,

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 6, max = 100, message = "Mật khẩu tối thiểu 6 ký tự")
    String password,

    @NotNull(message = "Vui lòng chọn vai trò")
    Role role,

    ShiftType defaultShiftType
) {}

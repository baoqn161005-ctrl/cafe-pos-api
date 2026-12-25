package com.cafepos.demo.user.dto;

import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.entity.Role;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
    @Size(max = 150) String fullName,
    Role role,
    ShiftType defaultShiftType
) {}

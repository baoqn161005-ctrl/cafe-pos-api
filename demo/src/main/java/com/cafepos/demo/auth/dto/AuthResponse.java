package com.cafepos.demo.auth.dto;

import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.entity.Role;

// File: dto/AuthResponse.java
public record AuthResponse(
    String accessToken,
    Long userId,
    String username,
    String fullName,
    Role role,
    ShiftType assignedShift
) {}

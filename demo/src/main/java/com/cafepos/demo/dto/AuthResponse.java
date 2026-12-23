package com.cafepos.demo.dto;

import com.cafepos.demo.entity.Role;
import com.cafepos.demo.entity.ShiftType;

// File: dto/AuthResponse.java
public record AuthResponse(
    String accessToken,
    Long userId,
    String username,
    String fullName,
    Role role,
    ShiftType assignedShift
) {}

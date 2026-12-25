package com.cafepos.demo.user.dto;

import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;

public record UserAdminResponse(
    Long id,
    String username,
    String fullName,
    Role role,
    ShiftType defaultShiftType,
    boolean active,
    int tokenVersion
) {
    public static UserAdminResponse from(User user) {
        return new UserAdminResponse(
            user.getId(),
            user.getUsername(),
            user.getFullName(),
            user.getRole(),
            user.getAssignedShift(),
            user.isActive(),
            user.getTokenVersion()
        );
    }
}

package com.cafepos;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.user.UserService;
import com.cafepos.demo.user.dto.ResetPasswordRequest;
import com.cafepos.demo.user.dto.SetUserActiveRequest;
import com.cafepos.demo.user.dto.UpdateUserRequest;
import com.cafepos.demo.user.dto.UserAdminResponse;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import com.cafepos.demo.shift.entity.ShiftType;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogService auditLogService;
    @InjectMocks private UserService userService;

    private User admin;
    private User staff;

    @BeforeEach
    void setUp() {
        admin = new User("admin", "Quản lý", "hashed-admin", Role.ADMIN, null);
        ReflectionTestUtils.setField(admin, "id", 1L);
        admin.setActive(true);
        admin.setTokenVersion(0);

        staff = new User("ca_sang", "Nhân viên Ca Sáng", "hashed-old", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(staff, "id", 2L);
        staff.setActive(true);
        staff.setTokenVersion(1);
    }

    @Test
    void lockUserDeactivatesBumpsTokenVersionAndWritesAuditLog() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserAdminResponse response = userService.setActive(
            2L, new SetUserActiveRequest(false, "Nghỉ việc"), 1L);

        assertFalse(response.active());
        assertEquals(2, response.tokenVersion());
        verify(auditLogService).record(
            eq(admin), eq(AuditAction.USER_LOCK), eq("USER"), eq(2L), eq("ca_sang"),
            anyMap(), anyMap(), contains("Nghỉ việc"));
    }

    @Test
    void lockUserRejectsSelfLockAndLastActiveAdmin() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        assertThrows(BadRequestException.class, () -> userService.setActive(
            1L, new SetUserActiveRequest(false, "Tự khóa"), 1L));

        User secondAdmin = new User("admin2", "Quản lý 2", "hash", Role.ADMIN, null);
        ReflectionTestUtils.setField(secondAdmin, "id", 3L);
        secondAdmin.setActive(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(secondAdmin));
        when(userRepository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);
        assertThrows(ConflictException.class, () -> userService.setActive(
            3L, new SetUserActiveRequest(false, "Khóa tiếp"), 1L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void resetPasswordEncodesPasswordBumpsVersionAndNeverLogsRawPassword() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(passwordEncoder.encode("Secret@2026")).thenReturn("bcrypt-new-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserAdminResponse response = userService.resetPassword(2L, new ResetPasswordRequest("Secret@2026"), 1L);

        assertEquals(2, response.tokenVersion());
        assertEquals("bcrypt-new-hash", staff.getPasswordHash());
        ArgumentCaptor<Map<String, Object>> newDataCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<String> summaryCaptor = ArgumentCaptor.forClass(String.class);
        verify(auditLogService).record(
            eq(admin), eq(AuditAction.USER_RESET_PASSWORD), eq("USER"), eq(2L), eq("ca_sang"),
            anyMap(), newDataCaptor.capture(), summaryCaptor.capture());
        assertFalse(newDataCaptor.getValue().toString().contains("Secret@2026"));
        assertFalse(summaryCaptor.getValue().contains("Secret@2026"));
    }

    @Test
    void updateUserBumpsTokenVersionWhenRoleChanges() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserAdminResponse response = userService.update(2L, new UpdateUserRequest(null, Role.ADMIN, null), 1L);

        assertEquals(Role.ADMIN, response.role());
        assertNull(response.defaultShiftType());
        assertEquals(2, response.tokenVersion());
    }
}

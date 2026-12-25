package com.cafepos.demo.user;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.dto.CreateUserRequest;
import com.cafepos.demo.user.dto.ResetPasswordRequest;
import com.cafepos.demo.user.dto.SetUserActiveRequest;
import com.cafepos.demo.user.dto.UpdateUserRequest;
import com.cafepos.demo.user.dto.UserAdminResponse;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserAdminResponse> listAll() {
        return userRepository.findAllByOrderByIdAsc().stream().map(UserAdminResponse::from).toList();
    }

    @Transactional
    public UserAdminResponse create(CreateUserRequest request, Long adminId) {
        User admin = getActor(adminId);
        String username = request.username().trim();
        String fullName = request.fullName().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Tên đăng nhập '" + username + "' đã tồn tại");
        }
        if (request.role() == Role.STAFF && request.defaultShiftType() == null) {
            throw new BadRequestException("Nhân viên (STAFF) cần chọn ca mặc định");
        }

        User user = new User(
            username,
            fullName,
            passwordEncoder.encode(request.password()),
            request.role(),
            request.role() == Role.ADMIN ? null : request.defaultShiftType()
        );
        user.setActive(true);
        user.setTokenVersion(0);
        User saved = userRepository.save(user);
        auditLogService.record(
            admin,
            AuditAction.USER_CREATE,
            "USER",
            saved.getId(),
            saved.getUsername(),
            null,
            userSnapshot(saved),
            "Tạo tài khoản " + saved.getUsername() + " (" + saved.getRole() + ")"
        );
        return UserAdminResponse.from(saved);
    }

    @Transactional
    public UserAdminResponse update(Long id, UpdateUserRequest request, Long adminId) {
        User admin = getActor(adminId);
        User target = findByIdOrThrow(id);
        Map<String, Object> oldSnapshot = userSnapshot(target);
        boolean roleChanged = false;

        if (request.fullName() != null) {
            String fullName = request.fullName().trim();
            if (fullName.isEmpty()) throw new BadRequestException("Họ tên không được để trống");
            target.setFullName(fullName);
        }

        if (request.role() != null && request.role() != target.getRole()) {
            if (target.getId().equals(adminId) && request.role() != Role.ADMIN) {
                throw new BadRequestException("Không thể tự hạ quyền của chính mình");
            }
            if (target.getRole() == Role.ADMIN && target.isActive()
                    && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
                throw new ConflictException("Không thể hạ quyền tài khoản ADMIN hoạt động cuối cùng");
            }
            target.setRole(request.role());
            roleChanged = true;
            target.bumpTokenVersion();
        }

        if (target.getRole() == Role.ADMIN) {
            target.setDefaultShiftType(null);
        } else if (request.defaultShiftType() != null) {
            target.setDefaultShiftType(request.defaultShiftType());
        } else if (target.getDefaultShiftType() == null) {
            throw new BadRequestException("Nhân viên (STAFF) cần chọn ca mặc định");
        }

        User saved = userRepository.save(target);
        String summary = "Cập nhật tài khoản " + saved.getUsername()
            + (roleChanged ? " (đổi quyền, đã thu hồi JWT cũ)" : "");
        auditLogService.record(
            admin,
            AuditAction.USER_UPDATE,
            "USER",
            saved.getId(),
            saved.getUsername(),
            oldSnapshot,
            userSnapshot(saved),
            summary
        );
        return UserAdminResponse.from(saved);
    }

    @Transactional
    public UserAdminResponse setActive(Long id, SetUserActiveRequest request, Long adminId) {
        User admin = getActor(adminId);
        User target = findByIdOrThrow(id);
        boolean nextActive = request.active();
        String reason = request.reason() != null && !request.reason().isBlank() ? request.reason().trim() : null;

        if (!nextActive) {
            if (target.getId().equals(adminId)) {
                throw new BadRequestException("Không thể tự khóa tài khoản đang đăng nhập");
            }
            if (target.getRole() == Role.ADMIN && target.isActive()
                    && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
                throw new ConflictException("Không thể khóa tài khoản ADMIN hoạt động cuối cùng");
            }
        }

        Map<String, Object> oldSnapshot = userSnapshot(target);
        target.setActive(nextActive);
        target.bumpTokenVersion();
        User saved = userRepository.save(target);
        Map<String, Object> newSnapshot = userSnapshot(saved);
        if (reason != null) newSnapshot.put("reason", reason);

        AuditAction action = nextActive ? AuditAction.USER_UNLOCK : AuditAction.USER_LOCK;
        String summary = (nextActive ? "Mở khóa " : "Khóa ") + "tài khoản " + saved.getUsername()
            + (reason != null ? " — Lý do: " + reason : "");
        auditLogService.record(admin, action, "USER", saved.getId(), saved.getUsername(),
            oldSnapshot, newSnapshot, summary);
        return UserAdminResponse.from(saved);
    }

    @Transactional
    public UserAdminResponse resetPassword(Long id, ResetPasswordRequest request, Long adminId) {
        User admin = getActor(adminId);
        User target = findByIdOrThrow(id);
        Map<String, Object> oldSnapshot = AuditLogService.snapshot("tokenVersion", target.getTokenVersion());
        target.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        target.bumpTokenVersion();
        User saved = userRepository.save(target);
        Map<String, Object> newSnapshot = AuditLogService.snapshot(
            "tokenVersion", saved.getTokenVersion(), "passwordReset", true);
        auditLogService.record(
            admin,
            AuditAction.USER_RESET_PASSWORD,
            "USER",
            saved.getId(),
            saved.getUsername(),
            oldSnapshot,
            newSnapshot,
            "Reset mật khẩu & thu hồi toàn bộ JWT cũ của " + saved.getUsername()
        );
        return UserAdminResponse.from(saved);
    }

    private User findByIdOrThrow(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản id: " + id));
    }

    private User getActor(Long adminId) {
        return userRepository.findById(adminId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản quản lý id: " + adminId));
    }

    private Map<String, Object> userSnapshot(User user) {
        return AuditLogService.snapshot(
            "username", user.getUsername(),
            "fullName", user.getFullName(),
            "role", user.getRole().name(),
            "defaultShiftType", user.getDefaultShiftType() != null ? user.getDefaultShiftType().name() : null,
            "active", user.isActive(),
            "tokenVersion", user.getTokenVersion()
        );
    }
}

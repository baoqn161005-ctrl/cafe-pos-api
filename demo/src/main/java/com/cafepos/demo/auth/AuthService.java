package com.cafepos.demo.auth;

import com.cafepos.demo.auth.dto.AuthResponse;
import com.cafepos.demo.auth.dto.LoginRequest;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.UnauthorizedException;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// File: service/AuthService.java
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String username = req.username().trim().toLowerCase();
        User user = userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new UnauthorizedException("Sai tên đăng nhập hoặc mật khẩu"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Sai tên đăng nhập hoặc mật khẩu");
        }
        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản đã bị khóa, vui lòng liên hệ Quản lý");
        }

        return new AuthResponse(
            jwtService.generateToken(user),
            user.getId(),
            user.getUsername(),
            user.getFullName(),
            user.getRole(),
            user.getAssignedShift()
        );
    }
}

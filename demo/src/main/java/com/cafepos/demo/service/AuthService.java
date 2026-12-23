package com.cafepos.demo.service;

// File: service/AuthService.java
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cafepos.demo.dto.AuthResponse;
import com.cafepos.demo.dto.LoginRequest;
import com.cafepos.demo.entity.User;
import com.cafepos.demo.exception.ForbiddenException;
import com.cafepos.demo.exception.UnauthorizedException;
import com.cafepos.demo.repository.UserRepository;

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
            .orElseThrow(() -> new UnauthorizedException("Tên đăng nhập hoặc mật khẩu không đúng"));

        if (!user.isActive()) {
            throw new ForbiddenException("Tài khoản đã bị vô hiệu hóa");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Tên đăng nhập hoặc mật khẩu không đúng");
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

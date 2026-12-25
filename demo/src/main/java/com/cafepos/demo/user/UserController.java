package com.cafepos.demo.user;

import com.cafepos.demo.exception.UnauthorizedException;
import com.cafepos.demo.user.dto.CreateUserRequest;
import com.cafepos.demo.user.dto.ResetPasswordRequest;
import com.cafepos.demo.user.dto.SetUserActiveRequest;
import com.cafepos.demo.user.dto.UpdateUserRequest;
import com.cafepos.demo.user.dto.UserAdminResponse;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserAdminResponse> list() {
        return userService.listAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserAdminResponse create(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return userService.create(request, resolveUserId(jwt));
    }

    @PatchMapping("/{id}")
    public UserAdminResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return userService.update(id, request, resolveUserId(jwt));
    }

    @PatchMapping("/{id}/active")
    public UserAdminResponse setActive(
            @PathVariable Long id,
            @Valid @RequestBody SetUserActiveRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return userService.setActive(id, request, resolveUserId(jwt));
    }

    @PostMapping("/{id}/reset-password")
    public UserAdminResponse resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetPasswordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return userService.resetPassword(id, request, resolveUserId(jwt));
    }

    private Long resolveUserId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new UnauthorizedException("Không xác định được tài khoản đang đăng nhập");
        }
        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new UnauthorizedException("Không xác định được tài khoản đang đăng nhập");
        }
    }
}

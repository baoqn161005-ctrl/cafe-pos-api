package com.cafepos.demo.config;

import com.cafepos.demo.auth.JwtService;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

// File: config/SecurityConfig.java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    }

    @Bean
    public org.springframework.core.convert.converter.Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter(
            JwtService jwtService,
            UserRepository userRepository) {
        return jwt -> {
            Long userId = jwtService.extractUserId(jwt.getClaims());
            Integer tokenVersion = jwtService.extractTokenVersion(jwt.getClaims());
            if (userId == null || tokenVersion == null) {
                throw new InvalidBearerTokenException(
                    "Phiên đăng nhập cũ không còn hợp lệ, vui lòng đăng nhập lại");
            }

            User user = userRepository.findById(userId).orElse(null);
            if (user == null || !user.isActive() || user.getTokenVersion() != tokenVersion) {
                throw new InvalidBearerTokenException(
                    "Tài khoản đã bị khóa hoặc phiên đăng nhập đã bị thu hồi");
            }

            return new JwtAuthenticationToken(
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
                jwt.getSubject()
            );
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            org.springframework.core.convert.converter.Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Trang tĩnh (giao diện POS sẽ kiểm tra token bằng JS và chuyển về login.html nếu chưa đăng nhập)
                .requestMatchers("/", "/index.html", "/login.html", "/pos.html", "/history.html", "/menu.html", "/reports.html", "/audit.html", "/users.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                // API công khai và Swagger
                .requestMatchers("/api/health", "/api/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                // Quyền chỉ dành cho Quản lý (ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/categories", "/api/drinks", "/api/drink-sizes", "/api/toppings").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/categories/**", "/api/drinks/**", "/api/drink-sizes/**", "/api/toppings/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/shifts/summary").hasRole("ADMIN")
                .requestMatchers("/api/reports/**").hasRole("ADMIN")
                .requestMatchers("/api/users/**", "/api/audit-logs/**").hasRole("ADMIN")
                // Các API còn lại cần đăng nhập (STAFF hoặc ADMIN)
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
            )
            .build();
    }
}

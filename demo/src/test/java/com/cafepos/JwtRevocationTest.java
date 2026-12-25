package com.cafepos;

import com.cafepos.demo.auth.JwtService;
import com.cafepos.demo.config.SecurityConfig;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.core.convert.converter.Converter;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtRevocationTest {

    @Mock private JwtService jwtService;
    @Mock private UserRepository userRepository;

    private Converter<Jwt, AbstractAuthenticationToken> converter() {
        return new SecurityConfig().jwtAuthenticationConverter(jwtService, userRepository);
    }

    private Jwt jwt(int tokenVersion) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token")
            .header("alg", "HS256")
            .issuedAt(now)
            .expiresAt(now.plusSeconds(600))
            .subject("2")
            .claim("uid", 2L)
            .claim("ver", tokenVersion)
            .claim("role", "ADMIN")
            .build();
    }

    private void stubClaims(Jwt jwt, long userId, int tokenVersion) {
        when(jwtService.extractUserId(jwt.getClaims())).thenReturn(userId);
        when(jwtService.extractTokenVersion(jwt.getClaims())).thenReturn(tokenVersion);
    }

    private User staff(boolean active, int tokenVersion) {
        User user = new User("ca_sang", "Ca Sáng", "hash", Role.STAFF, ShiftType.MORNING);
        ReflectionTestUtils.setField(user, "id", 2L);
        user.setActive(active);
        user.setTokenVersion(tokenVersion);
        return user;
    }

    @Test
    void converterRejectsTokenWhenVersionDoesNotMatch() {
        Jwt jwt = jwt(2);
        stubClaims(jwt, 2L, 2);
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff(true, 3)));

        assertThrows(InvalidBearerTokenException.class, () -> converter().convert(jwt));
    }

    @Test
    void converterRejectsLockedUserWithMatchingVersion() {
        Jwt jwt = jwt(2);
        stubClaims(jwt, 2L, 2);
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff(false, 2)));

        assertThrows(InvalidBearerTokenException.class, () -> converter().convert(jwt));
    }

    @Test
    void converterAcceptsActiveUserWithMatchingVersionAndUsesCurrentRole() {
        Jwt jwt = jwt(2);
        stubClaims(jwt, 2L, 2);
        when(userRepository.findById(2L)).thenReturn(Optional.of(staff(true, 2)));

        Authentication authentication = converter().convert(jwt);

        assertNotNull(authentication);
        assertEquals(jwt, authentication.getPrincipal());
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_STAFF")));
        assertFalse(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }
}

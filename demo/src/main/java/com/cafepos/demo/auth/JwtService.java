package com.cafepos.demo.auth;

import com.cafepos.demo.user.entity.User;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

// File: service/JwtService.java
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expirationHours;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.expiration-hours:10}") long expirationHours) {
        this.jwtEncoder = jwtEncoder;
        this.expirationHours = expirationHours;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("cafe-pos-api")
            .issuedAt(now)
            .expiresAt(now.plus(Duration.ofHours(expirationHours)))
            .subject(user.getId().toString())
            .claim("uid", user.getId())
            .claim("username", user.getUsername())
            .claim("role", user.getRole().name())
            .claim("ver", user.getTokenVersion())
            .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Integer extractTokenVersion(Map<String, Object> claims) {
        Object raw = claims.get("ver");
        return raw instanceof Number number ? number.intValue() : null;
    }

    public Long extractUserId(Map<String, Object> claims) {
        Object raw = claims.get("uid");
        return raw instanceof Number number ? number.longValue() : null;
    }
}

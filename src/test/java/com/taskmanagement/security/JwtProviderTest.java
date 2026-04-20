package com.taskmanagement.security;

import com.taskmanagement.config.JwtProperties;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtProviderTest {

    private static final String SECRET_64_PLUS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789__";

    private static User sampleUser() {
        User u = new User();
        u.setId(7L);
        u.setUsername("jdoe");
        u.setEmail("jdoe@example.com");
        u.setRole(Role.USER);
        return u;
    }

    @Test
    void generateAccessToken_andReadClaims_success() {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET_64_PLUS, 60_000, 600_000, "issuer"));
        String token = provider.generateAccessToken(sampleUser());

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.isRefreshToken(token)).isFalse();
        assertThat(provider.validateRefreshToken(token)).isFalse();
        assertThat(provider.getUserIdFromToken(token)).isEqualTo(7L);
        assertThat(provider.getUsernameFromToken(token)).isEqualTo("jdoe");
        assertThat(provider.getClaimsFromToken(token).get("email", String.class)).isEqualTo("jdoe@example.com");
        assertThat(provider.getExpirationFromToken(token)).isAfter(new Date());
        assertThat(provider.isTokenExpired(token)).isFalse();
    }

    @Test
    void generateRefreshToken_andValidate_success() {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET_64_PLUS, 60_000, 600_000, "issuer"));
        String token = provider.generateRefreshToken(sampleUser());

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.validateRefreshToken(token)).isTrue();
        assertThat(provider.isRefreshToken(token)).isTrue();
        assertThat(provider.getUserIdFromToken(token)).isEqualTo(7L);
    }

    @Test
    void validateToken_blankOrTampered_returnsFalse() {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET_64_PLUS, 60_000, 600_000, "issuer"));
        String token = provider.generateAccessToken(sampleUser());

        assertThat(provider.validateToken(null)).isFalse();
        assertThat(provider.validateToken(" ")).isFalse();
        assertThat(provider.validateToken(token + "x")).isFalse();
    }

    @Test
    void getUserIdFromToken_missingClaim_throwsMalformed() {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET_64_PLUS, 60_000, 600_000, "issuer"));
        String token = Jwts.builder()
                .issuer("issuer")
                .subject("jdoe")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(SECRET_64_PLUS.getBytes()), Jwts.SIG.HS512)
                .compact();

        assertThatThrownBy(() -> provider.getUserIdFromToken(token))
                .isInstanceOf(MalformedJwtException.class);
    }

    @Test
    void shortSecret_throwsIllegalState() {
        JwtProvider provider = new JwtProvider(new JwtProperties("short-secret", 60_000, 600_000, "issuer"));

        assertThatThrownBy(() -> provider.generateAccessToken(sampleUser()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void expiredToken_detectedAsExpired() {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET_64_PLUS, -1, 600_000, "issuer"));
        String token = provider.generateAccessToken(sampleUser());

        assertThat(provider.isTokenExpired(token)).isTrue();
        assertThat(provider.validateToken(token)).isFalse();
    }
}

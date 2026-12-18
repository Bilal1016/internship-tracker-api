package com.internshiptracker.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "xeOJLcVKsP/LwvFsQoI6u8w5LaJBlDUM+SJDpa2oSr3DtsHLpdklUa9ojW0p+Pwn";
    private static final String OTHER_SECRET = "c2Vjb25kLXNlY3JldC1rZXktZm9yLXRlc3RzLW9ubHktMzItYnl0ZXMtbG9uZyE=";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));

    @Test
    void generatedTokenContainsSubject() {
        String token = jwtService.generateToken("ayse@example.com");

        assertThat(jwtService.extractSubject(token)).isEqualTo("ayse@example.com");
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        JwtService otherService = new JwtService(new JwtProperties(OTHER_SECRET, Duration.ofHours(1)));
        String foreignToken = otherService.generateToken("attacker@example.com");

        assertThatThrownBy(() -> jwtService.extractSubject(foreignToken)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateToken("ayse@example.com");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        assertThatThrownBy(() -> jwtService.extractSubject(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService expiredService = new JwtService(new JwtProperties(SECRET, Duration.ofSeconds(-5)));
        String token = expiredService.generateToken("ayse@example.com");

        assertThatThrownBy(() -> jwtService.extractSubject(token)).isInstanceOf(ExpiredJwtException.class);
    }
}

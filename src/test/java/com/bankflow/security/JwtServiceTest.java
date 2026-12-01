package com.bankflow.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    @Test
    void constructorRejectsShortSecret() {
        String shortSecret = Base64.getEncoder()
                .encodeToString("too-short".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new JwtService(shortSecret, 60))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void createAndExtractSubjectRoundTrip() {
        JwtService service = new JwtService(VALID_SECRET, 60);

        String token = service.create("alice@example.com");

        assertThat(token).isNotBlank();
        assertThat(service.subject(token)).isEqualTo("alice@example.com");
    }

    @Test
    void subjectRejectsExpiredToken() {
        JwtService service = new JwtService(VALID_SECRET, -1);
        String expired = service.create("alice@example.com");

        assertThatThrownBy(() -> service.subject(expired))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void subjectRejectsTamperedToken() {
        JwtService service = new JwtService(VALID_SECRET, 60);
        String token = service.create("alice@example.com");
        String tampered = token.substring(0, token.length() - 4) + "aaaa";

        assertThatThrownBy(() -> service.subject(tampered))
                .isInstanceOf(JwtException.class);
    }
}

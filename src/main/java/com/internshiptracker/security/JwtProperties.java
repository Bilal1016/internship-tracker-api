package com.internshiptracker.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Bound from {@code app.jwt.*}; the app refuses to start if these are missing.
 *
 * @param secret     Base64-encoded HMAC key (at least 256 bits)
 * @param expiration token lifetime, e.g. {@code PT24H}
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(@NotBlank String secret, @NotNull Duration expiration) {
}

package com.api.book.bootrestbook.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Credentials for the built-in API users, bound from {@code app.security.*}.
 * Passwords have no default outside the dev and test profiles, so the app refuses
 * to start until ADMIN_PASSWORD and LIBRARIAN_PASSWORD are set.
 */
@Validated
@ConfigurationProperties(prefix = "app.security")
public record UserAccountsProperties(@Valid @NotNull Account admin, @Valid @NotNull Account librarian) {

    public record Account(@NotBlank String username, @NotBlank String password) {
    }
}

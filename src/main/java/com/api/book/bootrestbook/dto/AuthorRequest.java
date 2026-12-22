package com.api.book.bootrestbook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for creating or updating an author. */
public record AuthorRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 1000) String bio) {
}

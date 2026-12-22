package com.api.book.bootrestbook.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Payload for creating or updating a book. */
public record BookRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank
        @Pattern(regexp = "^(?:97[89]-?)?(?:\\d-?){9}[\\dXx]$",
                message = "must be a valid ISBN-10 or ISBN-13")
        String isbn,
        @Size(max = 60) String genre,
        @Min(1450) Integer publishedYear,
        @NotNull @Positive Long authorId) {
}

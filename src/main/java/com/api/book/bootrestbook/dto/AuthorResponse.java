package com.api.book.bootrestbook.dto;

import com.api.book.bootrestbook.model.Author;

public record AuthorResponse(Long id, String name, String bio) {

    public static AuthorResponse from(Author author) {
        return new AuthorResponse(author.getId(), author.getName(), author.getBio());
    }
}

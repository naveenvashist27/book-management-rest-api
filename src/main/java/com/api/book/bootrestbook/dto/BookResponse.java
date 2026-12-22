package com.api.book.bootrestbook.dto;

import com.api.book.bootrestbook.model.Book;

public record BookResponse(
        Long id,
        String title,
        String isbn,
        String genre,
        Integer publishedYear,
        AuthorSummary author) {

    public record AuthorSummary(Long id, String name) {
    }

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getIsbn(),
                book.getGenre(),
                book.getPublishedYear(),
                new AuthorSummary(book.getAuthor().getId(), book.getAuthor().getName()));
    }
}

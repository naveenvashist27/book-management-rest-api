package com.api.book.bootrestbook.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.api.book.bootrestbook.model.Book;

/** Composable query filters for searching books. A null or blank argument means "no filter". */
public final class BookSpecifications {

    private static final char ESCAPE = '\\';

    private BookSpecifications() {
    }

    public static Specification<Book> titleContains(String title) {
        return (root, query, cb) -> isBlank(title)
                ? null
                : cb.like(cb.lower(root.get("title")), likePattern(title), ESCAPE);
    }

    public static Specification<Book> authorNameContains(String authorName) {
        return (root, query, cb) -> isBlank(authorName)
                ? null
                : cb.like(cb.lower(root.join("author").get("name")), likePattern(authorName), ESCAPE);
    }

    public static Specification<Book> genreEquals(String genre) {
        return (root, query, cb) -> isBlank(genre)
                ? null
                : cb.equal(cb.lower(root.get("genre")), genre.strip().toLowerCase(Locale.ROOT));
    }

    public static Specification<Book> hasAuthorId(Long authorId) {
        return (root, query, cb) -> authorId == null
                ? null
                : cb.equal(root.get("author").get("id"), authorId);
    }

    public static Specification<Book> search(String title, String authorName, String genre) {
        return Specification.allOf(titleContains(title), authorNameContains(authorName), genreEquals(genre));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String likePattern(String value) {
        String escaped = value.strip().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}

package com.api.book.bootrestbook.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import com.api.book.bootrestbook.model.Author;
import com.api.book.bootrestbook.model.Book;

/** Runs against the Flyway-managed schema on H2 in PostgreSQL mode. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    private Author bloch;
    private Author herbert;

    @BeforeEach
    void setUp() {
        bloch = authorRepository.save(new Author("Joshua Bloch", null));
        herbert = authorRepository.save(new Author("Frank Herbert", null));
        bookRepository.save(new Book("Effective Java", "9780134685991", "Programming", 2018, bloch));
        bookRepository.save(new Book("Java Puzzlers", "9780321336781", "Programming", 2005, bloch));
        bookRepository.save(new Book("Dune", "9780441172719", "Science Fiction", 1965, herbert));
        bookRepository.save(new Book("100% Java", "9780000000002", "Programming", 2020, herbert));
    }

    @Test
    void searchByTitleIsCaseInsensitive() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.search("JAVA", null, null),
                PageRequest.of(0, 10, Sort.by("title")));

        assertThat(page.getContent()).extracting(Book::getTitle)
                .containsExactly("100% Java", "Effective Java", "Java Puzzlers");
    }

    @Test
    void searchTreatsWildcardsLiterally() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.search("100%", null, null),
                PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Book::getTitle).containsExactly("100% Java");
    }

    @Test
    void searchByAuthorNameAndGenre() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.search(null, "herbert", "science fiction"),
                PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Book::getTitle).containsExactly("Dune");
    }

    @Test
    void blankFiltersReturnEverythingPaged() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.search(" ", null, ""), PageRequest.of(0, 3));

        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getContent()).hasSize(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
    }

    @Test
    void sortsByAuthorName() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.search(null, null, null),
                PageRequest.of(0, 10, Sort.by("author.name").and(Sort.by("title"))));

        assertThat(page.getContent()).extracting(Book::getTitle)
                .containsExactly("100% Java", "Dune", "Effective Java", "Java Puzzlers");
    }

    @Test
    void filtersByAuthorId() {
        Page<Book> page = bookRepository.findAll(BookSpecifications.hasAuthorId(bloch.getId()),
                PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .allSatisfy(book -> assertThat(book.getAuthor().getName()).isEqualTo("Joshua Bloch"));
    }

    @Test
    void isbnAndAuthorLookups() {
        Book dune = bookRepository.findAll().stream()
                .filter(book -> book.getTitle().equals("Dune"))
                .findFirst().orElseThrow();

        assertThat(bookRepository.existsByIsbn("9780441172719")).isTrue();
        assertThat(bookRepository.existsByIsbn("0000000000")).isFalse();
        assertThat(bookRepository.existsByIsbnAndIdNot("9780441172719", dune.getId())).isFalse();
        assertThat(bookRepository.existsByAuthorId(herbert.getId())).isTrue();
    }

    @Test
    void isbnMustBeUnique() {
        assertThatThrownBy(() -> bookRepository.saveAndFlush(
                new Book("Copy", "9780134685991", null, null, bloch)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void authorsCanBeSearchedByName() {
        assertThat(authorRepository.findByNameContainingIgnoreCase("BLOCH", PageRequest.of(0, 5)).getContent())
                .extracting(Author::getName)
                .containsExactly("Joshua Bloch");
    }
}

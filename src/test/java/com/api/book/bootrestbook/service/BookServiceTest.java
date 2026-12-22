package com.api.book.bootrestbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Year;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.api.book.bootrestbook.dto.BookRequest;
import com.api.book.bootrestbook.dto.BookResponse;
import com.api.book.bootrestbook.dto.PageResponse;
import com.api.book.bootrestbook.exception.BadRequestException;
import com.api.book.bootrestbook.exception.ConflictException;
import com.api.book.bootrestbook.exception.ResourceNotFoundException;
import com.api.book.bootrestbook.model.Author;
import com.api.book.bootrestbook.model.Book;
import com.api.book.bootrestbook.repository.AuthorRepository;
import com.api.book.bootrestbook.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private BookService bookService;

    private Author author;

    @BeforeEach
    void setUp() {
        author = new Author("Joshua Bloch", null);
        author.setId(1L);
    }

    @Test
    void createSavesBookWithNormalizedIsbn() {
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(false);
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> {
            Book saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        BookResponse response = bookService.create(
                new BookRequest("  Effective Java ", "978-0-13-468599-1", " Programming ", 2018, 1L));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Effective Java");
        assertThat(response.isbn()).isEqualTo("9780134685991");
        assertThat(response.genre()).isEqualTo("Programming");
        assertThat(response.author()).isEqualTo(new BookResponse.AuthorSummary(1L, "Joshua Bloch"));
    }

    @Test
    void createRejectsDuplicateIsbn() {
        when(bookRepository.existsByIsbn("9780134685991")).thenReturn(true);

        assertThatThrownBy(() -> bookService.create(request("9780134685991", 2018, 1L)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("9780134685991");
        verify(bookRepository, never()).save(any());
    }

    @Test
    void createRejectsUnknownAuthor() {
        when(authorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.create(request("9780134685991", 2018, 99L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Author with id 99 was not found");
    }

    @Test
    void createRejectsFuturePublicationYear() {
        int nextYear = Year.now().getValue() + 1;

        assertThatThrownBy(() -> bookService.create(request("9780134685991", nextYear, 1L)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("future");
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(bookRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.findById(5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Book with id 5 was not found");
    }

    @Test
    void updateChangesAllFields() {
        Book existing = new Book("Old", "0000000000", "Old genre", 2000, author);
        existing.setId(3L);
        Author other = new Author("Robert C. Martin", null);
        other.setId(2L);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByIsbnAndIdNot("9780132350884", 3L)).thenReturn(false);
        when(authorRepository.findById(2L)).thenReturn(Optional.of(other));

        BookResponse response = bookService.update(3L,
                new BookRequest("Clean Code", "9780132350884", "", 2008, 2L));

        assertThat(response.title()).isEqualTo("Clean Code");
        assertThat(response.genre()).isNull();
        assertThat(response.publishedYear()).isEqualTo(2008);
        assertThat(response.author().name()).isEqualTo("Robert C. Martin");
    }

    @Test
    void updateRejectsIsbnUsedByAnotherBook() {
        Book existing = new Book("Old", "0000000000", null, null, author);
        existing.setId(3L);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByIsbnAndIdNot("9780132350884", 3L)).thenReturn(true);

        assertThatThrownBy(() -> bookService.update(3L, request("9780132350884", 2008, 1L)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteRemovesExistingBook() {
        Book existing = new Book("Dune", "9780441172719", null, null, author);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(existing));

        bookService.delete(4L);

        verify(bookRepository).delete(existing);
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(bookRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.delete(4L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchMapsAuthorSortAliasAndReturnsPage() {
        Book book = new Book("Effective Java", "9780134685991", "Programming", 2018, author);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(bookRepository.findAll(any(Specification.class), pageableCaptor.capture()))
                .thenAnswer(invocation -> new PageImpl<>(List.of(book), invocation.getArgument(1), 1));

        PageResponse<BookResponse> page = bookService.search("java", null, null,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "author")));

        assertThat(pageableCaptor.getValue().getSort().getOrderFor("author.name")).isNotNull();
        assertThat(page.content()).extracting(BookResponse::title).containsExactly("Effective Java");
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.sort()).isEqualTo("author.name,DESC");
    }

    @Test
    void searchRejectsUnknownSortProperty() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("password"));

        assertThatThrownBy(() -> bookService.search(null, null, null, pageable))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot sort by 'password'");
    }

    @Test
    void findByAuthorThrowsWhenAuthorMissing() {
        when(authorRepository.existsById(7L)).thenReturn(false);

        assertThatThrownBy(() -> bookService.findByAuthor(7L, Pageable.unpaged()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static BookRequest request(String isbn, Integer year, Long authorId) {
        return new BookRequest("Title", isbn, "Genre", year, authorId);
    }
}

package com.api.book.bootrestbook.service;

import java.time.Year;
import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.api.book.bootrestbook.repository.BookSpecifications;

@Service
@Transactional(readOnly = true)
public class BookService {

    /** Sort keys clients may use; "author" is an alias for the author's name. */
    static final Set<String> SORTABLE_PROPERTIES = Set.of("id", "title", "isbn", "genre", "publishedYear", "author");

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;

    public BookService(BookRepository bookRepository, AuthorRepository authorRepository) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
    }

    public PageResponse<BookResponse> search(String title, String author, String genre, Pageable pageable) {
        var spec = BookSpecifications.search(title, author, genre);
        return PageResponse.from(bookRepository.findAll(spec, sanitize(pageable)), BookResponse::from);
    }

    public PageResponse<BookResponse> findByAuthor(Long authorId, Pageable pageable) {
        if (!authorRepository.existsById(authorId)) {
            throw new ResourceNotFoundException("Author", authorId);
        }
        var spec = BookSpecifications.hasAuthorId(authorId);
        return PageResponse.from(bookRepository.findAll(spec, sanitize(pageable)), BookResponse::from);
    }

    public BookResponse findById(Long id) {
        return BookResponse.from(getBook(id));
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        String isbn = normalizeIsbn(request.isbn());
        if (bookRepository.existsByIsbn(isbn)) {
            throw new ConflictException("A book with ISBN " + isbn + " already exists");
        }
        validateYear(request.publishedYear());
        Book book = new Book(request.title().strip(), isbn, trimToNull(request.genre()),
                request.publishedYear(), getAuthor(request.authorId()));
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional
    public BookResponse update(Long id, BookRequest request) {
        Book book = getBook(id);
        String isbn = normalizeIsbn(request.isbn());
        if (bookRepository.existsByIsbnAndIdNot(isbn, id)) {
            throw new ConflictException("A book with ISBN " + isbn + " already exists");
        }
        validateYear(request.publishedYear());
        book.setTitle(request.title().strip());
        book.setIsbn(isbn);
        book.setGenre(trimToNull(request.genre()));
        book.setPublishedYear(request.publishedYear());
        book.setAuthor(getAuthor(request.authorId()));
        return BookResponse.from(book);
    }

    @Transactional
    public void delete(Long id) {
        bookRepository.delete(getBook(id));
    }

    private Book getBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }

    private Author getAuthor(Long id) {
        return authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author", id));
    }

    /** Rejects unknown sort keys and maps the "author" alias to the joined author name. */
    static Pageable sanitize(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return pageable;
        }
        Sort sort = Sort.by(pageable.getSort().stream()
                .map(order -> {
                    if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                        throw new BadRequestException("Cannot sort by '" + order.getProperty()
                                + "'. Allowed: " + String.join(", ", SORTABLE_PROPERTIES.stream().sorted().toList()));
                    }
                    return "author".equals(order.getProperty()) ? order.withProperty("author.name") : order;
                })
                .toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    static String normalizeIsbn(String isbn) {
        return isbn.replace("-", "").strip().toUpperCase(Locale.ROOT);
    }

    private static void validateYear(Integer year) {
        if (year != null && year > Year.now().getValue()) {
            throw new BadRequestException("publishedYear cannot be in the future");
        }
    }

    private static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }
}

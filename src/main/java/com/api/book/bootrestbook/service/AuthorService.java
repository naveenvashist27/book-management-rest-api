package com.api.book.bootrestbook.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.api.book.bootrestbook.dto.AuthorRequest;
import com.api.book.bootrestbook.dto.AuthorResponse;
import com.api.book.bootrestbook.dto.PageResponse;
import com.api.book.bootrestbook.exception.ConflictException;
import com.api.book.bootrestbook.exception.ResourceNotFoundException;
import com.api.book.bootrestbook.model.Author;
import com.api.book.bootrestbook.repository.AuthorRepository;
import com.api.book.bootrestbook.repository.BookRepository;

@Service
@Transactional(readOnly = true)
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;

    public AuthorService(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
    }

    public PageResponse<AuthorResponse> findAll(String name, Pageable pageable) {
        var page = (name == null || name.isBlank())
                ? authorRepository.findAll(pageable)
                : authorRepository.findByNameContainingIgnoreCase(name.strip(), pageable);
        return PageResponse.from(page, AuthorResponse::from);
    }

    public AuthorResponse findById(Long id) {
        return AuthorResponse.from(getAuthor(id));
    }

    @Transactional
    public AuthorResponse create(AuthorRequest request) {
        Author author = new Author(request.name().strip(), trimToNull(request.bio()));
        return AuthorResponse.from(authorRepository.save(author));
    }

    @Transactional
    public AuthorResponse update(Long id, AuthorRequest request) {
        Author author = getAuthor(id);
        author.setName(request.name().strip());
        author.setBio(trimToNull(request.bio()));
        return AuthorResponse.from(author);
    }

    @Transactional
    public void delete(Long id) {
        Author author = getAuthor(id);
        if (bookRepository.existsByAuthorId(id)) {
            throw new ConflictException("Author with id " + id + " still has books; delete or reassign them first");
        }
        authorRepository.delete(author);
    }

    Author getAuthor(Long id) {
        return authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author", id));
    }

    private static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }
}

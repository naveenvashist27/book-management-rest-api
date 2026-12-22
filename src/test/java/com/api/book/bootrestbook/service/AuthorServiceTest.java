package com.api.book.bootrestbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.api.book.bootrestbook.dto.AuthorRequest;
import com.api.book.bootrestbook.dto.AuthorResponse;
import com.api.book.bootrestbook.exception.ConflictException;
import com.api.book.bootrestbook.exception.ResourceNotFoundException;
import com.api.book.bootrestbook.model.Author;
import com.api.book.bootrestbook.repository.AuthorRepository;
import com.api.book.bootrestbook.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private AuthorService authorService;

    @Test
    void createTrimsInput() {
        when(authorRepository.save(any(Author.class))).thenAnswer(invocation -> {
            Author saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        AuthorResponse response = authorService.create(new AuthorRequest("  Frank Herbert ", "   "));

        assertThat(response).isEqualTo(new AuthorResponse(1L, "Frank Herbert", null));
    }

    @Test
    void findAllFiltersByNameWhenGiven() {
        var pageable = PageRequest.of(0, 5);
        when(authorRepository.findByNameContainingIgnoreCase("bloch", pageable))
                .thenReturn(new PageImpl<>(List.of(author(1L, "Joshua Bloch")), pageable, 1));

        var page = authorService.findAll(" bloch ", pageable);

        assertThat(page.content()).extracting(AuthorResponse::name).containsExactly("Joshua Bloch");
    }

    @Test
    void findAllReturnsEveryAuthorWithoutFilter() {
        var pageable = PageRequest.of(0, 5);
        when(authorRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(author(1L, "A"), author(2L, "B")), pageable, 2));

        assertThat(authorService.findAll(null, pageable).totalElements()).isEqualTo(2);
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(authorRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorService.findById(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Author with id 9 was not found");
    }

    @Test
    void updateChangesNameAndBio() {
        Author existing = author(1L, "Old");
        when(authorRepository.findById(1L)).thenReturn(Optional.of(existing));

        AuthorResponse response = authorService.update(1L, new AuthorRequest("New", "Bio"));

        assertThat(response).isEqualTo(new AuthorResponse(1L, "New", "Bio"));
    }

    @Test
    void deleteRefusesAuthorWithBooks() {
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author(1L, "A")));
        when(bookRepository.existsByAuthorId(1L)).thenReturn(true);

        assertThatThrownBy(() -> authorService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(authorRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesAuthorWithoutBooks() {
        Author existing = author(1L, "A");
        when(authorRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByAuthorId(1L)).thenReturn(false);

        authorService.delete(1L);

        verify(authorRepository).delete(existing);
    }

    private static Author author(Long id, String name) {
        Author author = new Author(name, null);
        author.setId(id);
        return author;
    }
}

package com.api.book.bootrestbook.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.api.book.bootrestbook.dto.AuthorRequest;
import com.api.book.bootrestbook.dto.AuthorResponse;
import com.api.book.bootrestbook.dto.BookResponse;
import com.api.book.bootrestbook.dto.PageResponse;
import com.api.book.bootrestbook.exception.ConflictException;
import com.api.book.bootrestbook.security.JsonSecurityErrorHandler;
import com.api.book.bootrestbook.security.SecurityConfig;
import com.api.book.bootrestbook.service.AuthorService;
import com.api.book.bootrestbook.service.BookService;

@WebMvcTest(AuthorController.class)
@Import({SecurityConfig.class, JsonSecurityErrorHandler.class})
@ActiveProfiles("test")
class AuthorControllerTest {

    private static final AuthorResponse AUTHOR = new AuthorResponse(1L, "Joshua Bloch", "Java author");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorService authorService;

    @MockitoBean
    private BookService bookService;

    @Test
    void listIsPublic() throws Exception {
        when(authorService.findAll(eq("bloch"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(AUTHOR), 0, 20, 1, 1, true, true, "name,ASC"));

        mockMvc.perform(get("/api/v1/authors").param("name", "bloch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Joshua Bloch"));
    }

    @Test
    void getReturnsAuthor() throws Exception {
        when(authorService.findById(1L)).thenReturn(AUTHOR);

        mockMvc.perform(get("/api/v1/authors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Java author"));
    }

    @Test
    void listsBooksOfAuthor() throws Exception {
        BookResponse book = new BookResponse(1L, "Effective Java", "9780134685991", null, null,
                new BookResponse.AuthorSummary(1L, "Joshua Bloch"));
        when(bookService.findByAuthor(eq(1L), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(book), 0, 20, 1, 1, true, true, null));

        mockMvc.perform(get("/api/v1/authors/1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void createRequiresName() throws Exception {
        mockMvc.perform(post("/api/v1/authors").with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bio\": \"no name\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
    }

    @Test
    void librarianCanCreateAuthor() throws Exception {
        when(authorService.create(any(AuthorRequest.class))).thenReturn(AUTHOR);

        mockMvc.perform(post("/api/v1/authors").with(httpBasic("librarian", "librarian-test-password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Joshua Bloch\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void librarianCanUpdateAuthor() throws Exception {
        when(authorService.update(eq(1L), any(AuthorRequest.class))).thenReturn(AUTHOR);

        mockMvc.perform(put("/api/v1/authors/1").with(httpBasic("librarian", "librarian-test-password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Joshua Bloch\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deletingAuthorWithBooksReturnsConflict() throws Exception {
        doThrow(new ConflictException("Author with id 1 still has books")).when(authorService).delete(1L);

        mockMvc.perform(delete("/api/v1/authors/1").with(httpBasic("admin", "admin-test-password")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Author with id 1 still has books"));
    }

    @Test
    void adminCanDeleteAuthor() throws Exception {
        mockMvc.perform(delete("/api/v1/authors/2").with(httpBasic("admin", "admin-test-password")))
                .andExpect(status().isNoContent());
    }
}

package com.api.book.bootrestbook.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

import com.api.book.bootrestbook.dto.BookRequest;
import com.api.book.bootrestbook.dto.BookResponse;
import com.api.book.bootrestbook.dto.PageResponse;
import com.api.book.bootrestbook.exception.ConflictException;
import com.api.book.bootrestbook.exception.ResourceNotFoundException;
import com.api.book.bootrestbook.security.JsonSecurityErrorHandler;
import com.api.book.bootrestbook.security.SecurityConfig;
import com.api.book.bootrestbook.service.BookService;

@WebMvcTest(BookController.class)
@Import({SecurityConfig.class, JsonSecurityErrorHandler.class})
@ActiveProfiles("test")
class BookControllerTest {

    private static final String ADMIN = "admin";
    private static final String ADMIN_PASSWORD = "admin-test-password";
    private static final String LIBRARIAN = "librarian";
    private static final String LIBRARIAN_PASSWORD = "librarian-test-password";

    private static final String VALID_BODY = """
            {"title": "Effective Java", "isbn": "978-0134685991", "genre": "Programming",
             "publishedYear": 2018, "authorId": 1}
            """;

    private static final BookResponse BOOK = new BookResponse(1L, "Effective Java", "9780134685991",
            "Programming", 2018, new BookResponse.AuthorSummary(1L, "Joshua Bloch"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @Test
    void searchIsPublicAndPassesFilters() throws Exception {
        when(bookService.search(eq("java"), isNull(), eq("Programming"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(BOOK), 0, 20, 1, 1, true, true, "title,ASC"));

        mockMvc.perform(get("/api/v1/books").param("title", "java").param("genre", "Programming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Effective Java"))
                .andExpect(jsonPath("$.content[0].author.name").value("Joshua Bloch"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getReturnsBook() throws Exception {
        when(bookService.findById(1L)).thenReturn(BOOK);

        mockMvc.perform(get("/api/v1/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("9780134685991"));
    }

    @Test
    void getMissingBookReturnsJsonError() throws Exception {
        when(bookService.findById(42L)).thenThrow(new ResourceNotFoundException("Book", 42L));

        mockMvc.perform(get("/api/v1/books/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Book with id 42 was not found"))
                .andExpect(jsonPath("$.path").value("/api/v1/books/42"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void invalidIdTypeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/books/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));
    }

    @Test
    void createRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401));
        verifyNoInteractions(bookService);
    }

    @Test
    void createRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/v1/books").with(httpBasic(LIBRARIAN, "wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void librarianCanCreateBook() throws Exception {
        when(bookService.create(any(BookRequest.class))).thenReturn(BOOK);

        mockMvc.perform(post("/api/v1/books").with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/books/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createWithInvalidBodyReturnsFieldErrors() throws Exception {
        String body = """
                {"title": " ", "isbn": "123", "publishedYear": 1200}
                """;

        mockMvc.perform(post("/api/v1/books").with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(4)))
                .andExpect(jsonPath("$.fieldErrors[*].field")
                        .value(containsInAnyOrder("authorId", "isbn", "publishedYear", "title")));
        verifyNoInteractions(bookService);
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/books").with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void duplicateIsbnReturnsConflict() throws Exception {
        when(bookService.create(any(BookRequest.class)))
                .thenThrow(new ConflictException("A book with ISBN 9780134685991 already exists"));

        mockMvc.perform(post("/api/v1/books").with(httpBasic(ADMIN, ADMIN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void librarianCanUpdateBook() throws Exception {
        when(bookService.update(eq(1L), any(BookRequest.class))).thenReturn(BOOK);

        mockMvc.perform(put("/api/v1/books/1").with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Effective Java"));
    }

    @Test
    void librarianCannotDeleteBook() throws Exception {
        mockMvc.perform(delete("/api/v1/books/1").with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(bookService);
    }

    @Test
    void adminCanDeleteBook() throws Exception {
        mockMvc.perform(delete("/api/v1/books/1").with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isNoContent());
        verify(bookService).delete(1L);
    }

    @Test
    void deleteMissingBookReturnsNotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Book", 9L)).when(bookService).delete(9L);

        mockMvc.perform(delete("/api/v1/books/9").with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/v1/books/1").with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void unexpectedErrorReturnsGenericMessage() throws Exception {
        when(bookService.findById(1L)).thenThrow(new IllegalStateException("database exploded"));

        mockMvc.perform(get("/api/v1/books/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}

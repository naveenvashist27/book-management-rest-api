package com.api.book.bootrestbook;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

/** End-to-end flow through security, controllers, services and the H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LibraryApiIntegrationTest {

    private static final String LIBRARIAN = "librarian";
    private static final String LIBRARIAN_PASSWORD = "librarian-test-password";
    private static final String ADMIN = "admin";
    private static final String ADMIN_PASSWORD = "admin-test-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createSearchAndDeleteBook() throws Exception {
        String authorJson = mockMvc.perform(post("/api/v1/authors")
                        .with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Ursula K. Le Guin\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long authorId = objectMapper.readTree(authorJson).get("id").asLong();

        String bookJson = mockMvc.perform(post("/api/v1/books")
                        .with(httpBasic(LIBRARIAN, LIBRARIAN_PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "A Wizard of Earthsea", "isbn": "978-0547773742",
                                 "genre": "Fantasy", "publishedYear": 1968, "authorId": %d}
                                """.formatted(authorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isbn").value("9780547773742"))
                .andReturn().getResponse().getContentAsString();
        long bookId = objectMapper.readTree(bookJson).get("id").asLong();

        mockMvc.perform(get("/api/v1/books")
                        .param("author", "le guin")
                        .param("genre", "fantasy")
                        .param("sort", "publishedYear,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("A Wizard of Earthsea"));

        mockMvc.perform(get("/api/v1/authors/{id}/books", authorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/books").param("sort", "secret"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/authors/{id}", authorId).with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/books/{id}", bookId).with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/authors/{id}", authorId).with(httpBasic(ADMIN, ADMIN_PASSWORD)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/authors/{id}", authorId))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownEndpointReturnsJsonNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void healthAndApiDocsArePublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Library Management API"));
    }
}

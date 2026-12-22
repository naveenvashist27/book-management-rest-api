package com.api.book.bootrestbook.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.api.book.bootrestbook.dto.AuthorRequest;
import com.api.book.bootrestbook.dto.AuthorResponse;
import com.api.book.bootrestbook.dto.BookResponse;
import com.api.book.bootrestbook.dto.PageResponse;
import com.api.book.bootrestbook.service.AuthorService;
import com.api.book.bootrestbook.service.BookService;

import com.api.book.bootrestbook.config.OpenApiConfig;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

import jakarta.validation.Valid;

@RestController
@Tag(name = "Authors", description = "Manage authors and list their books")
@RequestMapping("/api/v1/authors")
public class AuthorController {

    private final AuthorService authorService;
    private final BookService bookService;

    public AuthorController(AuthorService authorService, BookService bookService) {
        this.authorService = authorService;
        this.bookService = bookService;
    }

    @Operation(summary = "List authors, optionally filtered by name")
    @GetMapping
    public PageResponse<AuthorResponse> list(
            @RequestParam(required = false) String name,
            @ParameterObject
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return authorService.findAll(name, pageable);
    }

    @Operation(summary = "Get an author by id")
    @GetMapping("/{id}")
    public AuthorResponse get(@PathVariable Long id) {
        return authorService.findById(id);
    }

    @Operation(summary = "List an author's books")
    @GetMapping("/{id}/books")
    public PageResponse<BookResponse> books(
            @PathVariable Long id,
            @ParameterObject
            @PageableDefault(size = 20, sort = "title", direction = Sort.Direction.ASC) Pageable pageable) {
        return bookService.findByAuthor(id, pageable);
    }

    @Operation(summary = "Create an author")
    @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
    @PostMapping
    public ResponseEntity<AuthorResponse> create(@Valid @RequestBody AuthorRequest request) {
        AuthorResponse created = authorService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an author")
    @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
    @PutMapping("/{id}")
    public AuthorResponse update(@PathVariable Long id, @Valid @RequestBody AuthorRequest request) {
        return authorService.update(id, request);
    }

    @Operation(summary = "Delete an author that has no books")
    @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

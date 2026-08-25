package com.bookstore.controller;

import com.bookstore.model.Author;
import com.bookstore.service.AuthorService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthorController")
class AuthorControllerTest {

    @Mock
    private AuthorService authorService;

    private AuthorController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthorController(authorService);
    }

    @Nested
    @DisplayName("createAuthor")
    class CreateAuthor {

        @Test
        void shouldReturn201WhenCreated() {
            Author created = buildAuthor("Kent Beck");
            when(authorService.createAuthor("Kent Beck", null, "American", "kent@example.com"))
                    .thenReturn(created);

            CreateAuthorDTO request = new CreateAuthorDTO();
            request.setName("Kent Beck");
            request.setNationality("American");
            request.setEmail("kent@example.com");

            Response response = controller.createAuthor(request);

            assertEquals(201, response.getStatus());
            assertSame(created, response.getEntity());
        }

        @Test
        void shouldReturn400WhenNameMissing() {
            CreateAuthorDTO request = new CreateAuthorDTO();
            request.setEmail("kent@example.com");

            Response response = controller.createAuthor(request);

            assertEquals(400, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("Author 'name' is required.", error.getDetail());
            verifyNoInteractions(authorService);
        }

        @Test
        void shouldReturn400WhenNameBlank() {
            CreateAuthorDTO request = new CreateAuthorDTO();
            request.setName("   ");

            Response response = controller.createAuthor(request);

            assertEquals(400, response.getStatus());
            verifyNoInteractions(authorService);
        }

        @Test
        void shouldReturn400WhenRequestNull() {
            Response response = controller.createAuthor(null);

            assertEquals(400, response.getStatus());
            verifyNoInteractions(authorService);
        }

        @Test
        void shouldReturn400WhenNameTooLong() {
            CreateAuthorDTO request = new CreateAuthorDTO();
            request.setName("x".repeat(256));

            Response response = controller.createAuthor(request);

            assertEquals(400, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("Author 'name' must be at most 255 characters.", error.getDetail());
            verifyNoInteractions(authorService);
        }

        @Test
        void shouldAcceptNameOfExactly255Chars() {
            Author created = buildAuthor("Kent Beck");
            when(authorService.createAuthor(eq("x".repeat(255)), isNull(), isNull(), isNull()))
                    .thenReturn(created);

            CreateAuthorDTO request = new CreateAuthorDTO();
            request.setName("x".repeat(255));

            Response response = controller.createAuthor(request);

            assertEquals(201, response.getStatus());
        }
    }

    @Nested
    @DisplayName("listAuthors")
    class ListAuthors {

        @Test
        void shouldReturn200WithActiveAuthors() {
            ArrayList<Author> authors = new ArrayList<>();
            authors.add(buildAuthor("Kent Beck"));
            when(authorService.listAuthors()).thenReturn(authors);

            Response response = controller.listAuthors();

            assertEquals(200, response.getStatus());
            assertSame(authors, response.getEntity());
        }
    }

    @Nested
    @DisplayName("getAuthor")
    class GetAuthor {

        @Test
        void shouldReturn200WhenFound() {
            Author author = buildAuthor("Kent Beck");
            when(authorService.getAuthor("507f1f77bcf86cd799439022")).thenReturn(author);

            Response response = controller.getAuthor("507f1f77bcf86cd799439022");

            assertEquals(200, response.getStatus());
            assertSame(author, response.getEntity());
        }

        @Test
        void shouldReturn404WhenUnknown() {
            when(authorService.getAuthor("507f1f77bcf86cd799439022")).thenReturn(null);

            Response response = controller.getAuthor("507f1f77bcf86cd799439022");

            assertEquals(404, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("Author not found.", error.getDetail());
        }
    }

    @Nested
    @DisplayName("deleteAuthor")
    class DeleteAuthor {

        @Test
        void shouldReturn204WhenDeleted() {
            when(authorService.deleteAuthor("507f1f77bcf86cd799439022")).thenReturn(true);

            Response response = controller.deleteAuthor("507f1f77bcf86cd799439022");

            assertEquals(204, response.getStatus());
            assertNull(response.getEntity());
        }

        @Test
        void shouldReturn404WhenUnknown() {
            when(authorService.deleteAuthor("507f1f77bcf86cd799439022")).thenReturn(false);

            Response response = controller.deleteAuthor("507f1f77bcf86cd799439022");

            assertEquals(404, response.getStatus());
        }
    }

    private Author buildAuthor(String name) {
        Author author = new Author();
        author.setId("507f1f77bcf86cd799439022");
        author.setName(name);
        author.setActive(true);
        author.setCreatedAt(new Date(0));
        author.setUpdatedAt(new Date(0));
        return author;
    }
}

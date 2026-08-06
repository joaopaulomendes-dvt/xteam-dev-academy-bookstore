package com.bookstore.controller;

import com.bookstore.controller.CreateBookDTO;
import com.bookstore.controller.UpdateBookDTO;
import com.bookstore.exception.ProblemDetails;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookControllerTest {
    private BookService bookService;
    private BookController controller;

    @BeforeEach
    void setup() {
        bookService = mock(BookService.class);
        controller = new BookController(bookService);
    }

    @Test
    void listBookDelegatesToService() {
        Book stub = new Book();
        stub.setTitle("Test");
        when(bookService.getBookList("Fiction")).thenReturn(new java.util.ArrayList<>(Collections.singletonList(stub)));

        Response response = controller.listBook("Fiction");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getEntity()).isInstanceOfAny(java.util.List.class);
        verify(bookService).getBookList("Fiction");
    }

    @Test
    void healthReturnsOk() {
        Response response = controller.health();
        assertThat(response.getStatus()).isEqualTo(Response.Status.OK.getStatusCode());
    }

    @Test
    void getBookAuthorReturnsNotImplemented() {
        Response response = controller.getBook("1", null, "Author");
        assertThat(response.getStatus()).isEqualTo(501);
        assertThat(response.getEntity()).isInstanceOf(ProblemDetails.class);
    }

    @Test
    void getBookDelegatesToService() {
        Book stub = new Book();
        stub.setId("1");
        stub.setTitle("Delegated");
        when(bookService.getBook("1", "Delegated")).thenReturn(stub);

        Response response = controller.getBook("1", "Delegated", null);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getEntity()).isSameAs(stub);
        verify(bookService).getBook("1", "Delegated");
    }

    @Test
    void createBookCallsService() {
        CreateBookDTO request = new CreateBookDTO();
        request.setTitle("Title");
        request.setAuthor("Author");
        request.setCategoryId("Fiction");
        request.setQuantity(4);
        request.setLanguage("en");
        request.setDescription("Desc");
        request.setInactiveDate(new Date());

        Book created = new Book();
        when(bookService.upsertBook(null, "Title", "Author", "Fiction", 4, "Desc", "en", true, request.getInactiveDate(), null, null))
                .thenReturn(created);

        Response response = controller.createBook(request);
        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getEntity()).isSameAs(created);
        verify(bookService).upsertBook(null, "Title", "Author", "Fiction", 4, "Desc", "en", true, request.getInactiveDate(), null, null);
    }

    @Test
    void updateBookWithIdCallsService() {
        UpdateBookDTO update = new UpdateBookDTO();
        update.setId("foo");
        update.setQuantity(7);
        update.setActive(false);
        Date inactive = new Date();
        update.setInactiveDate(inactive);

        Book updated = new Book();
        when(bookService.upsertBook("foo", null, null, null, 7, null, null, false, inactive, null, null))
                .thenReturn(updated);

        Response response = controller.updateBook(update);
        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getEntity()).isSameAs(updated);
        verify(bookService).upsertBook("foo", null, null, null, 7, null, null, false, inactive, null, null);
    }

    @Test
    void createMissingTitleReturnsBadRequest() {
        CreateBookDTO request = new CreateBookDTO();
        Response response = controller.createBook(request);
        assertThat(response.getStatus()).isEqualTo(400);
        ProblemDetails details = (ProblemDetails) response.getEntity();
        assertThat(details.getTitle()).isEqualTo("Missing title");
    }

    @Test
    void updateMissingIdReturnsNotFound() {
        UpdateBookDTO update = new UpdateBookDTO();
        Response response = controller.updateBook(update);
        assertThat(response.getStatus()).isEqualTo(404);
        ProblemDetails details = (ProblemDetails) response.getEntity();
        assertThat(details.getTitle()).isEqualTo("Missing book id");
    }
}

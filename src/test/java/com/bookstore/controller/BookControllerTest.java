package com.bookstore.controller;

import com.bookstore.model.Book;
import com.bookstore.service.BookService;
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
@DisplayName("BookController")
class BookControllerTest {

    @Mock
    private BookService bookService;

    private BookController controller;

    @BeforeEach
    void setUp() {
        controller = new BookController(bookService);
    }

    @Nested
    @DisplayName("health")
    class Health {

        @Test
        void shouldReturn200() {
            Response response = controller.health();
            assertEquals(200, response.getStatus());
        }
    }

    @Nested
    @DisplayName("listBook")
    class ListBook {

        @Test
        void shouldReturn200WithAllBooksWhenNoCategory() {
            ArrayList<Book> books = new ArrayList<>();
            books.add(buildBook("Clean Code"));
            when(bookService.getBookList(null, null)).thenReturn(books);

            Response response = controller.listBook(null, null);

            assertEquals(200, response.getStatus());
            assertSame(books, response.getEntity());
            verify(bookService).getBookList(null, null);
        }

        @Test
        void shouldReturn200WithFilteredList() {
            ArrayList<Book> books = new ArrayList<>();
            when(bookService.getBookList("Programming", null)).thenReturn(books);

            Response response = controller.listBook("Programming", null);

            assertEquals(200, response.getStatus());
            verify(bookService).getBookList("Programming", null);
        }

        @Test
        void shouldReturn200WhenAuthorIdFilterProvided() {
            ArrayList<Book> books = new ArrayList<>();
            when(bookService.getBookList(null, "507f1f77bcf86cd799439022")).thenReturn(books);

            Response response = controller.listBook(null, "507f1f77bcf86cd799439022");

            assertEquals(200, response.getStatus());
            verify(bookService).getBookList(null, "507f1f77bcf86cd799439022");
        }
    }

    @Nested
    @DisplayName("getBook")
    class GetBook {

        @Test
        void shouldReturn200WhenFoundByName() {
            Book book = buildBook("Clean Code");
            when(bookService.getBook(null, "Clean Code", null)).thenReturn(book);

            Response response = controller.getBook(null, "Clean Code", null);

            assertEquals(200, response.getStatus());
            assertSame(book, response.getEntity());
        }

        @Test
        void shouldReturn200WhenFoundById() {
            Book book = buildBook("Clean Code");
            when(bookService.getBook("507f1f77bcf86cd799439011", null, null)).thenReturn(book);

            Response response = controller.getBook("507f1f77bcf86cd799439011", null, null);

            assertEquals(200, response.getStatus());
            assertSame(book, response.getEntity());
        }

        @Test
        void shouldReturn404WhenNotFound() {
            when(bookService.getBook("507f1f77bcf86cd799439011", null, null)).thenReturn(null);

            Response response = controller.getBook("507f1f77bcf86cd799439011", null, null);

            assertEquals(404, response.getStatus());
            assertNotNull(response.getEntity());
        }

        @Test
        void shouldReturn200WhenFoundByAuthorId() {
            Book book = buildBook("Clean Code");
            when(bookService.getBook(null, null, "507f1f77bcf86cd799439022")).thenReturn(book);

            Response response = controller.getBook(null, null, "507f1f77bcf86cd799439022");

            assertEquals(200, response.getStatus());
            assertSame(book, response.getEntity());
        }

        @Test
        void shouldReturn404WhenAuthorUnknown() {
            when(bookService.getBook(null, null, "507f1f77bcf86cd7994390ff")).thenReturn(null);

            Response response = controller.getBook(null, null, "507f1f77bcf86cd7994390ff");

            assertEquals(404, response.getStatus());
        }
    }

    @Nested
    @DisplayName("updateBook")
    class UpdateBook {

        @Test
        void shouldReturn200WhenBothFieldsSupplied() {
            Book updated = buildBook("Clean Code");
            when(bookService.updateBook("507f1f77bcf86cd799439011", 3, false)).thenReturn(updated);

            UpdateBookDTO request = new UpdateBookDTO();
            request.setId("507f1f77bcf86cd799439011");
            request.setQuantity(3);
            request.setActive(false);

            Response response = controller.updateBook(request);

            assertEquals(200, response.getStatus());
            assertSame(updated, response.getEntity());
        }

        @Test
        void shouldForwardNullForOmittedFieldsOnPartialUpdate() {
            Book updated = buildBook("Clean Code");
            when(bookService.updateBook("507f1f77bcf86cd799439011", 3, null)).thenReturn(updated);

            UpdateBookDTO request = new UpdateBookDTO();
            request.setId("507f1f77bcf86cd799439011");
            request.setQuantity(3);

            Response response = controller.updateBook(request);

            assertEquals(200, response.getStatus());
            verify(bookService).updateBook("507f1f77bcf86cd799439011", 3, null);
        }

        @Test
        void shouldReturn400WhenNoFieldSupplied() {
            UpdateBookDTO request = new UpdateBookDTO();
            request.setId("507f1f77bcf86cd799439011");

            Response response = controller.updateBook(request);

            assertEquals(400, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("At least one of 'quantity' or 'active' must be provided.",
                    error.getDetail());
            verifyNoInteractions(bookService);
        }

        @Test
        void shouldReturn400WhenIdMissing() {
            UpdateBookDTO request = new UpdateBookDTO();
            request.setQuantity(3);

            Response response = controller.updateBook(request);

            assertEquals(400, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("Book 'id' is required.", error.getDetail());
            verifyNoInteractions(bookService);
        }

        @Test
        void shouldReturn400WhenRequestNull() {
            Response response = controller.updateBook(null);

            assertEquals(400, response.getStatus());
            verifyNoInteractions(bookService);
        }

        @Test
        void shouldReturn404WhenBookUnknown() {
            when(bookService.updateBook(eq("507f1f77bcf86cd799439011"), any(), any()))
                    .thenReturn(null);

            UpdateBookDTO request = new UpdateBookDTO();
            request.setId("507f1f77bcf86cd799439011");
            request.setQuantity(3);

            Response response = controller.updateBook(request);

            assertEquals(404, response.getStatus());
        }
    }

    @Nested
    @DisplayName("createBook")
    class CreateBook {

        @Test
        void shouldReturn201WhenCreated() {
            Book created = buildBook("Test Driven Development");
            when(bookService.upsertBook(isNull(), eq("Test Driven Development"), eq("Kent Beck"),
                    eq("507f1f77bcf86cd799439022"), eq("Programming"), eq(3), eq("A book about TDD"),
                    eq("English"), eq(true), any(), eq("Addison-Wesley"), any()))
                    .thenReturn(created);

            CreateBookDTO request = new CreateBookDTO();
            request.setTitle("Test Driven Development");
            request.setAuthor("Kent Beck");
            request.setAuthorId("507f1f77bcf86cd799439022");
            request.setCategoryId("Programming");
            request.setQuantity(3);
            request.setDescription("A book about TDD");
            request.setLanguage("English");
            request.setActive(true);
            request.setInactiveDate(new Date(0));
            request.setPublisher("Addison-Wesley");
            request.setPublisherDate(new Date(1));

            Response response = controller.createBook(request);

            assertEquals(201, response.getStatus());
            assertSame(created, response.getEntity());
        }

        @Test
        void shouldReturn400WhenTitleMissing() {
            CreateBookDTO request = new CreateBookDTO();
            request.setAuthor("Kent Beck");

            Response response = controller.createBook(request);

            assertEquals(400, response.getStatus());
            ErrorResponse error = (ErrorResponse) response.getEntity();
            assertEquals("Book 'title' is required.", error.getDetail());
            verifyNoInteractions(bookService);
        }

        @Test
        void shouldReturn400WhenTitleBlank() {
            CreateBookDTO request = new CreateBookDTO();
            request.setTitle("   ");

            Response response = controller.createBook(request);

            assertEquals(400, response.getStatus());
            verifyNoInteractions(bookService);
        }

        @Test
        void shouldReturn400WhenRequestNull() {
            Response response = controller.createBook(null);

            assertEquals(400, response.getStatus());
            verifyNoInteractions(bookService);
        }
    }

    private Book buildBook(String title) {
        Book book = new Book();
        book.setId("507f1f77bcf86cd799439011");
        book.setTitle(title);
        book.setAuthor("Kent Beck");
        book.setCategoryId(6);
        book.setQuantity(3);
        book.setActive(true);
        return book;
    }
}

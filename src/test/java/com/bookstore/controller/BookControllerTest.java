package com.bookstore.controller;

import com.bookstore.dto.CreateBookDTO;
import com.bookstore.dto.UpdateBookDTO;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class BookControllerTest {

    @Test
    public void testCreateBookSuccess() {
        BookService mockService = Mockito.mock(BookService.class);

        Date inactiveDate = new Date(0);
        Date publisherDate = new Date(1);

        Book created = new Book();
        created.setId("507f1f77bcf86cd799439011");
        created.setTitle("Test Driven Development");
        created.setAuthor("Kent Beck");
        created.setCategoryId(6);
        created.setQuantity(3);
        created.setDescription("A book about TDD");
        created.setLanguage("English");
        created.setActive(true);
        created.setInactiveDate(inactiveDate);
        created.setPublisher("Addison-Wesley");
        created.setPublisherDate(publisherDate);

        String categoryName = "Programming";

        when(mockService.createBook(
                "Test Driven Development",
                "Kent Beck",
                categoryName,
                3,
                "A book about TDD",
                "English",
                true,
                inactiveDate,
                "Addison-Wesley",
                publisherDate)).thenReturn(created);

        BookController controller = new BookController(mockService);

        CreateBookDTO request = new CreateBookDTO();
        request.setTitle("Test Driven Development");
        request.setAuthor("Kent Beck");
        request.setCategoryId(categoryName);
        request.setQuantity(3);
        request.setDescription("A book about TDD");
        request.setLanguage("English");
        request.setActive(true);
        request.setInactiveDate(inactiveDate);
        request.setPublisher("Addison-Wesley");
        request.setPublisherDate(publisherDate);

        Response resp = controller.createBook(request);

        assertEquals(201, resp.getStatus());
        assertSame(created, resp.getEntity());
        verify(mockService).createBook(
                "Test Driven Development",
                "Kent Beck",
                categoryName,
                3,
                "A book about TDD",
                "English",
                true,
                inactiveDate,
                "Addison-Wesley",
                publisherDate);
    }

    @Test
    public void testUpdateBookSuccess() {
        BookService mockService = Mockito.mock(BookService.class);
        Book updated = new Book();
        updated.setId("507f1f77bcf86cd799439011");
        updated.setQuantity(5);
        updated.setActive(false);

        when(mockService.updateBook("507f1f77bcf86cd799439011", 5, false)).thenReturn(updated);

        BookController controller = new BookController(mockService);
        UpdateBookDTO request = new UpdateBookDTO();
        request.setId("507f1f77bcf86cd799439011");
        request.setQuantity(5);
        request.setActive(false);

        Response resp = controller.updateBook(request);

        assertEquals(200, resp.getStatus());
        assertSame(updated, resp.getEntity());
        verify(mockService).updateBook("507f1f77bcf86cd799439011", 5, false);
    }

    @Test
    void testCreateBookMissingTitleThrows() {
        BookController controller = new BookController(Mockito.mock(BookService.class));
        CreateBookDTO request = new CreateBookDTO();
        assertThrows(BadRequestException.class, () -> controller.createBook(request));
    }

    @Test
    void testUpdateMissingIdThrows() {
        BookController controller = new BookController(Mockito.mock(BookService.class));
        UpdateBookDTO request = new UpdateBookDTO();
        assertThrows(BadRequestException.class, () -> controller.updateBook(request));
    }

    @Test
    void testGetBookNotFoundThrows() {
        BookService mockService = Mockito.mock(BookService.class);
        when(mockService.getBookById("missing")).thenReturn(null);
        BookController controller = new BookController(mockService);
        assertThrows(NotFoundException.class, () -> controller.getBookById("missing"));
    }

    @Test
    void listBooksDelegatesToTitleLookup() {
        BookService mockService = Mockito.mock(BookService.class);
        BookController controller = new BookController(mockService);
        when(mockService.getBooksByTitle("Clean Code")).thenReturn(List.of(new Book()));

        Response response = controller.listBooks(null, "Clean Code");

        assertEquals(200, response.getStatus());
        verify(mockService).getBooksByTitle("Clean Code");
    }

    @Test
    void listBooksInvalidCategoryPropagatesBadRequest() {
        BookService mockService = Mockito.mock(BookService.class);
        BookController controller = new BookController(mockService);
        when(mockService.getBookList("Cooking")).thenThrow(new IllegalArgumentException("Unknown category: Cooking"));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> controller.listBooks("Cooking", null));
        assertEquals("Unknown category: Cooking", ex.getMessage());
    }

    @Test
    void listBooksWithoutFiltersUsesService() {
        BookService mockService = Mockito.mock(BookService.class);
        BookController controller = new BookController(mockService);
        when(mockService.getBookList(null)).thenReturn(List.of(new Book()));

        Response response = controller.listBooks(null, null);

        assertEquals(200, response.getStatus());
        verify(mockService).getBookList(null);
    }

    @Test
    void createBookServiceValidationFails() {
        BookService mockService = Mockito.mock(BookService.class);
        BookController controller = new BookController(mockService);
        CreateBookDTO request = new CreateBookDTO();
        request.setTitle("Clean Code");
        request.setCategoryId("Cooking");
        when(mockService.createBook(any(), any(), any(), anyInt(), any(), any(), anyBoolean(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid category"));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> controller.createBook(request));
        assertEquals("Invalid category", ex.getMessage());
    }

    @Test
    void updateBookNotFoundThrows() {
        BookService mockService = Mockito.mock(BookService.class);
        BookController controller = new BookController(mockService);
        UpdateBookDTO request = new UpdateBookDTO();
        request.setId("507f1f77bcf86cd799439011");
        request.setQuantity(1);
        request.setActive(true);
        when(mockService.updateBook("507f1f77bcf86cd799439011", 1, true)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> controller.updateBook(request));
    }

    @Test
    void createBookNullRequestThrows() {
        BookController controller = new BookController(Mockito.mock(BookService.class));
        assertThrows(BadRequestException.class, () -> controller.createBook(null));
    }

    @Test
    void getBookNullIdThrows() {
        BookController controller = new BookController(Mockito.mock(BookService.class));
        assertThrows(BadRequestException.class, () -> controller.getBookById(null));
    }

    @Test
    void updateBookNullRequestThrows() {
        BookController controller = new BookController(Mockito.mock(BookService.class));
        assertThrows(BadRequestException.class, () -> controller.updateBook(null));
    }
}

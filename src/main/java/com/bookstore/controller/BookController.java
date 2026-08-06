package com.bookstore.controller;

import com.bookstore.dto.CreateBookDTO;
import com.bookstore.dto.UpdateBookDTO;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Path("/books")
@Produces(MediaType.APPLICATION_JSON)
public class BookController {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookController.class);
    private final BookService bookService;

    public BookController() {
        this.bookService = new BookService();
    }

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GET
    @Path("health-check")
    public Response healthCheck() {
        return Response.ok().build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listBooks(@QueryParam("category") String category, @QueryParam("title") String title) {
        List<Book> result;
        if (title != null && !title.isBlank()) {
            LOGGER.info("Searching books by title {}", title);
            result = bookService.getBooksByTitle(title);
        } else {
            try {
                LOGGER.info("Listing books for category {}", category);
                result = bookService.getBookList(category);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException(ex.getMessage());
            }
        }
        return Response.ok(result).build();
    }

    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getBookById(@PathParam("id") String id) {
        if (id == null || id.isBlank()) {
            throw new BadRequestException("id is required");
        }
        Book book = bookService.getBookById(id);
        if (book == null) {
            throw new NotFoundException("Book not found");
        }
        return Response.ok(book).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response updateBook(UpdateBookDTO request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getId() == null || request.getId().isBlank()) {
            throw new BadRequestException("Id is required for update");
        }
        try {
            LOGGER.info("Updating book {} quantity={} active={}", request.getId(), request.getQuantity(), request.isActive());
            Book updated = bookService.updateBook(request.getId(), request.getQuantity(), request.isActive());
            if (updated == null) {
                throw new NotFoundException("Book not found");
            }
            return Response.ok(updated).build();
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createBook(CreateBookDTO request) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            throw new BadRequestException("Title is required");
        }
        try {
            LOGGER.info("Creating book {}", request.getTitle());
            Book created = bookService.createBook(
                    request.getTitle(),
                    request.getAuthor(),
                    request.getCategoryId(),
                    request.getQuantity(),
                    request.getDescription(),
                    request.getLanguage(),
                    request.isActive(),
                    request.getInactiveDate(),
                    request.getPublisher(),
                    request.getPublisherDate());
            return Response.status(Response.Status.CREATED).entity(created).build();
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
    }
}

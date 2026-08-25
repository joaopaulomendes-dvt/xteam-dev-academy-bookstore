package com.bookstore.controller;

import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * JAX-RS resource for book inventory operations at {@code /api/books}.
 */
@Path("/books")
@Produces(MediaType.APPLICATION_JSON)
public class BookController {

    private final BookService bookService;

    /** Creates a controller with a default {@link BookService}. */
    public BookController() {
        this.bookService = new BookService();
    }

    /** Creates a controller with an injected service (used by tests). */
    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    /** Liveness check. */
    @GET
    @Path("/health")
    public Response health() {
        return Response.status(Response.Status.OK).build();
    }

    /**
     * Lists books, optionally filtered by category name.
     *
     * @param category optional category name filter
     * @return 200 with the matching books (empty list for unknown categories)
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listBook(@QueryParam("category") String category) {
        return Response.ok(bookService.getBookList(category)).build();
    }

    /**
     * Retrieves a single book by id or exact title.
     *
     * @param id     optional book identifier
     * @param name   optional exact title
     * @param author unsupported filter
     * @return 200 with the book, 404 when not found, 400 when the author filter is used
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("/single")
    public Response getBook(@QueryParam("id") String id,
                            @QueryParam("name") String name,
                            @QueryParam("author") String author) {
        if (author != null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation("Filtering by author is not implemented yet."))
                    .build();
        }
        Book result = bookService.getBook(id, name);
        if (result == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.notFound("Book not found."))
                    .build();
        }
        return Response.ok(result).build();
    }

    /**
     * Partially updates an existing book: only the supplied fields are applied.
     *
     * @param request payload with the book {@code id} and at least one of {@code quantity}/{@code active}
     * @return 200 with the updated book, 400 when id is missing or no field is supplied,
     *         404 when the book does not exist
     */
    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response updateBook(UpdateBookDTO request) {
        if (request == null || request.getId() == null || request.getId().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation("Book 'id' is required."))
                    .build();
        }
        if (request.getQuantity() == null && request.isActive() == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation(
                            "At least one of 'quantity' or 'active' must be provided."))
                    .build();
        }
        Book updated = bookService.updateBook(request.getId(), request.getQuantity(),
                request.isActive());
        if (updated == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.notFound("Book not found."))
                    .build();
        }
        return Response.ok(updated).build();
    }

    /**
     * Creates a new book.
     *
     * @param request creation payload; {@code title} is required
     * @return 201 with the created book, 400 when title is missing
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createBook(CreateBookDTO request) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation("Book 'title' is required."))
                    .build();
        }
        Book created = bookService.upsertBook(
                null,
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
    }
}

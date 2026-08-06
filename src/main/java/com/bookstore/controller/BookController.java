package com.bookstore.controller;

import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import jakarta.ws.rs.*;
import com.bookstore.exception.ProblemDetails;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/books")
@Produces(MediaType.APPLICATION_JSON)
public class BookController {
    private BookService bookService;

    public BookController() {
        this.bookService = new BookService();
    }

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GET
    @Path("/health")
    public Response health() {
        return Response.status(Response.Status.OK).build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listBook(@QueryParam("category") String category) {
        var result = bookService.getBookList(category);
        return Response.status(Response.Status.OK).entity(result).build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("/single")
    public Response getBook(@QueryParam("id") String Id, @QueryParam("name") String name, @QueryParam("author") String author) {
        if (author != null) {
            return buildProblemResponse(Response.Status.NOT_IMPLEMENTED,
                    "Author filtering pending",
                    "Filtering by author is scheduled for Milestone 3 and is not implemented in Milestone 2.");
        }

        var result = bookService.getBook(Id, name);
        return Response.status(Response.Status.OK).entity(result).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response updateBook(UpdateBookDTO request) {
        if (request.getId() != null) {
            Book created = bookService.upsertBook(
                    request.getId(),
                    null,
                    null,
                    null,
                    request.getQuantity(),
                    null,
                    null,
                    request.isActive(),
                    request.getInactiveDate(),
                    null,
                    null);
            return Response.status(Response.Status.CREATED).entity(created).build();
        } else {
            return buildProblemResponse(Response.Status.NOT_FOUND,
                    "Missing book id",
                    "PUT /books requires an id parameter.");
        }
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createBook(CreateBookDTO request) {
        if (request.getTitle() != null) {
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
        } else {
            return buildProblemResponse(Response.Status.BAD_REQUEST,
                    "Missing title",
                    "Create /books requires a non-null title.");
        }
    }

    private Response buildProblemResponse(Response.Status status, String title, String detail) {
        ProblemDetails problem = new ProblemDetails(title, detail, status.getStatusCode());
        return Response.status(status).entity(problem).build();
    }
}

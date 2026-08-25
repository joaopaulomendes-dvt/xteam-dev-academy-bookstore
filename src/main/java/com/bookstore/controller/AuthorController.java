package com.bookstore.controller;

import com.bookstore.model.Author;
import com.bookstore.service.AuthorService;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * JAX-RS resource for author management at {@code /api/authors}.
 *
 * <p>Deletion is soft: authors are marked inactive and preserved.
 */
@Path("/authors")
@Produces(MediaType.APPLICATION_JSON)
public class AuthorController {

    private final AuthorService authorService;

    /** Creates a controller with a default {@link AuthorService}. */
    public AuthorController() {
        this.authorService = new AuthorService();
    }

    /** Creates a controller with an injected service (used by tests). */
    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    /**
     * Creates an author profile.
     *
     * @param request payload with the author fields; {@code name} is required (max 255 chars)
     * @return 201 with the created author, 400 when name is missing, blank or longer than 255
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createAuthor(CreateAuthorDTO request) {
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation("Author 'name' is required."))
                    .build();
        }
        if (request.getName().length() > 255) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.validation("Author 'name' must be at most 255 characters."))
                    .build();
        }
        Author created = authorService.createAuthor(
                request.getName(),
                request.getBirthDate(),
                request.getNationality(),
                request.getEmail());
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    /**
     * Lists active authors.
     *
     * @return 200 with the active authors (soft-deleted excluded)
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listAuthors() {
        return Response.ok(authorService.listAuthors()).build();
    }

    /**
     * Retrieves a single author by identifier.
     *
     * @param id author identifier
     * @return 200 with the author, 404 when unknown or invalid
     */
    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAuthor(@PathParam("id") String id) {
        Author author = authorService.getAuthor(id);
        if (author == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.notFound("Author not found."))
                    .build();
        }
        return Response.ok(author).build();
    }

    /**
     * Soft-deletes an author.
     *
     * @param id author identifier
     * @return 204 on success, 404 when unknown or invalid
     */
    @DELETE
    @Path("/{id}")
    public Response deleteAuthor(@PathParam("id") String id) {
        boolean deleted = authorService.deleteAuthor(id);
        if (!deleted) {
            return Response.status(Response.Status.NOT_FOUND)
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(ErrorResponse.notFound("Author not found."))
                    .build();
        }
        return Response.noContent().build();
    }
}

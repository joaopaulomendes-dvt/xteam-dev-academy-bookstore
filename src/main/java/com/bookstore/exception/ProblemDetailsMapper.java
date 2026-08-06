package com.bookstore.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ProblemDetailsMapper implements ExceptionMapper<Throwable> {
    @Override
    public Response toResponse(Throwable exception) {
        ProblemDetails problemDetail;
        Response.Status status;

        if (exception instanceof BookNotFoundException) {
            status = Response.Status.NOT_FOUND;
            problemDetail = new ProblemDetails(status.getReasonPhrase(), exception.getMessage(), status.getStatusCode());
        } else if (exception instanceof IllegalArgumentException) {
            status = Response.Status.BAD_REQUEST;
            problemDetail = new ProblemDetails(status.getReasonPhrase(), exception.getMessage(), status.getStatusCode());
        } else {
            status = Response.Status.INTERNAL_SERVER_ERROR;
            problemDetail = new ProblemDetails(status.getReasonPhrase(), "An unexpected error occurred.", status.getStatusCode());
        }

        return Response.status(status).entity(problemDetail).build();
    }
}

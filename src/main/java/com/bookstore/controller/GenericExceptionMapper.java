package com.bookstore.controller;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;

/**
 * Global exception mapper converting unhandled exceptions into RFC 7807 problem-details
 * responses, guaranteeing clients never receive raw stack traces.
 */
public class GenericExceptionMapper implements ExceptionMapper<Exception> {

    /** Maps an exception to a structured problem-details response. */
    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof WebApplicationException) {
            WebApplicationException webApp = (WebApplicationException) exception;
            int status = webApp.getResponse().getStatus();
            String detail = webApp.getMessage() != null ? webApp.getMessage() : "Request failed.";
            ErrorResponse problem;
            if (status == Response.Status.NOT_FOUND.getStatusCode()) {
                problem = ErrorResponse.notFound(detail);
            } else if (status >= 500) {
                problem = ErrorResponse.internal(detail);
            } else {
                problem = ErrorResponse.validation(detail);
            }
            return Response.fromResponse(webApp.getResponse())
                    .type(ErrorResponse.MEDIA_TYPE)
                    .entity(problem)
                    .build();
        }
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(ErrorResponse.MEDIA_TYPE)
                .entity(ErrorResponse.internal("An unexpected error occurred."))
                .build();
    }
}

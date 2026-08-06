package com.bookstore.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.MDC;

@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException exception) {
        int status = exception.getResponse().getStatus();
        String detail = exception.getMessage();
        String path = uriInfo != null ? uriInfo.getPath() : null;
        String traceId = MDC.get("traceId");
        ProblemDetails problem = ProblemDetails.of(
                exception.getClass().getSimpleName(),
                Response.Status.fromStatusCode(status).getReasonPhrase(),
                status,
                detail,
                path,
                traceId
        );
        return Response.status(status)
                .type("application/problem+json")
                .entity(problem)
                .build();
    }
}

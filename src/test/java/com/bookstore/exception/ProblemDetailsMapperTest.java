package com.bookstore.exception;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailsMapperTest {
    private final ProblemDetailsMapper mapper = new ProblemDetailsMapper();

    @Test
    void mapsBookNotFoundToNotFoundProblem() {
        Response response = mapper.toResponse(new BookNotFoundException("missing"));
        assertThat(response.getStatus()).isEqualTo(Response.Status.NOT_FOUND.getStatusCode());
        ProblemDetails body = (ProblemDetails) response.getEntity();
        assertThat(body.getTitle()).isEqualTo(Response.Status.NOT_FOUND.getReasonPhrase());
        assertThat(body.getDetail()).isEqualTo("missing");
    }

    @Test
    void mapsIllegalArgumentToBadRequestProblem() {
        Response response = mapper.toResponse(new IllegalArgumentException("bad"));
        assertThat(response.getStatus()).isEqualTo(Response.Status.BAD_REQUEST.getStatusCode());
        ProblemDetails body = (ProblemDetails) response.getEntity();
        assertThat(body.getTitle()).isEqualTo(Response.Status.BAD_REQUEST.getReasonPhrase());
        assertThat(body.getDetail()).isEqualTo("bad");
    }

    @Test
    void mapsUnexpectedExceptionToInternalServerError() {
        Response response = mapper.toResponse(new RuntimeException("boom"));
        assertThat(response.getStatus()).isEqualTo(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode());
        ProblemDetails body = (ProblemDetails) response.getEntity();
        assertThat(body.getTitle()).isEqualTo(Response.Status.INTERNAL_SERVER_ERROR.getReasonPhrase());
        assertThat(body.getDetail()).isEqualTo("An unexpected error occurred.");
    }
}

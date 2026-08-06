package com.bookstore.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebApplicationExceptionMapperTest {
    @Test
    void mapsWebApplicationExceptionWithProblemDetails() {
        WebApplicationExceptionMapper mapper = new WebApplicationExceptionMapper();
        UriInfo uriInfo = Mockito.mock(UriInfo.class);
        Mockito.when(uriInfo.getPath()).thenReturn("books/123");
        setUriInfo(mapper, uriInfo);

        WebApplicationException ex = new WebApplicationException("not found", Response.Status.NOT_FOUND);
        Response response = mapper.toResponse(ex);

        assertEquals(404, response.getStatus());
        ProblemDetails problem = (ProblemDetails) response.getEntity();
        assertEquals("Not Found", problem.getTitle());
        assertEquals("books/123", problem.getInstance());
    }

    private void setUriInfo(WebApplicationExceptionMapper mapper, UriInfo uriInfo) {
        try {
            Field field = WebApplicationExceptionMapper.class.getDeclaredField("uriInfo");
            field.setAccessible(true);
            field.set(mapper, uriInfo);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

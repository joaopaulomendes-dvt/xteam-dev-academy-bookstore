package com.bookstore.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.MDC;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GenericExceptionMapperTest {
    private GenericExceptionMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new GenericExceptionMapper();
        MDC.put("traceId", "trace-123");
        UriInfo uriInfo = Mockito.mock(UriInfo.class);
        Mockito.when(uriInfo.getPath()).thenReturn("books");
        setUriInfo(mapper, uriInfo);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void mapsThrowableToProblemDetails() {
        Response response = mapper.toResponse(new RuntimeException("boom"));

        assertEquals(500, response.getStatus());
        assertEquals("application/problem+json", response.getMediaType().toString());
        ProblemDetails problem = (ProblemDetails) response.getEntity();
        assertEquals("trace-123", problem.getTraceId());
        assertEquals("Internal Server Error", problem.getTitle());
    }

    private void setUriInfo(GenericExceptionMapper mapper, UriInfo uriInfo) {
        try {
            Field field = GenericExceptionMapper.class.getDeclaredField("uriInfo");
            field.setAccessible(true);
            field.set(mapper, uriInfo);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

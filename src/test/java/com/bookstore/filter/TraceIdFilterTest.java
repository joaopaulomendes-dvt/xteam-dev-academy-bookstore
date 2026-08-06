package com.bookstore.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TraceIdFilterTest {
    private final TraceIdFilter filter = new TraceIdFilter();

    @Test
    void requestFilterUsesProvidedHeader() throws IOException {
        ContainerRequestContext request = mock(ContainerRequestContext.class);
        when(request.getHeaderString("X-Trace-Id")).thenReturn("provided");
        Map<String, Object> props = new HashMap<>();
        doAnswer(invocation -> {
            props.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(request).setProperty(anyString(), any());

        filter.filter(request);

        assertEquals("provided", props.get("traceId"));
        assertEquals("provided", MDC.get("traceId"));
        MDC.clear();
    }

    @Test
    void responseFilterPropagatesTraceIdAndClearsMdc() throws IOException {
        ContainerRequestContext request = mock(ContainerRequestContext.class);
        when(request.getProperty("traceId")).thenReturn("response-id");
        ContainerResponseContext response = mock(ContainerResponseContext.class);
        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        when(response.getHeaders()).thenReturn(headers);
        MDC.put("traceId", "response-id");

        filter.filter(request, response);

        assertEquals("response-id", headers.getFirst("traceId"));
        assertNull(MDC.get("traceId"));
    }
}
